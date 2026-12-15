# Architecture snapshot: GitHub MCP Server

A compact digest of the structural facts in [`sdd/SDD.md`](../sdd/SDD.md) v3.0 (2026-12-15), for quick orientation. `SDD.md` is the source of truth: if they differ, `SDD.md` wins and this file is regenerated from it. It holds no finding status, git state or test counts (sdd-workflow §7).

## Identity

| Item | Value |
|---|---|
| Artifact | `com.aditya:github-mcp-server:0.0.1`, executable JAR `target/github-mcp-server-0.0.1.jar` |
| Platform | Java 21, Spring Boot 4.1.2, Spring AI 2.0.0 (`spring-ai-starter-mcp-server`), Jackson 3, Maven wrapper |
| Purpose | Read GitHub repositories and issues for requirements engineering, through MCP |

## Runtime shape

| Aspect | Fact | SDD |
|---|---|---|
| Deployment | Child process of one MCP client (registered as `github-requirements` in `.mcp.json`); one token per process | §2.2 |
| Transport | MCP JSON-RPC over STDIO only; `web-application-type: none`; stdout carries protocol messages only, logs go to stderr and a file | §2.1, §7.1 |
| Execution | Spring AI MCP `SYNC`; blocking JDK `HttpClient`; stateless (no cache, database or session) | §2.1, §6.1 |
| Outbound | GitHub REST API over HTTPS, `GET` only, `X-GitHub-Api-Version: 2022-11-28` | §4.8 |
| Identity | `GITHUB_TOKEN` from the environment, bound to `github.api.token`, validated at startup; token scopes are the only access control | §5.1, §5.4 |

## Packages (`com.aditya.github.mcp`)

| Package | Kind | Contents | May use |
|---|---|---|---|
| root | Entry point | `GitHubMcpServerApplication` | — |
| `github` | Shared | `GitHubApiClient`, `GitHubProperties`, `GitHubResponse` | none |
| `pagination` | Shared | `PageRequest`, `PageInfo`, `LinkHeader` | none |
| `repository` | Feature | `RepositoryTools` (public), `RepositoryMapper`, `RepositorySummary`, `RepositoryDetail`, `RepositoryPage`, `RepositoryVisibility` (package-private) | `github`, `pagination` |
| `issue` | Feature | `IssueTools` (public), `IssueMapper`, `IssueSummary`, `IssueDetail`, `IssuePage` (package-private) | `github`, `pagination` |

A feature package never uses another feature package; `PackageDependencyTest` enforces this and the no-console-output rule (§3.4).

## Tools

| Tool | Endpoint | Result | Paging |
|---|---|---|---|
| `list_repositories` | `GET /user/repos?visibility=…&affiliation=owner&sort=full_name&direction=asc` | `RepositoryPage` (items of 8 fields) | AD-02 |
| `get_repository` | `GET /repos/{owner}/{repo}` | `RepositoryDetail` (19 fields) | — |
| `list_issues` | `GET /repos/{owner}/{repo}/issues?state=…` | `IssuePage`, pull requests removed | AD-02 |
| `get_issue` | `GET /repos/{owner}/{repo}/issues/{n}` | `IssueDetail`; pull requests rejected | — |

All four tools are read-only (`readOnlyHint: true`, `destructiveHint: false`) and return one JSON document as `text` content, with no `outputSchema`. One GitHub request per call, plus bounded retries (§4).

## Configuration (`github.api.*`)

| Key | Default | Rule |
|---|---|---|
| `base-url` | `https://api.github.com` | Must start with `https://` |
| `token` | `${GITHUB_TOKEN:}` | Must not be blank |
| `connect-timeout` / `read-timeout` | `10s` / `20s` | Positive |
| `max-attempts` / `retry-backoff` | `3` / `500ms` | 1–5 / 0–5 s |
| `logging.file.name` | `${GITHUB_MCP_LOG_DIR:~/.github-mcp-server/logs}/github-mcp-server.log` | — |

## Cross-cutting rules

- Input is validated before any network call; invalid input gets a fixed message that does not repeat the input.
- Retried: 502, 503, 504, refused connection and connect timeout only. Rate limits, other 4xx, 500 and read timeouts are never retried (§6.1, §6.3).
- The token never appears in results, error messages or logs (§5.2).
- Results are allow-listed DTOs, never raw GitHub JSON (§4.7).

## Decisions

| ID | Decision |
|---|---|
| AD-01 | Tools may access public and private repositories the token can read; descriptions say so (`list_repositories`: owned repositories only) |
| AD-02 | Client-controlled pagination: `page` (default 1), `perPage` (default 30, maximum 35, larger rejected), `hasNextPage` from `Link: rel="next"` |

## Quality gates

CI runs `./mvnw -B test` on every pull request to `develop` and `main`. Branch protection requires the `test` check and one approving review. `ToolSnapshotTest` pins the published tool list in `src/test/resources/contract/tools-list.json` (Appendix A).
