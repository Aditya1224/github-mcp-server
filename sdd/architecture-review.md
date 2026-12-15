# Architecture Review: GitHub MCP Server

| Item | Value |
|---|---|
| Project | `github-mcp-server` 0.0.1 |
| Branch / state reviewed | Revision 3: `feature/task002-list-repositories` at `a359e6a` (TASK-002 committed as `9e1bc78`). Revisions 1–2: `feature/task001-project-setup` working tree. |
| Review revision | 3 |
| Review date | 2026-12-15 (revision 2: 2026-12-15; revision 1: 2026-12-13) |
| Companion document | [SDD.md](SDD.md) (version 1.3) |
| Reviewer role | `github-mcp-architect` agent |

---

## 0. Change log

| Revision | Date | Change |
|---|---|---|
| 1 | 2026-12-13 | First review. 20 findings (ARCH-01 to ARCH-20), runtime probe over STDIO. |
| 2 | 2026-12-15 | Re-verified all 20 findings against the current working tree. **No finding resolved**: all Java sources are unchanged since 2026-12-06 (`GitHubApiClient.java` last modified 2026-12-06 17:35, `RepositoryTools.java` 2026-12-06 14:46), and `git diff` shows the same uncommitted rate-limit change reviewed in revision 1. Line references re-checked. 4 findings **CHANGED** (ARCH-03, ARCH-07, ARCH-11, ARCH-19). 5 findings **NEW** (ARCH-21 to ARCH-25). Added a status column and a status marker on every finding. |
| 3 | 2026-12-15 | Re-checked against the TASK-002 commit (`9e1bc78`) by reading the source and running `./mvnw test` (234 tests, 0 failures). TASK-002 resolves six findings **for `list_repositories` only**: ARCH-02, ARCH-03, ARCH-04, ARCH-05 (partly), ARCH-07, ARCH-11 (partly). They stay open for `get_repository`, `list_issues` and `get_issue`. ARCH-19 partly resolved: the code is committed, `README.md` written and the `.gitignore` entries fixed (`5eb2716`); the absolute path in `.mcp.json` remains. ARCH-17 line reference updated. Q1 closed, Q5 obsolete. No new ARCH number claimed (sdd-workflow §6.5). No runtime probe in this revision; runtime evidence for TASK-002 is in the feature SDD §17.4. |

### Status markers

| Marker | Meaning |
|---|---|
| **NEW** | First reported in this revision |
| **CHANGED** | Still valid; evidence, severity or recommendation changed (the finding says what changed) |
| **UNCHANGED** | Re-verified against current code; still valid as written in revision 1 |
| **PARTLY RESOLVED** | Fixed for some tools or parts; the finding says which remain (rev. 3; ARCH-15 in TASK-005) |
| **RESOLVED** | No longer present (ARCH-19 in TASK-003; ARCH-01, -06, -23, -25 in TASK-004; ARCH-21, -24 in TASK-006; ARCH-03, -08, -17 in TASK-007; ARCH-02, -04, -05, -07 in TASK-008) |

### Evidence types

- **Source**: read in the current source, configuration or tests (re-checked in revision 2).
- **Runtime (rev. 1)**: observed in the revision 1 STDIO probe of `target/github-mcp-server-0.0.1.jar`. Not re-run in revision 2. Because no source file has changed since before that probe, the observations are taken to still apply; this is an inference, not a new runtime check.

---

## 1. Summary

The server is small, readable and correctly layered: tools → client → configuration. The token is kept out of code and logs, inputs are checked before any network call, and the error mapping, including primary and secondary rate limits, is tested at the HTTP level.

The serious problems are about **how the server behaves as an MCP server**, not about the Java design:

1. It **writes Spring Boot log lines to stdout**, the channel that carries the MCP protocol (runtime, rev. 1).
2. It **advertises every tool as destructive and not read-only**, although all four only read data (runtime, rev. 1).
3. Its list tools **silently stop at 100 items** and **return raw GitHub payloads**.

Since revision 1 nothing has been fixed. Revision 2 adds smaller observations on observability, log location, transient-failure handling, base-URL trust and the `Retry-After` format. None of the findings needs a redesign.

### 1.1 Findings by severity

| Severity | Count | IDs |
|---|---|---|
| Critical | 0 | — |
| High | 3 | ARCH-01, ARCH-03, ARCH-04 |
| Medium | 8 | ARCH-02, ARCH-05 to ARCH-11 |
| Low | 10 | ARCH-12 to ARCH-17, ARCH-21, ARCH-22, ARCH-23, ARCH-25 |
| Informational | 4 | ARCH-18, ARCH-19, ARCH-20, ARCH-24 |
| **Total** | **25** | |

### 1.2 Findings index

