# Coding Standards

These rules apply to all production code under `src/main`. They describe how the existing code is written. New code follows them unless a feature SDD records an approved exception.

## 1. Platform

- Java 21, Spring Boot 4.1, Spring AI 2.0 (MCP server, STDIO transport), Maven wrapper (`./mvnw`).
- JSON uses Jackson 3 (`tools.jackson.*`), which is already on the compile classpath. Do not add Jackson 2 or another JSON library.
- Do not add a Maven dependency, or change `pom.xml` or `application.yml`, without explicit approval.

## 2. Package layout

| Package | Contents |
|---|---|
| `com.aditya.github.mcp` | Application entry point only |
| `config` | `GitHubProperties`, `GitHubApiClient`, `GitHubResponse` |
| `pagination` | Generic paging types. **Must not import** from `repository`, `tools` or any feature package (NFR-08 of TASK-002). |
| `repository` | Repository-specific DTOs, mapper and enums |
| `tools` | `@McpTool` classes. No HTTP or JSON parsing logic of their own beyond calling mappers. |

A new feature gets its own package for its DTOs and mapper (for example `issue`), and reuses `pagination`.

## 3. Types

- Prefer **records** for immutable data (`PageRequest`, `PageInfo`, `RepositorySummary`, `GitHubResponse`).
- Stateless helpers are `public final class` with no Spring annotation (`LinkHeader`, `RepositoryMapper`).
- Only classes that need injection are `@Component`.
- Use enums for closed sets of values (`RepositoryVisibility`).

## 4. MCP tools

- Every tool has `name`, a `description` that states its real access scope (AD-01), and correct annotations: read-only tools set `readOnlyHint = true`, `destructiveHint = false` (ARCH-02).
- The description says which returned fields are untrusted text written by GitHub users (ARCH-05).
- List tools follow AD-02: optional `page` and `perPage`, server maximum enforced by rejection, `hasNextPage` from the `Link` header.
- Tools return compact DTOs, not raw GitHub JSON (ARCH-04).
- One GitHub request per tool call. No automatic fetching of further pages.

## 5. Validation and errors

- Validate all input **before** any network call.
- Reject invalid input with `IllegalArgumentException` and a **fixed message that does not repeat the input**.
- Use `Locale.ROOT` for every case conversion (ARCH-17).
- GitHub HTTP errors go through the existing `GitHubApiClient` status mapping. Do not add a second mapping.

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
