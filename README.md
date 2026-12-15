# GitHub Requirements MCP Server

A [Model Context Protocol](https://modelcontextprotocol.io) (MCP) server that lets an AI assistant such as Claude Code read GitHub repositories and issues, as input for requirements engineering.

It is a headless Spring Boot application that speaks MCP over **STDIO**. The MCP client starts the JAR as a child process, discovers the tools, and calls them. Each tool validates its input and makes one authenticated `GET` request to the GitHub REST API. `list_repositories` returns a compact, paginated summary; the other tools return GitHub's JSON response.

## Tools

All tools are read-only.

| Tool | Parameters | GitHub endpoint |
|---|---|---|
| `list_repositories` | all optional: `visibility` = `all` (default), `public` or `private`; `page` (default 1); `perPage` (default 30, maximum 35) | `GET /user/repos?visibility={visibility}&affiliation=owner&sort=full_name&direction=asc&per_page={perPage}&page={page}` |
| `get_repository` | `owner`, `repo` (required) | `GET /repos/{owner}/{repo}`; compact result of 19 fields |
| `list_issues` | `owner`, `repo` (required); `state` = `open` (default), `closed` or `all`; `page` (default 1); `perPage` (default 30, maximum 35) | `GET /repos/{owner}/{repo}/issues?state={state}&per_page={perPage}&page={page}`; pull requests removed from the result |
| `get_issue` | `owner`, `repo`, `issueNumber` (required) | `GET /repos/{owner}/{repo}/issues/{issueNumber}`; a pull request number is rejected |

GitHub errors are turned into clear messages: authentication failure (401), missing permissions (403), not found (404), and primary or secondary rate limits (403/429, with the retry time when GitHub gives one). Short outages (HTTP 502, 503, 504 or a refused connection) are retried a few times before an error is returned; rate limits are reported, never retried.

### `list_repositories`

Lists the repositories **owned by the user the token belongs to**, including **private** ones the token can see. It does not list other users' or organisations' repositories, or repositories where you are only a collaborator.

Example result:

```json
{
  "items": [
    {
      "name": "github-mcp-server",
      "fullName": "your-login/github-mcp-server",
      "description": "GitHub Requirements Engineering MCP Server",
      "visibility": "public",
      "htmlUrl": "https://github.com/your-login/github-mcp-server",
      "defaultBranch": "main",
      "openIssuesCount": 1,
      "updatedAt": "2026-11-14T21:46:00Z"
    }
  ],
  "pagination": { "page": 1, "perPage": 30, "itemCount": 1, "hasNextPage": false },
  "filter": { "visibility": "all", "affiliation": "owner" }
}
```

- Ask for the next page while `hasNextPage` is `true`. There is no total count.
- `perPage` above 35, `page` below 1, or an unknown `visibility` is rejected with an error before GitHub is called.
- `openIssuesCount` includes open pull requests, as GitHub counts them.
- Repository descriptions are text written by repository owners; treat them as untrusted.
- Every tool returns compact results, never GitHub's raw JSON. Text written by GitHub users (repository descriptions, topics and homepages, issue titles, bodies, labels and user names) is passed on unchanged: treat it as untrusted. Each tool's description names these fields.

**Changed in TASK-002 (breaking):** the `owner` parameter was removed. A call that still passes `owner` is not rejected: the argument is ignored and your own repositories are returned. The result is no longer GitHub's raw array, and private repositories are now included when the token can see them.

## Tech stack

- Java 21
- Spring Boot 4.1.2
- Spring AI 2.0.0 (`spring-ai-starter-mcp-server`, STDIO, synchronous)
- JDK `java.net.http.HttpClient` for GitHub API calls
- Maven (wrapper included)

## Prerequisites

- JDK 21
- A GitHub **user** token (Personal Access Token) with read access to the repositories you want to query. `list_repositories` does not work with GitHub App or GitHub Actions tokens.

Recommended token: a **fine-grained** Personal Access Token, limited to the repositories the assistant needs, with these read-only repository permissions:

| Permission | Needed by |
|---|---|
| Metadata: read-only | All tools |
| Issues: read-only | `list_issues`, `get_issue` |

Every repository the token can read may be returned to the AI client, including private ones. A classic token needs the `repo` scope to see private repositories, which also grants write access, so it is not recommended. A classic token without `repo` makes `list_repositories` return public repositories only.

## Build

```bash
./mvnw clean package
```

On Windows use `mvnw.cmd`. The JAR is written to `target/github-mcp-server-0.0.1.jar`.

Stop the MCP server in your client first (in Claude Code, disable it in `/mcp`). On Windows, packaging fails while the JAR is running ("Unable to rename … .jar.original") and leaves a JAR in `target/` that cannot be run.

## Configuration

Settings live in `src/main/resources/application.yml`:

| Property | Default | Description | Checked at startup |
|---|---|---|---|
| `github.api.base-url` | `https://api.github.com` | GitHub REST API base URL | Required, must start with `https://` |
| `github.api.token` | `${GITHUB_TOKEN:}` | Token, read from the `GITHUB_TOKEN` environment variable | Required |
| `github.api.connect-timeout` | `10s` | HTTP connect timeout | Must be positive |
| `github.api.read-timeout` | `20s` | HTTP read timeout | Must be positive |
| `github.api.max-attempts` | `3` | Attempts for a request that fails temporarily (HTTP 502, 503, 504 or a connection failure). `1` turns retry off | 1 to 5 |
| `github.api.retry-backoff` | `500ms` | First wait before a retry; doubles each time, up to 4×, with random jitter | 0 to 5 seconds |

The server checks these settings when it starts and **refuses to start** if one is invalid. The reason appears on standard error and in the log, for example `Property: github.api.token, Reason: must be set (GITHUB_TOKEN)`. The token itself is never printed.

**Logs.** Standard output carries only MCP messages. Log lines go to standard error, which MCP clients show in their server logs, and to the file `~/.github-mcp-server/logs/github-mcp-server.log`. Set `GITHUB_MCP_LOG_DIR` to use another folder.

Never commit your token. Set it in the environment:

```bash
export GITHUB_TOKEN=<your-token>        # bash
```
```powershell
$env:GITHUB_TOKEN = "<your-token>"      # PowerShell
```

## Use with an MCP client

**Claude Code:** the repository's `.mcp.json` already registers the server. Build the JAR (`./mvnw package`), set `GITHUB_TOKEN`, and start Claude Code in the project folder. The JAR path in `.mcp.json` is relative, so it works on any machine, but only when Claude Code is started in the project folder.

**Other clients**, or Claude Code started elsewhere: register the server with an absolute path to the JAR:

```json
{
  "mcpServers": {
    "github-requirements": {
      "command": "java",
      "args": ["-jar", "/absolute/path/to/target/github-mcp-server-0.0.1.jar"],
      "env": {
        "GITHUB_TOKEN": "${GITHUB_TOKEN}"
      }
    }
  }
}
```

## Tests

```bash
./mvnw test
```

| Test class | What it covers |
|---|---|
| `GitHubMcpServerApplicationTests` | The Spring context starts and the MCP tools register |
| `ToolContractTest` | The tool names, parameter schemas, descriptions and annotations that MCP clients receive |
| `GitHubApiClientMockTest`, `GitHubApiClientResponseTest` | Status-code and rate-limit handling, response headers and request headers of `GitHubApiClient`, against a local JDK `HttpServer` stub |
| `GitHubApiClientIntegrationTest` | Real authentication against GitHub. Skipped when `GITHUB_TOKEN` is not set. |
| `RepositoryToolsTest` | `list_repositories`: endpoint, paging, validation, result format; also end to end against a stub server |
| `RepositoryDetailToolsTest`, `RepositoryDetailMapperTest` | `get_repository`: one request, compact result, unchanged validation; also end to end against a stub server |
| `RepositoryToolsBaselineTest`, `IssueToolsBaselineTest` | Endpoints and validation of `get_repository`, `list_issues` and `get_issue` |
| `IssueToolsTest`, `IssueMapperTest`, `IssueToolContractTest` | `list_issues` and `get_issue`: paging, pull-request removal, compact results, published contract |
| `PageRequestTest`, `LinkHeaderTest`, `RepositoryMapperTest`, `RepositoryVisibilityTest` | Paging rules, `Link` header parsing, JSON mapping, visibility parsing |
| `StdioProtocolChannelTest` | Starts the server as a separate process and checks that standard output carries only JSON-RPC, logs go to standard error, and the log file location |
| `GitHubPropertiesValidationTest` | Startup checks of `github.api.*`; the token never appears in a failure |
| `GitHubApiClientBaselineTest`, `GitHubApiClientRetryTest`, `GitHubApiClientRetryAfterTest`, `GitHubPropertiesRetrySettingsTest` | Which failures are retried and how often, wait limits, `Retry-After` messages, and the retry settings |
| `ToolSnapshotTest` | Everything MCP clients see in `tools/list` matches `src/test/resources/contract/tools-list.json` |
| `PackageDependencyTest` | Package rules (below) and no console output in production code |

The tests use Mockito, a local stub server and a local server process; only `GitHubApiClientIntegrationTest` calls GitHub. Tests do not need `GITHUB_TOKEN`: `src/test/resources/config/application.yml` provides a test token and keeps test logs in `target/test-logs/`. CI runs the suite on every pull request.

## Project structure

```
src/main/java/com/aditya/github/mcp/
├── GitHubMcpServerApplication.java   # Spring Boot entry point
├── github/                           # Shared: GitHub client, settings, response
│   ├── GitHubApiClient.java          # Authenticated GitHub REST client and error mapping
│   ├── GitHubProperties.java         # github.api.* configuration properties
│   └── GitHubResponse.java           # Status, body and response headers of a call
├── pagination/                       # Shared: page request, page info, Link header parsing
├── repository/                       # Feature: list_repositories, get_repository, DTOs, JSON mapping
└── issue/                            # Feature: list_issues, get_issue, DTOs, JSON mapping
specs/                                # SDD standard, system SDD, ADRs, diagrams, feature SDDs, review
.claude/                              # Claude Code agent and skills for this project
```

The code is packaged by feature. A feature package (`repository`, `issue`) holds its tools and DTOs and may use the shared packages `github` and `pagination`, but not another feature package. `PackageDependencyTest` checks this on every build; a new feature adds one package and one entry in that test.

## Known limitations

- `list_issues` removes pull requests after GitHub has paged the results, so a page can hold fewer than `perPage` issues, or none, while `hasNextPage` is still true.
- `list_repositories` lists only your own repositories (no organisations, no other users).
- Send tool calls one at a time: with several calls in flight, replies have been lost (ARCH-30 in `specs/reviews/architecture-review.md`).
- A missing token is caught at startup, but an invalid or expired one shows up only on the first call.

See [`specs/architecture/SDD.md`](specs/architecture/SDD.md) for the full design, [`specs/reviews/architecture-review.md`](specs/reviews/architecture-review.md) for the review findings and planned improvements, and [`specs/standards/SDD-DOCUMENTATION-STANDARD.md`](specs/standards/SDD-DOCUMENTATION-STANDARD.md) for how the design documents are written.
