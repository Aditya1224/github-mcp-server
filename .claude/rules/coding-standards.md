# Coding Standards

These rules apply to all production code under `src/main`. They describe how the existing code is written. New code follows them unless a feature SDD records an approved exception.

## 1. Platform

- Java 21, Spring Boot 4.1, Spring AI 2.0 (MCP server, STDIO transport), Maven wrapper (`./mvnw`).
- JSON uses Jackson 3 (`tools.jackson.*`), which is already on the compile classpath. Do not add Jackson 2 or another JSON library.
- Do not add a Maven dependency, or change `pom.xml` or `application.yml`, without explicit approval.

## 2. Package layout

The code is packaged **by feature** (TASK-005).

| Package | Kind | Contents | May use (project packages) |
|---|---|---|---|
| `com.aditya.github.mcp` | Root | `GitHubMcpServerApplication` only | none |
| `github` | Shared | `GitHubApiClient`, `GitHubProperties`, `GitHubResponse` | none |
| `pagination` | Shared | Generic paging types | none (NFR-08 of TASK-002) |
| `repository` | Feature | `RepositoryTools` and the repository DTOs, mapper and enums. "Repository" means a GitHub repository, not a Spring Data repository. | `github`, `pagination` |
| `issue` | Feature | `IssueTools` | `github`, `pagination` |

- A feature package holds its `@McpTool` class, its DTOs and its mapper. A feature package **never** uses another feature package; shared code goes into `github` or `pagination`, or into a new shared package approved in the feature SDD.
- Tool classes have no HTTP or JSON parsing logic of their own beyond calling mappers.
- Classes used only inside their feature package are **package-private**; only the tool class is `public`.
- A new feature adds one package and one entry in `PackageDependencyTest.ALLOWED`. The test fails on an unknown package or a forbidden dependency.
- `src/test/resources/config/` is a Spring Boot config location, not a Java package.

## 3. Types

- Prefer **records** for immutable data (`PageRequest`, `PageInfo`, `RepositorySummary`, `GitHubResponse`).
- Stateless helpers are `final class` with no Spring annotation (`LinkHeader`, `RepositoryMapper`); `public` only when another package uses them.
- Only classes that need injection are `@Component`.
- Use enums for closed sets of values (`RepositoryVisibility`).

## 4. MCP tools

- Every tool has `name`, a `description` that states its real access scope (AD-01), and correct annotations: read-only tools set `readOnlyHint = true`, `destructiveHint = false` (ARCH-02).
- The description says which returned fields are untrusted text written by GitHub users (ARCH-05).
- List tools follow AD-02: optional `page` and `perPage`, server maximum enforced by rejection, `hasNextPage` from the `Link` header.
- Tools return compact DTOs, not raw GitHub JSON (ARCH-04).
- One GitHub request per tool call. No automatic fetching of further pages. The only repeats are the bounded retries of temporary failures inside `GitHubApiClient` (TASK-006); tools never retry on their own.

## 5. Validation and errors

- Validate all input **before** any network call.
- Reject invalid input with `IllegalArgumentException` and a **fixed message that does not repeat the input**.
- Use `Locale.ROOT` for every case conversion (ARCH-17).
- GitHub HTTP errors go through the existing `GitHubApiClient` status mapping. Do not add a second mapping. Do not add retries for rate limits, 4xx or 500; the retry rules are in `GitHubApiClient` (TASK-006 feature SDD §6.1).

## 6. STDIO safety and security

- Never write to `System.out` or `System.err` in `src/main`. Standard output is the MCP protocol channel (ARCH-01).
- Framework logging goes to stderr and the log file through `src/main/resources/logback-spring.xml`. Do not add a stdout appender or a `logging.*` setting that sends logs to stdout. `StdioProtocolChannelTest` fails if any non-JSON-RPC line reaches stdout.
- Do not add loggers without an approved design.
- New configuration under `github.api.*` is validated in `GitHubProperties` with Bean Validation and a fixed message. An environment placeholder for a required value has an empty default (`${VAR:}`), so an undefined variable fails validation instead of binding as the literal text `${VAR}`.
- The GitHub token must never appear in a tool result, exception message or log line.
- Never hard-code credentials. The token comes from the environment through `GitHubProperties`.

## 7. Change discipline

- Changes to shared classes (`GitHubApiClient`, `pagination`) are additive. Existing method signatures and behaviour stay the same unless the feature SDD approves a change.
- Do not change the behaviour of other tools as a side effect. Run a regression impact analysis (`regression-impact-analysis` skill) before touching shared code.