| ID | Title | Severity | Component | Priority | Status (rev. 2) | Status (rev. 3) |
|---|---|---|---|---|---|---|
| ARCH-01 | Log output is written to the STDIO protocol channel | High | `application.yml` / logging | P1 | UNCHANGED | RESOLVED (TASK-004) |
| ARCH-02 | Read-only tools advertised as destructive | Medium | `RepositoryTools` | P1 | UNCHANGED | RESOLVED (TASK-008) |
| ARCH-03 | List results silently cut off at 100 | High | `RepositoryTools` | P1 | CHANGED | RESOLVED (TASK-007) |
| ARCH-04 | Raw, unbounded GitHub payloads returned to the model | High | `RepositoryTools`, `GitHubApiClient` | P1 | UNCHANGED | RESOLVED (TASK-008) |
| ARCH-05 | Untrusted GitHub content passed to the model unchanged (prompt injection) | Medium | `RepositoryTools` | P2 | UNCHANGED | RESOLVED (TASK-008; residual risk L14) |
| ARCH-06 | Missing token not detected at startup | Medium | `GitHubProperties` | P1 | UNCHANGED | RESOLVED (TASK-004) |
| ARCH-07 | Tool descriptions say "public"; behaviour does not match decision AD-01 | Medium | `RepositoryTools` | P2 | CHANGED | RESOLVED (TASK-008) |
| ARCH-08 | `list_issues` returns pull requests as issues | Medium | `RepositoryTools.listIssues` | P2 | UNCHANGED | RESOLVED (TASK-007) |
| ARCH-09 | Error contract loses GitHub detail and exposes Java internals | Medium | `GitHubApiClient`, framework | P2 | UNCHANGED | UNCHANGED |
| ARCH-10 | Input validation duplicated, with different rules | Medium | `RepositoryTools` | P2 | UNCHANGED | UNCHANGED |
| ARCH-11 | No tests for the tool layer or the MCP contract; client branches untested | Medium | `src/test` | P1 | CHANGED | PARTLY RESOLVED (tool and contract tests added) |
| ARCH-12 | Integration test tied to one GitHub account | Low | `GitHubApiClientIntegrationTest` | P3 | UNCHANGED | UNCHANGED |
| ARCH-13 | Every build waits 30 s for the test JVM to exit | Low | `GitHubMcpServerApplicationTests` (named `GithubMcpServerApplicationTests` before TASK-005) | P3 | UNCHANGED | UNCHANGED |
| ARCH-14 | Only HTTP 200 counts as success; redirects not followed | Low | `GitHubApiClient` | P3 | UNCHANGED | UNCHANGED |
| ARCH-15 | Client class in `config` package, with no abstraction | Low | `config` package | P3 | UNCHANGED | PARTLY RESOLVED (TASK-005) |
| ARCH-16 | Declared but unused dependencies | Low | `pom.xml` | P3 | UNCHANGED | UNCHANGED |
| ARCH-17 | Locale-sensitive `toLowerCase()` | Low | `RepositoryTools.listIssues` | P3 | UNCHANGED | RESOLVED (TASK-007) |
| ARCH-18 | Server advertises capabilities it does not provide | Informational | MCP auto-configuration | P3 | UNCHANGED | UNCHANGED |
| ARCH-19 | Key code uncommitted; client registration not portable; local settings not ignored | Informational | Repository / `.mcp.json` / `.gitignore` | P2 | CHANGED | RESOLVED (TASK-003) |
| ARCH-20 | Synchronous, single-client design | Informational | Architecture | — | UNCHANGED | UNCHANGED |
| ARCH-21 | No retry or backoff for transient failures | Low | `GitHubApiClient` | P3 | NEW | RESOLVED (TASK-006) |
| ARCH-22 | No application-level logging or diagnostics | Low | All `src/main` classes | P2 | NEW | UNCHANGED |
| ARCH-23 | Log file path depends on the launching process's working directory | Low | `application.yml`, `.mcp.json` | P3 | NEW | RESOLVED (TASK-004) |
| ARCH-24 | `Retry-After` assumed to be in seconds | Informational | `GitHubApiClient.createRateLimitException` | P3 | NEW | RESOLVED (TASK-006) |
| ARCH-25 | Token sent to any configured base URL, including plain HTTP | Low | `GitHubApiClient`, `GitHubProperties` | P3 | NEW | RESOLVED (TASK-004) |

**Priority key.** P1: fix in the next iteration. P2: plan soon. P3: backlog.

---

## 2. Review method and evidence

### Revision 2 (2026-12-15)
1. Read every file under `src/main/java`, `src/test/java`, `pom.xml`, `application.yml`, `.mcp.json`, `.gitignore`, `README.md`, and `sdd/` (SDD.md v1.1 and this report).
2. Ran `git status` and `git diff`: the only modified tracked file is `GitHubApiClient.java`; the diff is the rate-limit change already reviewed in revision 1.
3. Checked file modification times: no Java source changed after 2026-12-06, so revision 1 runtime evidence was not re-collected.
4. Re-checked every line reference in this report against the current files.
5. Searched `src/main/java` for loggers (`Logger`, `Slf4j`, `log.`): none found.
6. Searched the workspace (excluding `target` and `.git`) for GitHub token patterns: none found. No secret appears in this report.
7. Did not build, run tests or run the server in this revision.

### Revision 1 (2026-12-13), carried forward
1. Ran `./mvnw test`: 11 tests, 0 failures. Surefire waited 30 s for the forked JVM to exit.
2. **Runtime probe over STDIO**: ran `target/github-mcp-server-0.0.1.jar`, sent `initialize`, `tools/list` and three invalid `tools/call` requests; stdout and stderr captured separately. No request reached GitHub.
3. **Startup without a token**: same JAR with `GITHUB_TOKEN` removed.
4. Confirmed the built JAR contained the uncommitted rate-limit code.
5. Measured `list_repositories` sizes: `spring-projects` 75 repositories in about 450 KB; `Aditya1224` 11 repositories in about 59 KB.

---

## 3. Strengths (keep these)

| Area | Evidence |
|---|---|
| Clean layering, one-way dependencies | `tools` → `config` only (`RepositoryTools.java` line 8 is the only cross-package import). No cycles. |
| Constructor injection, immutable fields | `RepositoryTools.java` lines 13–17; `GitHubApiClient.java` lines 17–27 |
| One reused `HttpClient` with timeouts | `GitHubApiClient.java` lines 24–26 (connect timeout), line 34 (per-request read timeout) |
| Token kept out of code and logs | `application.yml` line 23 `token: ${GITHUB_TOKEN}`; `.mcp.json` passes `${GITHUB_TOKEN}` through; no exception message includes the token |
| Inputs checked before any I/O | Regex and allow-list checks in every tool (`RepositoryTools.java` lines 40, 78–79, 122–123, 134–136, 180–181, 186). They also block path and query injection into the URL. |
| Careful rate-limit handling | `GitHubApiClient.java` lines 59–68 and 96–154: primary limit, secondary limit, 429, each with a retry hint |
| Correct interrupt handling | `GitHubApiClient.java` lines 80–86 |
| Realistic HTTP tests without a mocking library | `GitHubApiClientMockTest` uses JDK `HttpServer` on a random port (lines 26–27) |
| STDIO-aware basics | `application.yml` `web-application-type: none`, `banner-mode: off` |
| Framework schema validation works | Runtime (rev. 1): a wrong `issueNumber` type or a missing required argument is rejected before the method runs |

---

## 4. Findings

### ARCH-01: Log output is written to the STDIO protocol channel

**Status: UNCHANGED** (re-verified: `application.yml` lines 27–29 unchanged; no `logback-spring.xml` in `src/main/resources`)

**Status (TASK-004): RESOLVED.** `logback-spring.xml` sends console logging to stderr; the file log is kept. Built JAR: stdout 3 lines, all JSON-RPC; the 14 log lines on stderr and in the log file. `StdioProtocolChannelTest` checks stdout purity on every build by running the server as a process.

| Field | Detail |
|---|---|
| Severity | **High** |
| Affected component | Logging configuration (`src/main/resources/application.yml`) |
| Priority | P1 |

**Evidence**
- Source: `application.yml` lines 27–29 add `logging.file.name: logs/github-mcp-server.log` but do not turn off or redirect console logging. Spring Boot's console appender writes to **stdout**. `src/main/resources` contains only `application.yml`, `static`, `templates`.
- Runtime (rev. 1): stdout contained 20 lines; 14 were plain-text log lines, 6 were JSON-RPC. WARN lines appeared **between** protocol responses:
  ```text
  {"jsonrpc":"2.0","id":2,"result":{"tools":[...]}}
  2026-12-13T19:57:21.959+05:30  WARN ... i.m.util.ToolInputValidator : Tool (get_issue) input validation failed: ...
  {"jsonrpc":"2.0","id":3,"result":{...,"isError":true}}
  ```
  Stderr was empty.

