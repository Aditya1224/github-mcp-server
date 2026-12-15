# Testing Standards

## 1. Framework and style

- JUnit 5 and Mockito, both from `spring-boot-starter-test`. No new test dependency without approval.
- **HTTP-level tests** use a JDK `com.sun.net.httpserver.HttpServer` stub on a random port, as in `GitHubApiClientMockTest` and `GitHubApiClientResponseTest`. No external services.
- **Tool-level tests** stub `GitHubApiClient` with Mockito (`RepositoryToolsTest`) and live in the tool's feature package.
- **Contract tests** read the published tool list through `McpSyncServer.listTools()` (`ToolContractTest`). `ToolSnapshotTest` compares every published tool with `src/test/resources/contract/tools-list.json`. A story that changes a tool on purpose replaces that file with the one the failing test writes to `target/tool-snapshot/`, and its SDD records the change.
- **Architecture tests** (`PackageDependencyTest`) read the source under `src/main/java` and check the package rules of `coding-standards.md` §2 and the no-console-output rule.
- **Process tests** start the server as a separate JVM and talk MCP over STDIO (`StdioProtocolChannelTest`). They use only the production `application.yml` (`--spring.config.location=classpath:/application.yml`), a synthetic token, a temporary `GITHUB_MCP_LOG_DIR`, and make no GitHub request.
- **Spring context tests** get their token and log path from `src/test/resources/config/application.yml`, so they run without `GITHUB_TOKEN` and never write logs outside `target/`.
- Test fixtures under `src/test/resources/github/` contain **synthetic data only**, never copies of real account data.

## 2. Test IDs

- Each test that covers a feature requirement carries its test ID in its display name or comment: `TASK-NNN TC-nnn` for Feature SDDs written to the SDD documentation standard (§7); tests of TASK-002 to TASK-011 keep their prefixes (for example `T-TOOL-01`, `T-PAGE-04`, `T-LINK-02`).
- Every test ID appears in the Feature SDD's Testing Strategy (§11 of `specs/features/TASK-NNN/design.md`; up to TASK-011, the story's `traceability.md`).
- Every functional requirement (FR) has at least one automated test (NFR-09 of TASK-002).

## 3. Required coverage for a new or changed tool

| Area | What to test |
|---|---|
| Endpoint | The exact GitHub path and query string, including defaults |
| Request count | Exactly one client call per tool call (`verify(client, times(1))`) |
| Validation | Each invalid input fails with its fixed message and makes **no** GitHub request (`verifyNoInteractions`) |
| Mapping | Each DTO has exactly the documented fields, no more |
| Pagination | `hasNextPage` true only with `Link: rel="next"`; empty page returns `items: []` |
| Errors | 401, 403, 429 and 5xx produce the existing messages |
| Security | The stub token string is absent from every result and error message |
| Contract | Tool name, description, parameters, `required` list and annotations as published |

## 4. Regression rules

- **Existing tests are not modified** to make a change pass. If an existing test must change, the task SDD records why and the owner approves it.
- Before changing shared code, add baseline tests that pin the current behaviour of the other tools (as `RepositoryToolsBaselineTest` did for TASK-002), and keep them unchanged afterwards.
- Before moving code between packages, snapshot what clients see (as `ToolSnapshotTest` did for TASK-005), so a move cannot change a tool unnoticed.
- The full suite (`./mvnw test`) passes after every implementation step.
- **Failures stay visible.** Every test run during a task is a row in the task SDD's progress log (sdd-workflow §5). A failed run is never removed: it is followed by a row for the fix and a row for the retest. A fix to a regression is retested with the full suite, not only the failing test.

## 5. Live verification

- Live checks against `api.github.com` are manual, read-only, and recorded in the Feature SDD (§13 Verification Evidence, dated) with counts only, not repository content. Test-suite counts are not recorded (sdd-workflow §9).
- `GitHubApiClientIntegrationTest` is the only automated test that calls GitHub. Do not add more without approval (ARCH-12).

## 6. Running tests

- Run `./mvnw test`.
- On Windows, stop any MCP client that is running the JAR before `./mvnw package`, otherwise `spring-boot:repackage` fails.
- CI (`.github/workflows/ci.yml`) runs `./mvnw -B test` on every pull request to `develop` and `main`, without `GITHUB_TOKEN`, so `GitHubApiClientIntegrationTest` is skipped there. A green CI check is required to merge; it does not replace running the suite locally after every plan step.
