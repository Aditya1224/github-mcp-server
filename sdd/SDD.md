# Software Design Document: GitHub MCP Server

| Item | Value |
|---|---|
| Project | `github-mcp-server` (Maven `com.aditya:github-mcp-server:0.0.1`) |
| Description in `pom.xml` | GitHub Requirements Engineering MCP Server |
| Branch analysed | `feature/task001-project-setup` (working tree, including uncommitted changes) |
| Document version | 1.1 |
| Document date | 2026-12-13 |
| Related documents | [Architecture review](architecture-review.md) (finding IDs `ARCH-nn`) |
| Diagrams | [System architecture](diagrams/system-architecture.md) · [Component architecture](diagrams/component-architecture.md) · [Sequence diagrams](diagrams/sequence-diagrams.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 1.0 | 2026-12-13 | First version, based on reading the source code |
| 1.1 | 2026-12-13 | Added runtime-verified behaviour from the architecture review; resolved open questions A2–A4; added architectural decisions AD-01 (repository access) and AD-02 (pagination); added status labels |

### How to read this document
Every statement about the system has one of four statuses. Where it matters, the status is shown as a label.

| Label | Meaning |
|---|---|
| **[Implemented]** | Exists in the source code or configuration today |
| **[Verified]** | Behaviour observed by running the built JAR over STDIO (see §14.3). Shows what the system *does*, not only what the code says. |
| **[Limitation]** | A known weakness of the current implementation (§15) |
| **[Proposed]** | Not implemented. A decision or recommendation for future work (§2.3, §16). |

Text without a label describes the current implementation.

---

## 1. Document overview

### 1.1 Purpose
This document describes the design of the GitHub MCP Server so that a senior developer can understand, run, change and extend it without a walkthrough from the original author.

### 1.2 Scope
It covers all code in `src/main` and `src/test`, `pom.xml`, `application.yml`, the local MCP client registration in `.mcp.json`, and the server's observed behaviour at the MCP protocol level.

### 1.3 System summary
The application is a Spring Boot command-line process with no web server. It exposes four GitHub read operations as **Model Context Protocol (MCP) tools** over **STDIO**. An MCP client such as Claude Code starts the JAR as a child process, discovers the tools, and calls them. Each tool checks its input, makes one authenticated `GET` request to the GitHub REST API, and returns GitHub's JSON response body unchanged as a string.

### 1.4 State of the code at the time of analysis
| Item | Git state |
|---|---|
| Rate-limit detection in `GitHubApiClient` (`isRateLimitExceeded`, `createRateLimitException`, 429 handling) | **Uncommitted** change on top of commit `c7cc6be` |
| `GitHubApiClientMockTest` | **Untracked** (not yet committed) |
| `.mcp.json`, `.vscode/`, `HELP.md`, `sdd/` | Untracked |
| Everything else in `src/` | Committed |

This document describes the working tree, so it includes the uncommitted changes. **[Verified]** The built `target/github-mcp-server-0.0.1.jar` also contains the uncommitted rate-limit code, so the running server differs from `HEAD`.

### 1.5 Glossary
| Term | Meaning |
|---|---|
| MCP | Model Context Protocol: a JSON-RPC protocol that lets AI clients discover and call tools on a server |
| STDIO transport | MCP messages exchanged over the server process's standard input and output |
| Tool | A named, described operation with typed parameters that an MCP client can call |
| Tool annotations | Hints a server sends with each tool (`readOnlyHint`, `destructiveHint`, `idempotentHint`, `openWorldHint`) that clients use to decide on confirmation prompts and retries |
| PAT | GitHub Personal Access Token |

---

## 2. Business and technical objectives

### 2.1 Business objectives
Inferred from the project name and the `pom.xml` description (*"GitHub Requirements Engineering MCP Server"*):
- Let an AI assistant read GitHub repositories and issues as input for requirements engineering.
- Give access through a standard protocol (MCP) rather than an integration built for one assistant.

> The repository has no written requirements. `README.md` contains only a title. The objectives above are inferred, not documented.

### 2.2 Technical objectives (shown by the implementation)
- Run as a small, headless Spring Boot process that speaks MCP over STDIO.
- Declare tools with annotations (`@McpTool`, `@McpToolParam`) so the framework registers them automatically.
- Keep the GitHub token out of source code by reading it from the environment.
- Turn GitHub HTTP failures, including primary and secondary rate limits, into clear error messages.
- Check tool input before making a network call.

### 2.3 Architectural decisions

These decisions were made by the project owner after the architecture review. They set the target behaviour. Neither is implemented yet; the gaps between each decision and the current code are listed with it.

#### AD-01: Repository access scope

| Field | Value |
|---|---|
| Status | **Accepted**, **[Proposed]** (not implemented) |
| Decision | Tools may access **public and private** repositories available to the configured GitHub token. Tool descriptions must state this accurately. |
| Context | The current descriptions say "public", while three of the four tools already return private data the token can see (review finding ARCH-07). |
| Rationale | Requirements work often happens in private repositories. Limiting the server to public data would remove the main use case. Wrong descriptions mislead both the model and the user about what data can be exposed. |

Gaps between AD-01 and the current implementation:

| Tool | Current behaviour | Gap |
|---|---|---|
| `list_repositories` | Description says "public". Calls `GET /users/{owner}/repos?type=public`, which GitHub documents as listing **public repositories only**, even when the token can see more. | **Behaviour and description both differ from AD-01.** Meeting the decision needs a different endpoint: for example `GET /user/repos` for the token owner's own repositories, or `GET /orgs/{org}/repos` for organisations. This is to be designed; see §16. |
| `get_repository` | Description says "public". Returns any repository the token can see, including private ones. | Behaviour already matches AD-01. **The description must change.** |
| `list_issues` | Description does not mention visibility. Returns issues from any repository the token can see. | Behaviour matches. The description should say private repositories are included. |
| `get_issue` | Same as `list_issues` | Same as `list_issues` |

Consequences:
- Because private data may be returned, the prompt-injection and data-exposure risks in §10.3 apply to private content as well.
- Results should include each repository's `visibility`, so users can see when private data is involved.
- The token's scopes become the only access control. Least-privilege token setup must be documented (§10.1).

#### AD-02: Pagination

| Field | Value |
|---|---|
| Status | **Accepted**, **[Proposed]** (not implemented) |
| Decision | **Client-controlled pagination with a server-enforced maximum page size.** |
| Context | List tools currently fetch one page of up to 100 items and silently drop the rest (ARCH-03, limitation L1). |
| Rationale | The client, and through it the model, decides how much data it needs and can fetch more when it does. The server's limit stops any single response from growing without bound, which also limits payload size (L2). |

Intended behaviour, to be confirmed during implementation:
- `list_repositories` and `list_issues` accept optional `page` and `perPage` parameters.
- The server enforces a maximum `perPage`. A larger request is reduced to the maximum or rejected, to be decided during implementation. The maximum cannot be higher than GitHub's own limit of 100.
- Each list result tells the client whether **more pages are available**, based on GitHub's `Link: rel="next"` header, so a list is never silently incomplete.
- Defaults apply when `page` and `perPage` are left out.

Consequences:
- `GitHubApiClient.get` returns only the body today. It must also expose response headers, at least `Link`, for the tools to report whether more pages exist.
- List tools must return a structure (items plus page information), not the raw GitHub array.
- AD-02 should be implemented **after** response trimming (§16, item 2). Otherwise each page still carries full GitHub objects.

---

## 3. Technology stack

| Concern | Technology | Version | Source |
|---|---|---|---|
| Language | Java | 21 | `pom.xml` `java.version` |
| Application framework | Spring Boot (`spring-boot-starter-parent`) | 4.1.2 | `pom.xml` |
| MCP server | Spring AI `spring-ai-starter-mcp-server` (via `spring-ai-bom`) | 2.0.0 | `pom.xml` |
| HTTP client | JDK `java.net.http.HttpClient` | JDK 21 | `GitHubApiClient` |
| Configuration binding | Spring Boot `@ConfigurationProperties` | — | `GitHubProperties` |
| Validation | `spring-boot-starter-validation` | managed by Boot | `pom.xml` (declared, **not used** in code) |
| Boilerplate | Lombok | managed by Boot | `pom.xml` (declared, **not used** in code) |
| Testing | `spring-boot-starter-test` (JUnit 5), JDK `com.sun.net.httpserver.HttpServer` | — | `pom.xml`, tests |
| Build | Maven Wrapper, `spring-boot-maven-plugin` | — | `mvnw`, `pom.xml` |
| External API | GitHub REST API, version header `2022-11-28` | — | `GitHubApiClient` |
| Logging | Spring Boot default logging: console (stdout) and file `logs/github-mcp-server.log` | — | `application.yml` |

---

## 4. System architecture

The system is one process with three parties: the **MCP client**, the **MCP server** (this application) and **GitHub**.

```mermaid
flowchart LR
    Client["MCP client"] <-->|"stdin/stdout: JSON-RPC<br/>plus log lines on stdout (L11)"| Server["github-mcp-server<br/>Spring AI MCP, SYNC"]
    Server -->|"HTTPS GET + Bearer token"| GitHub["api.github.com"]
    Env[("GITHUB_TOKEN")] -.-> Server
```

Key architectural facts:
- **Transport:** STDIO only (`spring.ai.mcp.server.stdio: true`). No HTTP or SSE endpoint is exposed (`spring.main.web-application-type: none`).
- **[Verified] stdout is shared.** Spring Boot's console log lines go to the same stdout stream as the MCP messages (§11.1, L11).
- **Execution model:** synchronous (`spring.ai.mcp.server.type: SYNC`). Each tool call blocks while its GitHub request runs.
- **Statelessness:** the application keeps no state between calls. There is no cache, database or session.
- **Direction:** the server only reads from GitHub (HTTP `GET`). It never writes to GitHub.
- **[Verified] Advertised capabilities.** The `initialize` response advertises `tools`, `resources`, `prompts`, `completions` and `logging`. Only tools are actually provided (§8.6).

See [diagrams/system-architecture.md](diagrams/system-architecture.md) for the context, deployment and layer views.

---

## 5. Component architecture

| Component | Kind | Responsibility | Depends on |
|---|---|---|---|
| `GithubMcpServerApplication` | Spring Boot entry point | Starts the context; turns on scanning for `@ConfigurationProperties` | Spring Boot |
| Spring AI MCP server (framework) | Auto-configuration | Finds `@McpTool` methods, builds tool schemas, checks arguments against them, registers tools, runs the STDIO JSON-RPC loop, sends calls to tools, turns exceptions into error results | `spring-ai-starter-mcp-server` |
| `RepositoryTools` | `@Component`, tool provider | Defines the 4 MCP tools, checks input, builds GitHub endpoint paths | `GitHubApiClient` |
| `GitHubApiClient` | `@Component`, integration client | Sends authenticated HTTP GET requests, turns HTTP status codes into exceptions, detects rate limits | `GitHubProperties`, JDK `HttpClient` |
| `GitHubProperties` | `@ConfigurationProperties("github.api")` | Holds the base URL, token and timeouts | `application.yml`, environment |

The startup log confirms registration: `McpServerAutoConfiguration : Registered tools: 4`.

See [diagrams/component-architecture.md](diagrams/component-architecture.md) for the component and class diagrams.

### 5.1 Design patterns in use
| Pattern | Where |
|---|---|
| Dependency injection (constructor injection) | `RepositoryTools` ← `GitHubApiClient` ← `GitHubProperties` |
| Gateway / API client | `GitHubApiClient` hides HTTP and authentication details from the tools |
| Externalised configuration | `GitHubProperties` bound from `application.yml` and environment variables |
| Declarative registration with annotations | `@McpTool` / `@McpToolParam`, found by the Spring AI annotation scanner |
| Guard clauses (fail fast) | Input checks at the top of each tool method |

### 5.2 SOLID assessment
| Principle | Observation |
|---|---|
| Single responsibility | Mostly followed. `GitHubApiClient` does both transport and error translation, which is acceptable at this size. `RepositoryTools` holds both repository and issue tools, despite its name. |
| Open/closed | A new tool can be added without changing the client. A new HTTP method, such as POST, would require changing `GitHubApiClient`. |
| Liskov substitution | Not applicable: there is no inheritance. |
| Interface segregation | Not applicable: there are no interfaces. |
| Dependency inversion | Not followed. `RepositoryTools` depends on the concrete class `GitHubApiClient`. Tests work around this by building the client directly instead of mocking it. |

---

## 6. Project package structure

```text
github-mcp-server/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/wrapper/
├── .mcp.json                         # local MCP client registration (untracked)
├── sdd/                              # this documentation (untracked)
├── src/main/java/com/aditya/github/mcp/
│   ├── GithubMcpServerApplication.java
│   ├── config/
│   │   ├── GitHubApiClient.java      # HTTP client to GitHub
│   │   └── GitHubProperties.java     # github.api.* settings
│   └── tools/
│       └── RepositoryTools.java      # 4 @McpTool methods
├── src/main/resources/
│   └── application.yml
└── src/test/java/com/aditya/github/mcp/
    ├── GithubMcpServerApplicationTests.java
    └── config/
        ├── GitHubApiClientIntegrationTest.java
        └── GitHubApiClientMockTest.java   # untracked
```

**Observation:** `GitHubApiClient` is in the `config` package but is an integration client, not configuration. A `client` or `github` package would describe it better (see section 16).

---

## 7. Class responsibilities

### 7.1 `GithubMcpServerApplication`
- `@SpringBootApplication`: component scanning from `com.aditya.github.mcp`.
- `@ConfigurationPropertiesScan`: registers `GitHubProperties` without an explicit `@EnableConfigurationProperties`.
- `main` calls `SpringApplication.run`.

### 7.2 `GitHubProperties`
A plain mutable JavaBean bound to the `github.api` prefix.

| Field | Type | Default in class | Value in `application.yml` |
|---|---|---|---|
| `baseUrl` | `String` | none (`null`) | `https://api.github.com` |
| `token` | `String` | none (`null`) | `${GITHUB_TOKEN}` |
| `connectTimeout` | `Duration` | 10 s | `10s` |
| `readTimeout` | `Duration` | 20 s | `20s` |

There are no validation annotations. **[Verified]** The application starts normally when `GITHUB_TOKEN` is not defined at all (see §10.3).

### 7.3 `GitHubApiClient`
- **Construction:** builds one `HttpClient` with `connectTimeout`. The client is reused for every request, since the bean is a singleton.
- **`String get(String endpoint)`:** the only public method.
  - Builds the URI as `baseUrl + endpoint` by string concatenation.
  - Sets the per-request `timeout` to `readTimeout`.
  - Sends these headers:

    | Header | Value |
    |---|---|
    | `Accept` | `application/vnd.github+json` |
    | `Authorization` | `Bearer <token>` |
    | `X-GitHub-Api-Version` | `2022-11-28` |
    | `User-Agent` | `github-mcp-server` |

  - Returns the body on **HTTP 200 only**. Every other status becomes an exception (section 13). Response headers are not returned to callers, which matters for AD-02.
- **`isRateLimitExceeded(response)`** (private): true if the status is 429, or `X-RateLimit-Remaining` is `0`, or a `Retry-After` header is present, or the lower-cased body contains `secondary rate limit` or `abuse detection`.
- **`createRateLimitException(response)`** (private): builds the message from `Retry-After` (seconds), or from `X-RateLimit-Reset` as a UTC instant when remaining is `0`, or falls back to "wait at least 60 seconds". It handles a non-numeric reset header.

### 7.4 `RepositoryTools`
- Holds the four `@McpTool` methods (section 8).
- Each method checks that its inputs are present, trims them, checks them against a regular expression, builds a relative endpoint path, and calls `GitHubApiClient.get`.
- Returns `String`: the raw GitHub JSON. It does not map, filter or reshape the response.
- The `@McpTool` declarations set only `name` and `description`. No tool annotations or titles are set (see §8.5).

---

## 8. MCP tool specifications

Shared behaviour of all four tools:
- **Output:** the raw JSON response body from GitHub, as a string, unchanged.
- **Argument checks, two stages:**
  1. **[Verified]** The framework checks arguments against the generated JSON schema before the method runs: type checks and required parameters (§8.4).
  2. The tool method then applies its own checks: blank values, regular expressions, allowed values.
- **Errors:** **[Verified]** every exception thrown by a tool, or by `GitHubApiClient.get` (section 13), reaches the client as a tool result with `isError: true` (§13.1).
- **Authentication:** every request sends the configured token.
- **Visibility:** under AD-01, tools may return private data the token can see. See the per-tool notes below and §2.3 for where the current code and descriptions differ.

### Tool: list_repositories

**Purpose:**
Lists repositories for a GitHub user or organisation. **Currently returns public repositories only** (see the AD-01 gap below).

**Input:**
| Parameter | Type | Required | Description (as declared) |
|---|---|---|---|
| `owner` | string | yes | GitHub username or organization name |

**Processing flow:**
1. The MCP client calls `list_repositories`.
2. The Spring AI MCP server checks the arguments against the schema and sends the call to `RepositoryTools.listRepositories(owner)`.
3. The tool rejects a `null` or blank `owner`, trims it, and checks it against `[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?`. This allows 1–39 characters, alphanumeric at both ends, with hyphens allowed inside.
4. It calls `GitHubApiClient.get("/users/{owner}/repos?type=public&per_page=100")`.
5. The client sends the authenticated GET and maps the status code.
6. On HTTP 200 the JSON array is returned to the MCP client.

**Output:**
The JSON array of repository objects from GitHub, unchanged, for **one page of up to 100 repositories**.

**Error scenarios (implemented):**
| Condition | Exception | Message |
|---|---|---|
| `owner` missing from the arguments | framework schema check | required property 'owner' not found |
| `owner` null or blank | `IllegalArgumentException` | GitHub owner is required |
| `owner` fails the regex | `IllegalArgumentException` | Invalid GitHub owner name |
| Owner does not exist (HTTP 404) | `IllegalArgumentException` | GitHub resource not found. |
| Any `GitHubApiClient` error | see section 13 | — |

**[Verified] Observed behaviour:**
- `/users/{owner}` works for organisations as well as users. A call with `spring-projects` returned 75 repositories.
- The invalid owner `-bad-` gives `isError: true` with the text `Error invoking method: listRepositories` followed by `Invalid GitHub owner name`.
- Responses are large: about **450 KB for 75 repositories** (`spring-projects`) and about **59 KB for 11 repositories** (`Aditya1224`). Both were too large for the client to show inline.

**[Limitation]**
- Owners with more than 100 public repositories are **cut off silently** at 100 (L1).
- **AD-01 gap:** the endpoint returns public repositories only, and the description says "public". Neither matches AD-01.

**[Proposed]**
- Pagination as in AD-02.
- An endpoint choice that returns private repositories the token can see (AD-01).
- Compact output (§16).

### Tool: get_repository

**Purpose:**
Returns details of one repository, public or private, that the token can see.

**Input:**
| Parameter | Type | Required | Description |
|---|---|---|---|
| `owner` | string | yes | GitHub username or organization name |
| `repo` | string | yes | Repository name |

**Processing flow:**
1. The MCP client calls `get_repository`.
2. The framework checks the arguments against the schema and sends the call to `RepositoryTools.getRepository(owner, repo)`.
3. The tool rejects a null or blank `owner` or `repo`, trims both, and checks `owner` against `[A-Za-z0-9-]{1,39}` and `repo` against `[A-Za-z0-9._-]{1,100}`.
4. It calls `GitHubApiClient.get("/repos/{owner}/{repo}")`.
5. The client sends the authenticated GET and maps the status code.
6. On HTTP 200 the repository JSON object is returned.

**Output:**
The repository JSON object from GitHub, unchanged.

**Error scenarios (implemented):**
| Condition | Exception | Message |
|---|---|---|
| Required argument missing | framework schema check | required property ... not found |
| `owner` or `repo` null or blank | `IllegalArgumentException` | Owner and repository name are required |
| Regex failure | `IllegalArgumentException` | Invalid owner or repository name |
| Repository not found or not visible to the token (HTTP 404) | `IllegalArgumentException` | GitHub resource not found. |
| Any `GitHubApiClient` error | see section 13 | — |

**[Limitation] AD-01 gap:** the declared description is "Get details of a specific **public** GitHub repository". The behaviour (private repositories are returned) is what AD-01 wants. The description is not.

### Tool: list_issues

**Purpose:**
Lists issues in a repository, filtered by state.

**Input:**
| Parameter | Type | Required | Description |
|---|---|---|---|
| `owner` | string | yes | GitHub username or organization name |
| `repo` | string | yes | Repository name |
| `state` | string | no | Issue state: open, closed, or all |

**Processing flow:**
1. The MCP client calls `list_issues`.
2. The framework checks the arguments against the schema and sends the call to `RepositoryTools.listIssues(owner, repo, state)`.
3. The tool checks `owner` and `repo` as `get_repository` does. If `state` is null or blank it becomes `open`. It is trimmed, lower-cased, and must be `open`, `closed` or `all`.
4. It calls `GitHubApiClient.get("/repos/{owner}/{repo}/issues?state={state}&per_page=100")`.
5. The client sends the authenticated GET and maps the status code.
6. On HTTP 200 the JSON array is returned.

**Output:**
The JSON array of issue objects from GitHub, unchanged, for one page of up to 100.

**Error scenarios (implemented):**
| Condition | Exception | Message |
|---|---|---|
| Required argument missing | framework schema check | required property ... not found |
| `owner` or `repo` null or blank | `IllegalArgumentException` | Owner and repository name are required |
| Regex failure | `IllegalArgumentException` | Invalid owner or repository name |
| `state` not open, closed or all | `IllegalArgumentException` | State must be open, closed, or all |
| HTTP 404 | `IllegalArgumentException` | GitHub resource not found. |
| Any `GitHubApiClient` error | see section 13 | — |

**[Limitation]**
- The GitHub issues endpoint also returns **pull requests**, which carry a `pull_request` field. The tool does not filter them out.
- More than 100 results are cut off silently, as in `list_repositories` (L1).
- `toLowerCase()` uses the default locale. `RepositoryTools` does not use `Locale.ROOT`, unlike `GitHubApiClient`.
- The schema declares `state` as a free string. The allowed values appear only in the description, not as a schema `enum`.

**[Proposed]** Pagination as in AD-02, a pull-request filter, and a description that mentions private repositories (AD-01).

### Tool: get_issue

**Purpose:**
Returns one issue, or a pull request, since GitHub exposes pull requests through the issues API.

**Input:**
| Parameter | Type | Required | Description |
|---|---|---|---|
| `owner` | string | yes | GitHub username or organization name |
| `repo` | string | yes | Repository name |
| `issueNumber` | int (schema: `integer`, `int32`) | yes | GitHub issue number |

**Processing flow:**
1. The MCP client calls `get_issue`.
2. The framework checks the arguments against the schema, including the integer type of `issueNumber`, and sends the call to `RepositoryTools.getIssue(owner, repo, issueNumber)`.
3. The tool checks `owner` and `repo` as above, and that `issueNumber > 0`.
4. It calls `GitHubApiClient.get("/repos/{owner}/{repo}/issues/{issueNumber}")`.
5. The client sends the authenticated GET and maps the status code.
6. On HTTP 200 the issue JSON object is returned.

**Output:**
The issue JSON object from GitHub, unchanged. Comments are not included.

**Error scenarios (implemented):**
| Condition | Raised by | Message |
|---|---|---|
| `issueNumber` missing | framework schema check **[Verified]** | Tool (get_issue) input validation failed: ... required property 'issueNumber' not found |
| `issueNumber` not an integer, such as `"abc"` | framework schema check **[Verified]** | Tool (get_issue) input validation failed: ... /issueNumber: string found, integer expected |
| `owner` or `repo` null or blank | `IllegalArgumentException` | Owner and repository name are required |
| Regex failure | `IllegalArgumentException` | Invalid owner or repository name |
| `issueNumber <= 0` | `IllegalArgumentException` | Issue number must be positive |
| Issue not found (HTTP 404) | `IllegalArgumentException` | GitHub resource not found. |
| Any `GitHubApiClient` error | see section 13 | — |

### 8.1 Validation consistency
| Tool | Owner regex |
|---|---|
| `list_repositories` | `[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?`: strict, no hyphen at the start or end |
| `get_repository`, `list_issues`, `get_issue` | `[A-Za-z0-9-]{1,39}`: lenient; accepts `-bad-` |

The rules differ, and the same check is written out four times (see section 16).

### 8.2 Tool descriptions compared with AD-01
| Tool | Declared description | Matches AD-01? |
|---|---|---|
| `list_repositories` | List public GitHub repositories for a GitHub owner | No: AD-01 includes private repositories (behaviour also differs; §2.3) |
| `get_repository` | Get details of a specific public GitHub repository | No: wrong description; behaviour already matches |
| `list_issues` | List issues from a GitHub repository | Partly: accurate, but does not say private repositories are included |
| `get_issue` | Get details of a specific GitHub issue | Partly: as for `list_issues` |

### 8.3 Pagination compared with AD-02
| Tool | Current | AD-02 target **[Proposed]** |
|---|---|---|
| `list_repositories` | Fixed `per_page=100`, first page only, no indication of more | Optional `page` and `perPage`; server-enforced maximum page size; result says whether more pages exist |
| `list_issues` | Same | Same |
| `get_repository`, `get_issue` | Single object, not paginated | No change |

### 8.4 [Verified] Tool schemas as clients see them
`tools/list` returns the four tools with input schemas generated from the method signatures. All use JSON Schema draft 2020-12.

| Tool | Properties | `required` |
|---|---|---|
| `list_repositories` | `owner: string` | `owner` |
| `get_repository` | `owner: string`, `repo: string` | `owner`, `repo` |
| `list_issues` | `owner: string`, `repo: string`, `state: string` | `owner`, `repo` |
| `get_issue` | `owner: string`, `repo: string`, `issueNumber: integer (int32)` | `owner`, `repo`, `issueNumber` |

Parameter descriptions match the `@McpToolParam` texts. Each tool's `title` is the same as its name.

### 8.5 [Verified] Tool annotations as clients see them
Every tool is sent with the same annotations, because `@McpTool` sets none:

```json
"annotations": {"title": "", "readOnlyHint": false, "destructiveHint": true, "idempotentHint": false, "openWorldHint": true}
```

**[Limitation]** All four tools only make HTTP `GET` requests. They are read-only and idempotent, yet clients are told they may be destructive and are not idempotent (review finding ARCH-02, limitation L15).

### 8.6 [Verified] Server capabilities
The `initialize` response reports server `github-mcp-server` version `0.0.1`, and these capabilities:

| Capability | Provided by the project? |
|---|---|
| `tools` (`listChanged: true`) | Yes: 4 tools |
| `resources` (`subscribe: false`, `listChanged: true`) | No |
| `prompts` (`listChanged: true`) | No |
| `completions` | No |
| `logging` | No project use |

The unused capabilities are turned on by the Spring AI auto-configuration defaults (startup log: "Enable resources capabilities", "Enable prompts capabilities", and so on) (L16).

---

## 9. GitHub API integration

| Aspect | Implementation |
|---|---|
| Base URL | `github.api.base-url` = `https://api.github.com` (can be changed, which the tests use) |
| HTTP methods | `GET` only |
| Endpoints used | `/users/{owner}/repos`, `/repos/{owner}/{repo}`, `/repos/{owner}/{repo}/issues`, `/repos/{owner}/{repo}/issues/{n}`; `/user` in the integration test only |
| API version | `X-GitHub-Api-Version: 2022-11-28` |
| Media type | `application/vnd.github+json` |
| Timeouts | connect 10 s (on `HttpClient`), read 20 s (per-request `timeout`) |
| Response handling | 200 → body as `String`. No JSON parsing anywhere in the application. Headers are not passed to callers. |
| Success codes | Only `200` is treated as success. Other 2xx or 3xx codes become errors. |
| Redirects | Not configured, so the JDK default `Redirect.NEVER` applies. A 301 for a renamed repository becomes "HTTP status: 301". |
| Pagination | Not implemented. `per_page=100`, first page only. **[Proposed]** AD-02 |
| Repository visibility | `/users/{owner}/repos` lists public repositories only. `/repos/...` endpoints return whatever the token can see. **[Proposed]** AD-01 |
| Retries / backoff | Not implemented. Rate limits are detected and reported, but not retried. |
| Conditional requests (ETag) | Not implemented |
| Rate-limit detection | Implemented (uncommitted, but included in the built JAR): see section 13 and [sequence-diagrams.md §4](diagrams/sequence-diagrams.md#4-rate-limit-decision-githubapiclient) |
| URL encoding | Not applied. Input checks limit values to safe characters, which stops path and query injection for the current tools. |

---

## 10. Authentication and security

### 10.1 Token management
- The token comes from the environment variable `GITHUB_TOKEN` through the placeholder `github.api.token: ${GITHUB_TOKEN}`.
- `.mcp.json` passes `GITHUB_TOKEN` to the server process by referring to the parent environment (`"${GITHUB_TOKEN}"`), so the value is not written in the file.
- The token is sent as `Authorization: Bearer <token>` on every request.
- The type of token (classic or fine-grained PAT) and its scopes are not set by the code. Least privilege is the operator's responsibility.
- **Under AD-01, the token's scopes are the only access control.** Whatever repositories the token can read, the tools can return. A fine-grained PAT limited to the needed repositories, with read-only *Metadata* and *Issues* permissions, is the recommended setup. **[Proposed]** Document this in `README.md`.

### 10.2 Sensitive information handling
| Control | Status |
|---|---|
| Token in source or `application.yml` | No: placeholder only |
| Token written to logs by project code | No: the project code does no logging at all |
| Token in exception messages | No: messages contain only the status, headers and fixed text |
| `.gitignore` protects `.env`, `.env.*`, `*.pem`, `*.key`, `logs/` | Yes |
| Test token | `GitHubApiClientMockTest` uses the literal `"test-token"` against a local server, which is harmless |

### 10.3 Security observations
1. **[Verified] No fail-fast check on the token.** With `GITHUB_TOKEN` removed from the environment, the server **started normally** (`Started GithubMcpServerApplication in 3.677 seconds`) and answered `initialize`. Nothing checks the token at startup. The failure only appears on the first tool call, as an authentication error from GitHub. The 401 itself was not observed, because the probe made no GitHub calls; it is the expected result based on the code.
2. **Raw GitHub payloads are passed straight to the AI client.** Issue bodies and repository descriptions are text written by third parties. They reach the language model unchanged, so they can carry **prompt-injection** content. Under AD-01 this includes private content.
3. **Private data access.** `get_repository`, `list_issues` and `get_issue` return private data that the token can see. This is **intended under AD-01**. The open problem is that tool descriptions do not say so (§8.2).
4. **[Verified] Error text includes Java internals.** Tool errors reach the client prefixed with `Error invoking method: <javaMethodName>` and a Windows line ending (`\r\n`). This leaks implementation names. It does not leak secrets.
5. **Input checks** with fixed character sets protect the endpoint paths from traversal and query injection. **[Verified]** The framework schema check also rejects wrong types and missing required arguments before project code runs.
6. **Transport security:** HTTPS to GitHub through the JDK's default trust store. STDIO is local to the machine, so no network listener is exposed.

---

## 11. Configuration management

`src/main/resources/application.yml`:

| Key | Value | Effect |
|---|---|---|
| `spring.application.name` | `github-mcp-server` | Application name in logs |
| `spring.main.web-application-type` | `none` | No embedded web server |
| `spring.main.banner-mode` | `off` | No banner on stdout |
| `spring.ai.mcp.server.name` / `version` | `github-mcp-server` / `0.0.1` | Server identity reported to MCP clients (**[Verified]** in the `initialize` response) |
| `spring.ai.mcp.server.type` | `SYNC` | Synchronous tool execution |
| `spring.ai.mcp.server.stdio` | `true` | STDIO transport |
| `spring.ai.mcp.server.annotation-scanner.enabled` | `true` | Finds `@McpTool` beans automatically |
| `github.api.base-url` | `https://api.github.com` | GitHub endpoint |
| `github.api.token` | `${GITHUB_TOKEN}` | Token from the environment |
| `github.api.connect-timeout` / `read-timeout` | `10s` / `20s` | HTTP timeouts |
| `logging.file.name` | `logs/github-mcp-server.log` | File logging, relative to the working directory, **in addition to** console logging |

Other configuration:
- **Profiles:** none defined. The log shows `No active profile set, falling back to 1 default profile`.
- **`.mcp.json`:** registers the server as `github-requirements`. It runs `java -jar` on an **absolute Windows path** to `target/github-mcp-server-0.0.1.jar`, so the project must be built (`mvnw package`) before a client can start it, and the file only works on this machine.
- **No configuration exists yet for AD-02's maximum page size.** **[Proposed]** Add a `github.api.*` property for it.

### 11.1 [Verified] Console logging on the STDIO channel
`application.yml` adds a file appender but does not turn off or redirect console logging. Spring Boot's console appender writes to **stdout**, which is the MCP channel.

Observed in the runtime probe (§14.3):
- Stdout carried **20 lines**: **14 plain-text log lines** and 6 JSON-RPC messages. Stderr was empty.
- Log lines appeared during startup **and between protocol responses**. Two `ToolInputValidator` WARN lines were written between the `tools/list` response and the next tool result.

Spring AI 2.0.0 does **not** move console output away from stdout in STDIO mode. The MCP STDIO transport requires stdout to carry only MCP messages. Claude Code works today because it ignores lines it cannot parse; a stricter client may fail (L11, ARCH-01).

---

## 12. Application execution flow

1. The MCP client reads `.mcp.json` and runs `java -jar …/github-mcp-server-0.0.1.jar` with `GITHUB_TOKEN` in the environment.
2. Spring Boot starts without a web server or banner and loads `application.yml`. **[Verified]** Startup log lines are written to stdout and to the log file. Startup succeeds even without `GITHUB_TOKEN`.
3. `@ConfigurationPropertiesScan` binds `GitHubProperties`.
4. Beans are created: `GitHubApiClient` (which builds the `HttpClient`), then `RepositoryTools`.
5. The Spring AI annotation scanner finds the 4 `@McpTool` methods. `McpServerAutoConfiguration` logs `Registered tools: 4`, turns on the tools, resources, prompts and completions capabilities, and starts the STDIO transport.
6. The client sends `initialize`. The server replies with its name, version and capabilities, negotiating the protocol version: `2025-11-25` with Claude Code, `2025-06-18` in the probe. The client then calls `tools/list`.
7. For each `tools/call`:
   1. The framework checks the arguments against the tool's JSON schema. If that fails, it returns an error result without calling project code.
   2. Otherwise it calls the matching method, which checks input → `GitHubApiClient.get` → GitHub → returns the JSON string or throws.
   3. A thrown exception becomes a tool result with `isError: true`.
8. The process runs until the client closes it.

See [sequence-diagrams.md](diagrams/sequence-diagrams.md) for startup, success and error sequences.

---

## 13. Error-handling strategy

### 13.1 Approach
- Errors are reported with **standard unchecked JDK exceptions**: `IllegalArgumentException` for bad input or a missing resource, and `IllegalStateException` for everything else.
- There is **no custom exception type**, no `@ControllerAdvice`-style central handler, and **no logging** in project code.
- Project code does not decide how an exception becomes an MCP response. **Spring AI does.**

**[Verified] How errors reach the client.** Both kinds of failure produce a **successful JSON-RPC response** whose result is a tool error. Neither produces a JSON-RPC protocol error.

| Failure | What the client receives (example from the probe) |
|---|---|
| Exception thrown by a tool method or by `GitHubApiClient` | `{"content":[{"type":"text","text":"Error invoking method: listRepositories\r\nInvalid GitHub owner name"}],"isError":true}` |
| Arguments fail the framework schema check | `{"content":[{"type":"text","text":"Tool (get_issue) input validation failed: Validation failed: JSON schema validation errors: [/issueNumber: string found, integer expected]"}],"isError":true}` |

Consequences:
- The exception **type** (`IllegalArgumentException` against `IllegalStateException`) is **not visible** to the client. Only the message text is.
- The text has the framework prefix `Error invoking method: <javaMethodName>` and a `\r\n` separator (§10.3 item 4).
- **[Verified]** Schema check failures are also logged at WARN by `i.m.util.ToolInputValidator`. Because of §11.1, that log line appears on stdout.

### 13.2 `GitHubApiClient` status mapping (implemented)
| Condition | Exception | Message |
|---|---|---|
| HTTP 200 | — | body returned |
| HTTP 401 | `IllegalStateException` | GitHub authentication failed. Check your token. |
| HTTP 403/429 with rate-limit signals | `IllegalStateException` | GitHub API rate limit exceeded. + one of: Retry after *N* seconds. / Retry after *instant* UTC. / Wait before retrying. Reset header is invalid. / Wait at least 60 seconds before retrying. |
| HTTP 403 without rate-limit signals | `IllegalStateException` | GitHub access forbidden. Check token permissions. |
| HTTP 404 | `IllegalArgumentException` | GitHub resource not found. |
| Any other status (including 201, 204, 3xx, 5xx) | `IllegalStateException` | GitHub API request failed. HTTP status: *code* |
| `IOException` (DNS, connect, TLS, timeout) | `IllegalStateException` (cause kept) | Unable to communicate with GitHub API. |
| `InterruptedException` | `IllegalStateException` (cause kept); interrupt flag restored | GitHub API request interrupted. |

This mapping is checked by unit tests (§14.1). It was not exercised in the runtime probe, which made no GitHub calls.

### 13.3 Observations
- **404 is reported as `IllegalArgumentException`.** This tells callers that "not found" means "your input was wrong", which is usually true here. It also mixes a remote result with a local validation failure of the same type. Since the type is not visible to the client (§13.1), this matters only inside the Java code.
- **GitHub's own error message is thrown away.** The `message` and `documentation_url` fields in GitHub's error body are not included, so useful detail is lost. For example, GitHub explains a 403 caused by a fine-grained token missing a permission.
- **Timeouts** show up as the generic "Unable to communicate" message. `HttpTimeoutException` is not told apart from other I/O failures.

---

## 14. Testing strategy

### 14.1 Test inventory
| Test class | Type | What it covers | Notes |
|---|---|---|---|
| `GithubMcpServerApplicationTests` | Spring context test (`@SpringBootTest`) | The full context starts, including MCP auto-configuration and tool registration | No assertions besides startup |
| `GitHubApiClientMockTest` (untracked) | Component test with a local HTTP stub | `GitHubApiClient` mapping for 200, 401, 403, 404, 500, primary rate limit, secondary rate limit, 429, and 403 versus rate-limit distinction: **9 tests** | Uses the JDK `HttpServer` on a random port. No external dependency, no mocking library. |
| `GitHubApiClientIntegrationTest` | Live integration test | Real authentication against `GET /user` | **Skipped** through `Assumptions` when `GITHUB_TOKEN` is missing. Asserts the hard-coded login `Aditya1224`, so it passes only with the author's token. |

### 14.2 Automated test results
`./mvnw test` with `GITHUB_TOKEN` set: **11 tests, 0 failures, 0 errors, 0 skipped.**

Surefire also reported: *"Surefire is going to kill self fork JVM. The exit has elapsed 30 seconds after System.exit(0)."* The likely cause is that `@SpringBootTest` starts the real STDIO MCP server, which keeps non-daemon threads alive. This adds about 30 seconds to every build.

### 14.3 Runtime verification (manual, not part of the test suite)
During the architecture review, the built JAR was run as a child process. JSON-RPC messages were written to its stdin, and stdout and stderr were captured separately. **No request reached GitHub**: the tool inputs were deliberately invalid.

| Probe | Input | Result |
|---|---|---|
| Handshake | `initialize`, `notifications/initialized` | Server info and capabilities returned (§8.6) |
| Discovery | `tools/list` | 4 tools, schemas and annotations as in §8.4–§8.5 |
| Tool exception | `list_repositories` with owner `-bad-` | `isError: true`, `Error invoking method: listRepositories\r\nInvalid GitHub owner name` |
| Schema type check | `get_issue` with `issueNumber: "abc"` | `isError: true`, schema validation message |
| Schema required check | `get_issue` without `issueNumber` | `isError: true`, schema validation message |
| Stream content | all of the above | stdout: 20 lines, of which 14 were logs; stderr: empty (§11.1) |
| Startup without token | `GITHUB_TOKEN` removed; `initialize` | Started normally and answered |
| Build content | Inspect `GitHubApiClient.class` in the JAR | Contains the uncommitted rate-limit code |

These checks are **not automated**. If the system changes, the results could become wrong without any test failing.

### 14.4 Mocking strategy
- A real HTTP stub server (`com.sun.net.httpserver.HttpServer`) is used instead of Mockito. This tests real HTTP behaviour, headers and status codes end to end through the JDK client. That is a sound choice.
- `GitHubProperties` is built by hand, which shows the client can be tested without Spring.

### 14.5 Coverage gaps
| Area | Covered? |
|---|---|
| `RepositoryTools` input validation (blank, regex, state, issue number) | **No** |
| Endpoint paths built by each tool | **No** |
| Tool registration by name, description and parameter schema | **No** automated test; checked manually only (§14.3) |
| Tool annotations | **No** automated test; checked manually only |
| MCP end-to-end call through STDIO | **No** automated test; checked manually only |
| "Stdout carries only protocol messages" | **No**: this check fails today (§11.1) |
| Request headers sent, such as the Authorization format | **No**: the stub does not check them |
| `IOException`, timeout and interrupt paths | **No** |
| Rate-limit reset parsing (valid instant, invalid header), 60-second fallback | Partly: the primary-limit test checks only the prefix |
| A coverage tool (JaCoCo) | Not configured |

---

## 15. Architectural limitations

Each item is grounded in the current code. Items marked **[Verified]** were confirmed at runtime. Review finding IDs are shown for cross-reference.

| # | Limitation | Impact | Review ID |
|---|---|---|---|
| L1 | **No pagination.** Lists stop at 100 items without saying so. Target design: AD-02. | Incomplete data for large organisations or repositories, and nothing tells the caller | ARCH-03 |
| L2 | **Raw, unfiltered JSON returned.** Full GitHub objects, with dozens of URL fields each. **[Verified]** about 450 KB for 75 repositories. | Tool results exceed client output limits and waste model context | ARCH-04 |
| L3 | **Synchronous, one request at a time** (`SYNC` mode, blocking `HttpClient.send`). | Acceptable for one local client. Does not scale to concurrent use. | ARCH-20 |
| L4 | **No retry, backoff or caching.** | Rate limits and short-lived 5xx errors go straight back to the user. Repeated reads cost API quota. | — |
| L5 | **STDIO-only, single-tenant deployment.** One process per client, one token per process. | Cannot be shared as a remote service as built | ARCH-20 |
| L6 | **No startup check on configuration.** **[Verified]** The server starts without `GITHUB_TOKEN`. | A bad or missing token is found only on the first call | ARCH-06 |
| L7 | **Concrete-class coupling and no domain model.** Tools depend on `GitHubApiClient` directly. There are no DTOs. | Harder to unit-test tools and to change the response shape later | ARCH-15 |
| L8 | **Validation written out four times, with different owner regexes.** | Risk that the rules drift further apart | ARCH-10 |
| L9 | **No observability.** No logging in project code, no metrics, no request IDs. | Hard to diagnose failures in the field | — |
| L10 | **Only HTTP 200 counts as success; redirects are not followed.** | Renamed repositories (301) fail | ARCH-14 |
| L11 | **[Verified] Console logs written to the STDIO protocol channel.** 14 of 20 stdout lines were logs, some between responses. | Breaks the MCP STDIO rule. Clients that do not skip bad lines may fail. | ARCH-01 |
| L12 | **Unused dependencies** (`spring-boot-starter-validation`, Lombok). | Extra dependencies and confusion about how validation is meant to work | ARCH-16 |
| L13 | **Machine-specific `.mcp.json`** (absolute path). | Not portable for other developers | ARCH-19 |
| L14 | **Third-party text reaches the model unchanged**, including private content under AD-01. | Exposure to prompt injection from issue and repository content | ARCH-05 |
| L15 | **[Verified] Read-only tools advertised as destructive.** `readOnlyHint: false`, `destructiveHint: true`, `idempotentHint: false`, empty `title`. | Clients may ask for unnecessary confirmation and avoid retries; misleading safety metadata | ARCH-02 |
| L16 | **[Verified] Unused capabilities advertised.** `resources`, `prompts`, `completions` and `logging` are advertised with no content behind them. | Noise for clients; misleading server description | ARCH-18 |
| L17 | **Tool descriptions and `list_repositories` behaviour do not match AD-01.** | Users and the model are misinformed about data scope. Private repositories cannot be listed. | ARCH-07 |
| L18 | **[Verified] Tool error text exposes Java method names** (`Error invoking method: ...`), and GitHub's own error detail is dropped. | Less helpful errors for the model; internal names leak | ARCH-09 |
| L19 | **`list_issues` returns pull requests as issues.** | Inflated counts and mixed content in requirements analysis | ARCH-08 |

---

## 16. Future enhancement recommendations

> Everything in this section is **[Proposed]**. None of it is implemented.

### 16.1 High priority
1. **STDIO-safe logging:** send console logging to stderr or turn it off, keep the file appender, and add an automated test that every stdout line is a JSON-RPC message. *(L11)*
2. **Response shaping:** parse JSON (Jackson is already present through Spring Boot) and return compact records such as `RepositorySummary(name, fullName, description, visibility, htmlUrl, …)` and `IssueSummary(number, title, state, labels, author, htmlUrl, isPullRequest)`. Include `visibility` to support AD-01. Add a filter to exclude pull requests in `list_issues`. *(L2, L19)*
3. **Pagination as in AD-02:**
   - Optional `page` and `perPage` parameters on the list tools.
   - A configurable server maximum for `perPage`, no higher than 100.
   - A "more pages available" indicator taken from the `Link` header, which requires `GitHubApiClient` to expose response headers.
   - Do this after item 2. *(L1)*
4. **Repository access as in AD-01:**
   - Correct the four tool descriptions (§8.2).
   - Redesign `list_repositories` so it can include private repositories the token can see, for example `GET /user/repos` for the token owner and `GET /orgs/{org}/repos` for organisations. The exact endpoint and parameter design is still open (Appendix A, A9).
   - Document least-privilege token setup. *(L17)*
5. **Tool annotations:** declare `readOnlyHint = true`, `destructiveHint = false`, `idempotentHint = true`, `openWorldHint = true` and a readable `title` on each `@McpTool`. *(L15)*
6. **Fail fast on configuration:** add `@Validated` with `@NotBlank` on `token` and `baseUrl` in `GitHubProperties`. This makes use of the validation starter already declared. *(L6, L12)*
7. **Tool and contract tests:**
   - Unit tests for `RepositoryTools` (validation, endpoint paths).
   - An automated STDIO contract test that turns §14.3 into a repeatable test: `tools/list` names, schemas and annotations, error results, and stdout purity. *(§14.5)*

### 16.2 Medium priority
8. **Central input validation:** move the owner, repo and issue checks into one `GitHubInputValidator` (or Bean Validation on records), with one owner regex. Declare `state` as an enum in the schema. Use `Locale.ROOT`. *(L8)*
9. **Richer errors:**
   - A `GitHubApiException` carrying the status, GitHub's `message`, `documentation_url` and retry hint.
   - Tell timeouts apart from other I/O failures.
   - Consider returning clean error text without the framework's method-name prefix. *(L18)*
10. **Introduce a port:** define a `GitHubClient` interface implemented by `GitHubApiClient`, and move it to a `client` package. *(L7, §6)*
11. **Resilience:** bounded retry with backoff for 5xx and secondary rate limits, using `Retry-After`. Optional ETag/`If-None-Match` caching. *(L4)*
12. **Redirect handling:** `HttpClient.Redirect.NORMAL`, and accept 2xx rather than only 200. *(L10)*
13. **Observability:** log tool calls and GitHub status at DEBUG to the file only, never the token. *(L9)*
14. **Test hygiene:**
    - Stop the STDIO server from starting in `@SpringBootTest` (for example with a test property) to remove the 30-second surefire hang.
    - Make the integration test check a non-empty `login` instead of a hard-coded user name.
    - Add JaCoCo.
15. **Capabilities:** turn off unused capabilities, or add real prompts or resources. *(L16)*

### 16.3 Longer term
16. **New tools for requirements engineering:** issue comments, labels, milestones, search (`/search/issues`), and pull request details, in line with the project's stated purpose.
17. **Remote transport:** Streamable HTTP or SSE transport with per-user authentication, for shared deployment. *(L5)*
18. **Async/reactive mode** if concurrent use becomes a requirement. *(L3)*
19. **Prompt-injection mitigation:** clearly mark untrusted fields in tool output, and document the risk for client users. *(L14)*
20. **Portable client registration:** a relative path or a documented build-and-register step in `README.md`, plus a fuller README. *(L13)*

---

## Appendix A: Assumptions and open questions

| # | Item | Type | Status |
|---|---|---|---|
| A1 | The business objectives in §2.1 come from the project name and the `pom.xml` description. There are no written requirements. | Assumption | Open |
| A2 | How Spring AI 2.0.0 turns thrown exceptions into MCP responses | Open question | **Resolved (v1.1):** tool result with `isError: true` and the text `Error invoking method: <method>\r\n<message>` (§13.1) |
| A3 | Startup behaviour when `GITHUB_TOKEN` is completely undefined | Open question | **Resolved (v1.1):** the server starts normally (§10.3) |
| A4 | Whether Spring AI 2.0.0 STDIO mode sends console logging away from stdout | Open question | **Resolved (v1.1):** it does not; logs appear on stdout (§11.1) |
| A5 | The uncommitted rate-limit code and the untracked mock test are treated as part of the design. | Assumption | Open. The built JAR includes the code. |
| A6 | The token's type and scopes are not known from the repository. | Unknown | Open. More important under AD-01. |
| A7 | How the framework handles a missing or non-integer `issueNumber` | Open question (v1.0 §8) | **Resolved (v1.1):** rejected by JSON-schema checking before the method runs (§8, `get_issue`) |
| A8 | The runtime results in §14.3 come from one manual run on the author's machine, with the JAR built from the working tree. | Assumption | Open |
| A9 | AD-01: which endpoint or endpoints `list_repositories` should use to include private repositories (`/user/repos`, `/orgs/{org}/repos`, or a combination), and how a user is told apart from an organisation | Open question | Open |
| A10 | AD-02: the value of the server maximum page size, the default page size, and whether a request above the maximum is reduced or rejected | Open question | Open |
| A11 | The exact `@McpTool` attribute names for tool annotations in Spring AI 2.0.0 | Open question | Open; check before implementing §16 item 5 |