**Technical impact**
The MCP STDIO transport requires stdout to carry only MCP messages. It works with Claude Code today only because that client skips unparseable lines. A stricter client, or a log line that looks like JSON, will break the session.

**Recommended solution** *(configuration change: needs approval)*
Send console logging to stderr, or turn it off and keep the file appender: for example an empty `logging.pattern.console`, or a `logback-spring.xml` whose console appender uses `<target>System.err</target>`. Add a test that every stdout line after `initialize` parses as JSON-RPC.

---

### ARCH-02: Read-only tools advertised as destructive

**Status: UNCHANGED** (re-verified: `@McpTool` declarations unchanged)

**Status (rev. 3): PARTLY RESOLVED.** `list_repositories` declares `readOnlyHint = true`, `destructiveHint = false`, `idempotentHint = true`, `openWorldHint = true` and a title (TASK-002, pinned by `ToolContractTest`). `get_repository`, `list_issues` and `get_issue` still declare no annotations.

**Status (TASK-007): PARTLY RESOLVED.** `list_issues` and `get_issue` declare the same four hints and the titles "List issues" and "Get issue" (T-CON-02b, snapshot). Only `get_repository` remains (TASK-008).

**Status (TASK-008): RESOLVED.** `get_repository` declares the four hints and the title "Get repository" (T-CON-03, snapshot, JAR probe). All four tools now publish `readOnlyHint: true`, `destructiveHint: false`.

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `RepositoryTools`: all four `@McpTool` declarations |
| Priority | P1 |

**Evidence**
- Source: `@McpTool(name = ..., description = ...)` with no annotations attribute (`RepositoryTools.java` lines 23–26, 54–57, 93–96, 151–154).
- Runtime (rev. 1): `tools/list` returned, for every tool:
  ```json
  "annotations":{"title":"","readOnlyHint":false,"destructiveHint":true,"idempotentHint":false,"openWorldHint":true}
  ```
- Source: all tools call only `GitHubApiClient.get`, which builds a `GET` request (`GitHubApiClient.java` line 39).

**Technical impact**
MCP clients use these hints to decide on confirmation prompts, retries and parallel calls. "Destructive, not idempotent" misreports the server's safety profile. The empty `title` gives clients no display name.

**Recommended solution** *(source change: needs approval)*
Set `readOnlyHint = true`, `destructiveHint = false`, `idempotentHint = true`, `openWorldHint = true` and a readable `title` on each tool. Confirm the exact attribute names on Spring AI 2.0.0 `@McpTool` (Q1). Add a `tools/list` contract test (ARCH-11).

---

### ARCH-03: List results silently cut off at 100

**Status: CHANGED**. Code and severity unchanged. The recommendation now follows decision **AD-02** (client-controlled pagination with a server-enforced maximum page size, SDD §2.3) instead of offering two options.

**Status (rev. 3): PARTLY RESOLVED.** `list_repositories` implements AD-02: optional `page` and `perPage` (default 30, maximum 35, larger values rejected) and `hasNextPage` from `Link: rel="next"` (TASK-002). `list_issues` still sends `per_page=100` and returns the first page only.

**Status (TASK-007): RESOLVED.** `list_issues` takes the same `page` and `perPage` through `PageRequest` and reports `hasNextPage` from the `Link` header. Live: a page of 5 that held only pull requests returned `items: []` with `hasNextPage: true` (TASK-007 feature SDD §17.3).

| Field | Detail |
|---|---|
| Severity | **High** |
| Affected component | `RepositoryTools.listRepositories`, `RepositoryTools.listIssues`, `GitHubApiClient.get` |
| Priority | P1 |

**Evidence**
- `RepositoryTools.java` line 46: `"/users/" + owner + "/repos?type=public&per_page=100"`
- `RepositoryTools.java` lines 142–143: `"/issues?state=" + state + "&per_page=100"`
- No `page` parameter in either tool. `GitHubApiClient.get` returns `response.body()` only (line 50), so the `Link` header is not available to callers.

**Technical impact**
For a requirements-engineering tool an incomplete issue list is a **correctness** problem. Repositories with more than 100 issues in the selected state are analysed on partial data, and neither the model nor the user is told.

**Recommended solution** *(source change: needs approval)*
Per AD-02: add optional `page` and `perPage` parameters to `list_repositories` and `list_issues`, clamp `perPage` to a server maximum (for example 100, ideally configurable), and return pagination state (`page`, `perPage`, `hasNextPage`) derived from the `Link: rel="next"` header. This requires `GitHubApiClient` to expose headers, for example via a `GitHubResponse(int status, String body, HttpHeaders headers)` record. Implement after ARCH-04 so pages are trimmed first.

---

### ARCH-04: Raw, unbounded GitHub payloads returned to the model

**Status: UNCHANGED**

**Status (rev. 3): PARTLY RESOLVED.** `list_repositories` returns a compact `RepositorySummary` page (8 fields per item; live 59.2 KB → 2.9 KB for 11 repositories, feature SDD §17.4). `get_repository`, `list_issues` and `get_issue` still return raw GitHub JSON.

**Status (TASK-007): PARTLY RESOLVED.** `list_issues` returns 9 fields per issue and `get_issue` 14 (`IssueMapper`); live, 9 issues gave 3,044 bytes, while one raw issue is 3–12 KB. Only `get_repository` remains (TASK-008).

**Status (TASK-008): RESOLVED.** `get_repository` returns a 19-field `RepositoryDetail`; live, 465 bytes instead of 6,026, without `permissions`, `parent`, `source` or `*_url` fields (TASK-008 feature SDD §17.3). No tool returns raw GitHub JSON.

| Field | Detail |
|---|---|
| Severity | **High** |
| Affected component | `RepositoryTools` (all tools), `GitHubApiClient.get` |
| Priority | P1 |

**Evidence**
- Source: every tool returns `gitHubApiClient.get(...)` directly with return type `String` (`RepositoryTools.java` lines 45–47, 84–86, 141–144, 191–194). JSON is never parsed.
- Measured (rev. 1): `list_repositories("spring-projects")` about 450 KB for 75 repositories; `list_repositories("Aditya1224")` about 59 KB for 11 repositories. Both exceeded what the client could display.

**Technical impact**
Consumes model context and client output limits; cost and latency grow with payload size. Pagination (ARCH-03) would multiply the problem unless responses are trimmed first.

**Recommended solution** *(source change: needs approval; Jackson is already on the classpath through Spring Boot)*
Map responses to compact records, for example `RepositorySummary(name, fullName, description, visibility, htmlUrl, defaultBranch, openIssuesCount, updatedAt)` and `IssueSummary(number, title, state, labels, author, createdAt, htmlUrl, isPullRequest)`. Keep `get_repository` and `get_issue` fuller but drop the `*_url` templates.

---

### ARCH-05: Untrusted GitHub content passed to the model unchanged (prompt injection)

**Status: UNCHANGED**

**Status (rev. 3): PARTLY RESOLVED.** `list_repositories` returns one free-text field (`description`), and its tool description says that descriptions are untrusted. The other three tools still pass issue bodies and descriptions through without a warning.

**Status (TASK-007): PARTLY RESOLVED.** `list_issues` names titles, labels and author names as untrusted; `get_issue` also the body and user names. List results carry no `body`. `get_repository` remains.

**Status (TASK-008): RESOLVED.** `get_repository` names its description, topics and homepage as untrusted. Every tool now returns structured, allow-listed records, names its untrusted fields in its description, and `body` is returned only by `get_issue`; `README.md` documents the risk. The text itself still reaches the model unchanged by design; that residual risk stays recorded as SDD limitation L14.

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `RepositoryTools` (all tools) |
| Priority | P2 |

**Evidence**
Issue titles and bodies, repository descriptions and similar third-party fields are returned verbatim as tool output (see ARCH-04 evidence), with no marking or separation. Tool descriptions (`RepositoryTools.java` lines 25, 56, 95, 153) say nothing about untrusted content.

**Technical impact**
Anyone who can open an issue on a target repository can embed instructions the AI client may follow. The server itself has no write tools, but the client may have other tools that write.

**Recommended solution**
Return structured records (ARCH-04); mark free-text fields as untrusted in tool descriptions; document the risk in `README.md` (which currently contains only a title); return `body` only from `get_issue`, not from list results.

---

### ARCH-06: Missing token not detected at startup

**Status: UNCHANGED**

**Status (TASK-004): RESOLVED.** `GitHubProperties` is `@Validated`: blank or missing token stops startup (`token: ${GITHUB_TOKEN:}` makes an undefined variable blank). Built JAR without `GITHUB_TOKEN`: exit 1, stderr `Property: github.api.token, Reason: must be set (GITHUB_TOKEN)`.

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `GitHubProperties`, `GitHubApiClient` |
| Priority | P1 |

**Evidence**
- Source: `GitHubProperties.java` lines 8–12: `@ConfigurationProperties(prefix = "github.api")` with no `@Validated` and no constraints on `token` or `baseUrl`.
- Source: `GitHubApiClient.java` line 36 sends `"Bearer " + properties.getToken()` without checking it.
- Runtime (rev. 1): with `GITHUB_TOKEN` removed, the server started normally and completed `initialize`.

**Technical impact**
A misconfigured registration looks healthy; the failure only appears on the first tool call as "GitHub authentication failed", which is harder to diagnose inside an AI client.

**Recommended solution** *(source change: needs approval)*
Add `@Validated` to `GitHubProperties` with `@NotBlank` on `token` and `baseUrl` (uses the already declared `spring-boot-starter-validation`, see ARCH-16). Reject an unresolved `${...}` placeholder explicitly.

---

### ARCH-07: Tool descriptions say "public"; behaviour does not match decision AD-01

**Status: CHANGED**. Revision 1 asked for a scope decision. That decision is now recorded as **AD-01** (public and private repositories the token can see, with accurate descriptions; SDD §2.3). The recommendation is narrowed accordingly and the title updated. Code and severity unchanged.

**Status (rev. 3): PARTLY RESOLVED.** The `list_repositories` description states its real scope (the token owner's own public and private repositories). `get_repository` still says "public" (`RepositoryTools.java` line 101); `list_issues` and `get_issue` do not state their scope.

**Status (TASK-007): PARTLY RESOLVED.** `list_issues` and `get_issue` say "that the configured token can read, public or private". Only `get_repository` remains (TASK-008).

**Status (TASK-008): RESOLVED.** `get_repository` says "that the configured token can read, public or private". All four descriptions now match AD-01.

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `RepositoryTools.listRepositories`, `getRepository`, `listIssues`, `getIssue` |
| Priority | P2 |

**Evidence**
- `RepositoryTools.java` line 25: `"List public GitHub repositories for a GitHub owner"`; line 46 calls `/users/{owner}/repos?type=public`.
- `RepositoryTools.java` line 56: `"Get details of a specific public GitHub repository"`; line 85 calls the authenticated `/repos/{owner}/{repo}` and never checks `private` or `visibility`.
- `list_issues` and `get_issue` use the same authenticated `/repos/...` paths (lines 141–143, 191–193).

**Technical impact**
- `get_repository`, `list_issues` and `get_issue` already return private data the token can see, while `get_repository` claims to be public-only. Users and the model are misinformed about data exposure.
- `list_repositories` cannot list private repositories, so it does not meet AD-01 (SDD §2.3 gap table).

**Recommended solution** *(source change: needs approval)*
1. Correct all descriptions to "repositories the configured token can access, public or private".
2. Include `visibility` in every result (ARCH-04 records).
3. Redesign `list_repositories` per SDD §16: for example `GET /user/repos` for the token owner and `GET /orgs/{org}/repos` for organisations. Whether `type=public` is a supported value for `/users/{owner}/repos` is still unverified (Q5).

---

### ARCH-08: `list_issues` returns pull requests as issues

**Status: UNCHANGED**

**Status (TASK-007): RESOLVED.** `list_issues` removes items with a `pull_request` object and reports their number in `excludedPullRequests`; `get_issue` rejects a pull request number with "Issue number refers to a pull request." Live: 14 pull requests removed, 9 issues returned; `get_issue` on pull request #3 rejected (TASK-007 feature SDD §17.3).

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `RepositoryTools.listIssues` |
| Priority | P2 |

**Evidence**
`RepositoryTools.java` lines 141–143 call `/repos/{owner}/{repo}/issues`, GitHub's issues API, which also returns pull requests (marked by a `pull_request` field). The raw body is returned without filtering or labelling.

**Technical impact**
Requirements analysis counts pull requests as requirements or defects; counts and summaries are inflated.

**Recommended solution** *(source change: needs approval)*
Filter out entries with `pull_request`, or add `includePullRequests` (default `false`) and expose `isPullRequest` in `IssueSummary`.

---

### ARCH-09: Error contract loses GitHub detail and exposes Java internals

**Status: UNCHANGED**

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `GitHubApiClient.get`; Spring AI error mapping |
| Priority | P2 |

**Evidence**
- Source: fixed messages; GitHub's `message` and `documentation_url` are discarded (`GitHubApiClient.java` lines 53–78).
- Source: 404 is `IllegalArgumentException` (line 71), the same type as local validation failures in `RepositoryTools`; all other failures, including rate limits, are `IllegalStateException`, so callers cannot distinguish them by type.
- Source: `IOException` (which includes `HttpTimeoutException`) becomes "Unable to communicate with GitHub API." (lines 88–92).
- Runtime (rev. 1), invalid owner:
  ```json
  {"content":[{"type":"text","text":"Error invoking method: listRepositories\r\nInvalid GitHub owner name"}],"isError":true}
  ```

**Technical impact**
Less information for the model to recover with (for example, which fine-grained permission is missing); timeouts are indistinguishable from DNS failures; Java method names leak into the conversation.

**Recommended solution** *(source change: needs approval)*
Introduce `GitHubApiException(status, githubMessage, documentationUrl, retryAfter)`, keep GitHub's `message`, handle `HttpTimeoutException` separately, and if the framework prefix is unwanted, return a clean error result from the tool (check Spring AI 2.0.0 support).

---

### ARCH-10: Input validation duplicated, with different rules

**Status: UNCHANGED**

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `RepositoryTools` |
| Priority | P2 |

**Evidence**
- The null/blank/trim/regex block appears four times (`RepositoryTools.java` lines 33–43, 69–82, 113–126, 171–184).
- Owner regex differs: `list_repositories` uses `[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?` (line 40); the other three use `[A-Za-z0-9-]{1,39}` (lines 78, 122, 180), which accepts `-bad-`.
- Messages differ: "GitHub owner is required" (line 35) versus "Owner and repository name are required" (lines 72, 116, 174).
- `String.matches` recompiles the pattern on every call.

**Technical impact**
The same owner is valid for one tool and invalid for another; each new tool copies the block and the rules drift further.

**Recommended solution** *(source change: needs approval)*
Extract one `GitHubInputValidator` (or value types `OwnerName`, `RepoName`) with precompiled `Pattern` constants and one owner rule; unit-test it.

---

### ARCH-11: No tests for the tool layer or the MCP contract; client branches untested

**Status: CHANGED**. Code unchanged. Evidence extended in revision 2 with the specific untested branches of `GitHubApiClient` and a duplicated test.

**Status (rev. 3): PARTLY RESOLVED.** TASK-002 added tool-layer tests (`RepositoryToolsTest`, `RepositoryToolsBaselineTest`), a contract test reading `McpSyncServer.listTools()` (`ToolContractTest`) and client tests for `getResponse` and the request headers (`GitHubApiClientResponseTest`). The other three tools' default annotations are not pinned by an assertion, and two contract tests have no test ID.

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `src/test` |
| Priority | P1 |

**Evidence**
- Tests exist only for `GitHubApiClient` (`GitHubApiClientMockTest`, 9 tests; `GitHubApiClientIntegrationTest`, 1 live test) and context loading (`GithubMcpServerApplicationTests`).
- **Nothing** tests `RepositoryTools`: validation, endpoint paths, state defaulting (lines 128–130), issue-number check (line 186).
- Nothing checks `tools/list` (names, schemas, annotations) or "stdout carries only protocol messages".
- The stub server never inspects request headers (`GitHubApiClientMockTest.java` lines 29–101), so the `Authorization`, `Accept` and `X-GitHub-Api-Version` headers (`GitHubApiClient.java` lines 35–38) are unverified.
- *(new in rev. 2)* Untested `GitHubApiClient` branches:
  - `IOException` / timeout path (lines 88–92) and `InterruptedException` path (lines 80–86);
  - 429 **without** `Retry-After` and the "Wait at least 60 seconds" fallback (line 150);
  - invalid `X-RateLimit-Reset` (lines 144–146);
  - body-only detection of `"abuse detection"` (line 114).
  The `/test/primary-limit` test (lines 189–198) asserts only the prefix, not the reset-time message.
- *(new in rev. 2)* `shouldThrowExceptionForHttp403` (lines 150–159) and `shouldDistinguishPermissionErrorFromRateLimit` (lines 228–237) call the same `/test/forbidden` endpoint and check overlapping text of the same message; the second adds no coverage.
- No coverage tool is configured in `pom.xml`.

**Technical impact**
ARCH-01, ARCH-02 and ARCH-10 went unnoticed because MCP-facing behaviour is untested. Refactoring tools or the error contract (ARCH-09) has no safety net.

**Recommended solution** *(test-only changes, except item 5)*
1. `RepositoryToolsTest` with a stubbed `GitHubApiClient` (Mockito ships with `spring-boot-starter-test`) asserting endpoint strings and validation errors.
2. STDIO contract test: `initialize` + `tools/list`; assert names, required parameters, `readOnlyHint == true`, and that every stdout line is JSON.
3. Header assertions in the stub server.
4. Tests for the untested branches above; replace the duplicate 403 test with one of them.
5. *(build change: needs approval)* JaCoCo.

---

### ARCH-12: Integration test tied to one GitHub account

**Status: UNCHANGED**

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `GitHubApiClientIntegrationTest` |
| Priority | P3 |

**Evidence**
`GitHubApiClientIntegrationTest.java` line 34: `response.contains("Aditya1224")`. The test runs whenever `GITHUB_TOKEN` is set (lines 15–20).

**Technical impact**
Fails for any other developer with a token set.

**Recommended solution**
Assert a non-blank `"login"`, or read the expected login from an optional environment variable; tag the test (`@Tag("live")`) so CI can exclude it.

---

### ARCH-13: Every build waits 30 s for the test JVM to exit

**Status: UNCHANGED** (test class unchanged; build not re-run in rev. 2)

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `GitHubMcpServerApplicationTests` |
| Priority | P3 |

**Evidence**
- Source: `GitHubMcpServerApplicationTests.java` line 6 (renamed in TASK-005), plain `@SpringBootTest`, so the real STDIO transport starts (`application.yml` line 16 `stdio: true`).
- Build output (rev. 1): *"Surefire is going to kill self fork JVM. The exit has elapsed 30 seconds after System.exit(0)."*

**Technical impact**
About 30 s added to every build; the test reads the build's own stdin.

**Recommended solution**
Disable STDIO in the test, for example `@SpringBootTest(properties = "spring.ai.mcp.server.stdio=false")` or a test profile; verify the property's effect in Spring AI 2.0.0 (Q1).

---

### ARCH-14: Only HTTP 200 counts as success; redirects not followed

**Status: UNCHANGED**

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `GitHubApiClient` |
| Priority | P3 |

**Evidence**
- `GitHubApiClient.java` line 49: `if (statusCode == 200)` is the only success branch.
- Lines 24–26: `HttpClient.newBuilder()` without `followRedirects`, so the JDK default `NEVER` applies.

**Technical impact**
A renamed or transferred repository (GitHub answers 301) fails with "HTTP status: 301". Future 201/202/204 endpoints would be reported as failures.

**Recommended solution** *(source change: needs approval)*
`.followRedirects(HttpClient.Redirect.NORMAL)` and treat 2xx as success. Before enabling redirects, confirm how the JDK `HttpClient` in use treats the `Authorization` header on cross-host redirects (not verified in this review).

---

### ARCH-15: Client class in `config` package, with no abstraction

**Status: UNCHANGED**

**Status (TASK-005): PARTLY RESOLVED.** The client, properties and response moved to package `github`; the code is now packaged by feature (`repository`, `issue`), and `PackageDependencyTest` checks the package rules on every build. The interface part stays open (SDD L7): no second implementation or decorator is needed yet, as this finding recommends.

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `com.aditya.github.mcp.config` |
| Priority | P3 |

**Evidence**
`GitHubApiClient` (an HTTP integration class) sits in package `config` next to `GitHubProperties`. `RepositoryTools.java` line 8 imports the concrete class; the project has no interfaces.

**Technical impact**
Misleading package name; swapping transport (for example to Spring `RestClient`) or adding a caching decorator means changing the tools. Minor dependency-inversion issue, acceptable at this size.

**Recommended solution** *(source change: needs approval)*
Move the client to a `client` (or `github`) package. Introduce a `GitHubClient` interface only when a second implementation or decorator is actually needed.

---

### ARCH-16: Declared but unused dependencies

**Status: UNCHANGED**

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `pom.xml` |
| Priority | P3 |

**Evidence**
`spring-boot-starter-validation` (`pom.xml` line 52) and `lombok` (lines 57–58) are declared. No `jakarta.validation` or Lombok annotations appear in `src`; `GitHubProperties` has hand-written getters and setters (lines 16–46).

**Technical impact**
Larger artefact, extra annotation processing, unclear intended validation approach.

**Recommended solution**
Use validation as in ARCH-06 and ARCH-10. Either use Lombok or remove it *(pom change: needs approval)*; Java records cover most needs.

---

### ARCH-17: Locale-sensitive `toLowerCase()`

**Status: UNCHANGED**

**Status (rev. 3): CHANGED.** Still valid; the line moved to `RepositoryTools.java` line 177. It is the only case conversion in `src/main` without `Locale.ROOT`.

**Status (TASK-007): RESOLVED.** `IssueTools` uses `toLowerCase(Locale.ROOT)`; B-LI-04 and T-ISS-09 run under `tr-TR`. The allowed values contain no `i`, so the old code never produced a wrong value for them.

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `RepositoryTools.listIssues` |
| Priority | P3 |

**Evidence**
`RepositoryTools.java` line 132 (rev. 3: line 177): `state = state.trim().toLowerCase();`. By contrast `GitHubApiClient.java` line 108 uses `toLowerCase(Locale.ROOT)`.

**Technical impact**
Under a Turkish default locale, `"OPEN".toLowerCase()` is not `"open"`, so valid input is rejected.

**Recommended solution**
Use `toLowerCase(Locale.ROOT)`.

---

### ARCH-18: Server advertises capabilities it does not provide

**Status: UNCHANGED** (configuration unchanged; runtime evidence from rev. 1)

| Field | Detail |
|---|---|
| Severity | **Informational** |
| Affected component | Spring AI MCP auto-configuration (`application.yml` lines 10–18) |
| Priority | P3 |

**Evidence**
Runtime (rev. 1): `initialize` advertised `completions`, `logging`, `prompts` and `resources`; startup log showed "Enable resources capabilities", "Enable prompts capabilities" and so on. Source: the project defines no resources, prompts or completions; `application.yml` does not disable them.

**Technical impact**
Clients may list or poll empty features. Harmless but noisy.

**Recommended solution**
Disable unused capabilities through Spring AI server properties *(configuration change: needs approval)*, or deliberately add prompts or resources later.

---

### ARCH-19: Key code uncommitted; client registration not portable; local settings not ignored

**Status: CHANGED**. Still valid. Evidence extended in revision 2: `.gitignore` does not exclude `.claude/settings.local.json`; `README.md` still contains only a title.

**Status (rev. 3): PARTLY RESOLVED.**
- *Resolved:* the rate-limit code and its test are committed (TASK-001), TASK-002 is committed as `9e1bc78`, and `README.md` documents build and registration.
- *Resolved (`5eb2716`):* `.gitignore` now ignores `.claude/settings.local.json`, and the entry ` .vscode/` lost its leading space so it matches. `.vscode/launch.json` and `.vscode/settings.json` were already tracked and stay tracked; the rule only stops new files there from being added.
- *Resolved (TASK-003):* `.mcp.json` uses the relative path `target/github-mcp-server-0.0.1.jar`; `HELP.md` removed; `.vscode/` untracked.

**Status (TASK-003): RESOLVED.**

| Field | Detail |
|---|---|
| Severity | **Informational** |
| Affected component | Repository hygiene, `.mcp.json`, `.gitignore` |
| Priority | P2 |

**Evidence**
- `git status` (rev. 2): `M src/main/java/com/aditya/github/mcp/config/GitHubApiClient.java`; untracked `.claude/`, `.mcp.json`, `.vscode/`, `HELP.md`, `sdd/`, `GitHubApiClientMockTest.java`. The rate-limit behaviour and its tests exist only in the working tree.
- `.mcp.json` uses an absolute Windows path to the JAR (`E:\\aditya\\...\\target\\github-mcp-server-0.0.1.jar`).
- *(new)* `.gitignore` ignores `.env`, `*.pem`, `*.key`, `logs/` and `target/`, but has no entry for `.claude/settings.local.json`, which is a per-user file. A broad `git add .claude/` would commit it. (No token was found in the workspace in rev. 2.)
- *(new)* `README.md` consists of the single line `# github-requirements-mcp-server`.

**Technical impact**
Tested behaviour cannot be reproduced from a clean checkout; others cannot use the registration as-is; local settings may be committed by accident.

**Recommended solution**
Commit the rate-limit change with its test; document build and registration steps in `README.md`; use a placeholder or relative path in a shared `.mcp.json`; add `.claude/settings.local.json` to `.gitignore`.

---

### ARCH-20: Synchronous, single-client design

**Status: UNCHANGED**

| Field | Detail |
|---|---|
| Severity | **Informational** |
| Affected component | Overall architecture |
| Priority | — (no action now) |

**Evidence**
`application.yml` lines 15–16 (`type: SYNC`, `stdio: true`); blocking `httpClient.send` (`GitHubApiClient.java` lines 42–45); one process per client and one token per process.

**Technical impact**
None for local single-developer use; does not support a shared multi-user service.

**Recommended solution**
Keep as is. Revisit only if remote use becomes a requirement (Streamable HTTP transport, per-user auth, ETag caching).

---

### ARCH-21: No retry or backoff for transient failures

**Status: NEW**

**Status (TASK-006): RESOLVED.** `GitHubApiClient.getResponse` retries HTTP 502, 503, 504, refused connections and connect timeouts up to `github.api.max-attempts` (default 3, 1–5), with jittered exponential backoff from `github.api.retry-backoff` (default 500 ms, capped at 4×; at most 1.5 s extra with the defaults). 401, 403, 404, 429, rate limits, 500 and read timeouts are not retried, as recommended. When attempts run out the message is unchanged. No new dependency. Retries are not logged (ARCH-22). ETag caching was not added.

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `GitHubApiClient.get` |
| Priority | P3 |

**Evidence**
`GitHubApiClient.java` lines 42–45 send each request exactly once. Any 5xx (lines 76–78), `IOException` or timeout (lines 88–92) is immediately converted into an exception. There is no retry loop, no backoff, and no conditional request (`If-None-Match`/ETag) anywhere in `src/main/java`.

**Technical impact**
A single transient GitHub 502/503 or network blip fails the tool call. The AI client may retry on its own, but since ARCH-02 marks tools as non-idempotent, a well-behaved client may not. All requests count fully against the rate limit.

**Recommended solution** *(source change: needs approval)*
For idempotent `GET`s only: at most 1–2 retries on 502/503/504 and connect failures, with jittered backoff and a total time budget below the read timeout. Never retry 401/403/404 or rate limits automatically. Fix ARCH-02 first so clients can safely retry too. Keep it simple; no new dependency is needed.

---

### ARCH-22: No application-level logging or diagnostics

**Status: NEW**

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | All classes under `src/main/java` |
| Priority | P2 (after ARCH-01) |

**Evidence**
A search of `src/main/java` for `Logger`, `Slf4j` and `log.` finds nothing. `GitHubApiClient.get` (lines 47–93) turns every failure into an exception without recording the HTTP status, the endpoint, `X-RateLimit-Remaining`, or the `X-GitHub-Request-Id` header. The only log output comes from Spring Boot and Spring AI.

**Technical impact**
When a user reports a failed tool call, there is no record of what GitHub returned. Rate-limit consumption is invisible until it runs out. Operational problems can only be diagnosed by reproducing them.

**Recommended solution** *(source change: needs approval)*
After ARCH-01 has moved console output off stdout, add SLF4J logging in `GitHubApiClient`: DEBUG for each request (method, path, status, duration, `X-RateLimit-Remaining`), WARN for non-2xx with `X-GitHub-Request-Id`. **Never log the token, the `Authorization` header, or response bodies.** Doing this before ARCH-01 would add more lines to the protocol channel.

---

### ARCH-23: Log file path depends on the launching process's working directory

**Status: NEW**

**Status (TASK-004): RESOLVED.** `logging.file.name` is `${GITHUB_MCP_LOG_DIR:${user.home}/.github-mcp-server/logs}/github-mcp-server.log`, independent of the working directory (T-LOG-01).

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `application.yml` lines 27–29, `.mcp.json` |
| Priority | P3 |

**Evidence**
- `application.yml` line 29: `name: logs/github-mcp-server.log`, a relative path.
- `.mcp.json` starts the server with `java -jar <absolute path>` and sets no working directory, so the path resolves against whatever directory the MCP client starts the process in.
- A `logs/github-mcp-server.log` exists in the project root, which matches runs started from that directory.

**Technical impact**
When the client is started from another project, the server creates a `logs/` folder in that project, or fails to write the file if the directory is not writable. Diagnostic output is scattered and hard to find. `.gitignore` covers `logs/` only in this repository.

**Recommended solution** *(configuration change: needs approval)*
Use an absolute or user-scoped location, for example `logging.file.name: ${user.home}/.github-mcp-server/logs/github-mcp-server.log`, or make it configurable through an environment variable with that default. Document the location in `README.md`.

---

### ARCH-24: `Retry-After` assumed to be in seconds

**Status: NEW**

**Status (TASK-006): RESOLVED.** `retryAfterText` accepts 1–9 digits ("Retry after N seconds.", unchanged) or an RFC 1123 date ("Retry after *instant* UTC."); anything else gives "Wait at least 60 seconds before retrying." and is never copied into the message (T-RA-03, including injected text). The quirk that any non-blank `Retry-After` on a 403 marks a rate limit is unchanged.

| Field | Detail |
|---|---|
| Severity | **Informational** |
| Affected component | `GitHubApiClient.createRateLimitException` |
| Priority | P3 |

**Evidence**
`GitHubApiClient.java` line 136: `message += "Retry after " + retryAfter + " seconds.";` The header value is inserted as text without parsing. HTTP allows `Retry-After` to be either delta-seconds or an HTTP date. Separately, `isRateLimitExceeded` (line 112) treats **any** non-blank `Retry-After` on a 403 as a rate limit.

**Technical impact**
GitHub currently sends seconds, so the behaviour is correct today. A date value, from GitHub or from a proxy in front of a GitHub Enterprise base URL, would produce a message like "Retry after Wed, 21 Oct ... seconds." Low practical risk.

**Recommended solution** *(source change: needs approval)*
Parse the value as a long; if that fails, try an HTTP date; otherwise fall back to the generic wait message. Add a test (ARCH-11).

---

### ARCH-25: Token sent to any configured base URL, including plain HTTP

**Status: NEW**

**Status (TASK-004): RESOLVED.** `base-url` must match `^https://\S+$`; anything else stops startup (T-CFG-03). Stub tests that use `http://localhost` build `GitHubProperties` directly and bypass validation on purpose.

| Field | Detail |
|---|---|
| Severity | **Low** |
| Affected component | `GitHubApiClient.get`, `GitHubProperties` |
| Priority | P3 |

**Evidence**
- `GitHubApiClient.java` line 33: `URI.create(properties.getBaseUrl() + endpoint)`; line 36 always attaches `Authorization: Bearer <token>`.
- `GitHubProperties.java` line 11: `baseUrl` has no scheme or host validation.
- `GitHubApiClientMockTest.java` lines 107–110 show that an `http://` base URL is accepted and the token is sent over it.

**Technical impact**
`github.api.base-url` can be overridden by an environment variable or system property (`GITHUB_API_BASE_URL`). A typo or a malicious override would send the token in clear text or to a non-GitHub host. Only someone who already controls the process environment can do this, so the risk is low. Supporting GitHub Enterprise legitimately needs a configurable base URL.

**Recommended solution** *(source change: needs approval)*
Validate `baseUrl` at startup together with ARCH-06: require `https`, except for `localhost`/`127.0.0.1` so tests keep working, and log the effective host once at startup (to the file or stderr, see ARCH-01).

---

## 5. Quality attribute assessment

| Attribute | Rating | Rationale |
|---|---|---|
| Maintainability | Good | Small, clear classes. Reduced by duplicated validation (ARCH-10). |
| Reliability | Fair | Good HTTP error mapping and timeouts. Weakened by stdout pollution (ARCH-01), silent truncation (ARCH-03), no startup check (ARCH-06) and no handling of transient failures (ARCH-21). |
| Security | Fair | Sound token handling and input checks. Prompt-injection exposure (ARCH-05), misleading scope wording (ARCH-07) and an unvalidated base URL (ARCH-25) need attention. |
| Performance | Fair | Fine per call. Payload size (ARCH-04) is the main cost. |
| Scalability | Adequate for scope | Single-client STDIO by design (ARCH-20). |
| Extensibility | Good | New tools are easy to add. A shared validator and response records would make it easier. |
| Testability | Fair | The client is very testable, but several of its branches are untested; the tool layer and MCP contract have no tests (ARCH-11). |
| Observability | Poor | No application logging (ARCH-22); log file location depends on the launch directory (ARCH-23); console logs go to stdout (ARCH-01). |

---

## 6. Recommended roadmap

All items need developer approval before any change to source, configuration or `pom.xml`.

| Step | Items | Type of change | Effort |
|---|---|---|---|
| 1 | ARCH-19: commit current work, ignore `settings.local.json`, README. **Done** (rev. 3 and TASK-003) | Git + documentation | XS |
| 2 | ARCH-01, ARCH-23: logging off stdout, stable log location, stdout-is-JSON test. **Done** (TASK-004) | Configuration + test | S |
| 3 | ARCH-02: tool annotations and titles | Source (annotations) | XS |
| 4 | ARCH-06, ARCH-25: `@Validated` properties incl. token and base URL. **Done** (TASK-004) | Source | XS |
| 5 | ARCH-11: tool and contract tests, client branch tests; ARCH-12, ARCH-13 test fixes | Tests | S |
| 6 | ARCH-04 + ARCH-08: summary records, filter pull requests | Source | M |
| 7 | ARCH-03: pagination per AD-02 | Source | M |
| 8 | ARCH-07: descriptions and `list_repositories` endpoint per AD-01 | Source | S–M |
| 9 | ARCH-10, ARCH-17: shared validator | Source | S |
| 10 | ARCH-09, ARCH-14, ARCH-24: error type, 2xx, redirects, `Retry-After` parsing (ARCH-24 **done**, TASK-006) | Source | S |
| 11 | ARCH-22, ARCH-21: request logging, limited retry (ARCH-21 **done**, TASK-006) | Source | S |
| 12 | ARCH-05: untrusted-content guidance | Source + documentation | S |
| 13 | ARCH-15 (package part **done**, TASK-005), ARCH-16, ARCH-18: housekeeping | Source, `pom.xml`, configuration | S |

Do step 6 before step 7: paginating before trimming payloads would multiply the payload problem. Do step 2 before step 11: logging must leave stdout first.

---

## 7. Differences from SDD.md

### 7.1 Revision 1 differences (incorporated into SDD v1.1)

All rows below were incorporated into `SDD.md` version 1.1. Kept as a record.

| SDD v1.0 location | SDD v1.0 said | Review finding |
|---|---|---|
| §11, §15 L11, Appendix A4 | Console logging on stdout a *possible* risk | **Confirmed** at runtime (ARCH-01) |
| §13.1, Appendix A2 | Exception mapping to MCP not checked | **Resolved**: `isError: true`, text `Error invoking method: <method>\r\n<message>` (ARCH-09) |
| §10.3 item 1, Appendix A3 | Startup without `GITHUB_TOKEN` not tested | **Resolved**: server starts normally (ARCH-06) |
| §8 (get_issue) | Missing or non-integer `issueNumber` handling not checked | **Resolved**: rejected by JSON-schema validation, `isError: true` |
| §8 | No mention of tool annotations | All tools `destructiveHint: true`, `readOnlyHint: false` (ARCH-02) |
| §4, §11 | No mention of advertised capabilities | Unused capabilities advertised (ARCH-18) |
| §1.4 | Uncommitted rate-limit code | Built JAR includes it (ARCH-19) |

### 7.2 Revision 2: items for the next SDD update

These are **not yet** in SDD v1.1. Apply them through the `sdd-update` skill when approved.

| SDD area | Item |
|---|---|
| §13 Error handling | No retry or backoff (ARCH-21); `Retry-After` handled as seconds only (ARCH-24) |
| §10 Security / §11 Configuration | `base-url` is not validated and the token is sent to any configured host (ARCH-25); `.claude/settings.local.json` is not git-ignored (ARCH-19; fixed in `5eb2716`, rev. 3) |
| §11 Configuration | Relative log file path depends on the launch directory (ARCH-23) |
| §15 Limitations | No application-level logging (ARCH-22) |
| §14 Testing | Specific untested `GitHubApiClient` branches and the duplicate 403 test (ARCH-11) |

### 7.3 Revision 3: state of the SDD

SDD v1.2 and v1.3 already record the per-tool partial resolutions of ARCH-02, -03, -04, -05, -07 and -11 for `list_repositories`, and v1.3 corrects the git state. Still to do:

| SDD area | Item |
|---|---|
| §15 Limitations | ARCH-21 to ARCH-25 from §7.2 are not yet in §15 |
| §15 Limitations, L20 | Lost replies with concurrent requests has no review ID. Reserve an `ARCH-nn` on `develop` with a one-line "Proposed" entry before adding the finding (sdd-workflow §6.5) |
| §13 Error handling | The raw `Retry-After` value is copied into the error text the model sees (related to ARCH-24); parse it or fall back to 60 seconds |

---

## 8. Assumptions and open questions

| # | Item | Type |
|---|---|---|
| Q1 | Exact tool-annotation attribute names on Spring AI 2.0.0 `@McpTool` (ARCH-02) and the effect of `spring.ai.mcp.server.stdio=false` in tests (ARCH-13) need checking against the framework. | **Annotation names resolved (rev. 3):** `title` and `annotations = @McpTool.McpAnnotations(...)`, used on `list_repositories` (SDD A11). The ARCH-13 part is still open. |
| Q2 | Intended data scope (ARCH-07). | **Decided:** AD-01 (SDD §2.3) |
| Q3 | Pagination model (ARCH-03). | **Decided:** AD-02 (SDD §2.3) |
| Q4 | Runtime evidence comes from the revision 1 probe of `target/github-mcp-server-0.0.1.jar`. It was not re-collected in revision 2. It is assumed still valid because no source or configuration file has changed since 2026-12-06. The JAR's own timestamp (1980-02-01, a reproducible-build value) cannot confirm when it was built. | Assumption |
| Q5 | Whether `type=public` is a supported value for `GET /users/{owner}/repos` was not checked; under AD-01, `list_repositories` cannot list private repositories through this endpoint at all. | **Obsolete (rev. 3):** `list_repositories` now uses `GET /user/repos` (SDD A9). |
| Q6 | Severity ratings assume local, single-user use with Claude Code. They would rise for shared or remote deployment. | Assumption |
| Q7 | Whether Spring Boot 4.1.2 binds `GITHUB_API_BASE_URL` to `github.api.base-url` through relaxed binding (ARCH-25) follows standard Spring Boot behaviour but was not tested in this project. | Assumption |
