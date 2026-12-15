# Implementation Plan: TASK-004, STDIO-safe logging and startup checks

| Item | Value |
|---|---|
| Task | TASK-004 |
| GitHub issue | [#8](https://github.com/Aditya1224/github-mcp-server/issues/8) |
| Branch | `feature/task004-stdio-logging-startup-checks` |
| Status | **Done** (steps 0–5, each approved by the project owner, 2026-12-15) |
| Plan version | 1.0 |
| Parent documents | [Feature SDD](design.md) · [SDD.md](../../architecture/SDD.md) · [Traceability](traceability.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved |
| 1.0 | 2026-12-15 | All steps done. The step 4 JAR was built in a separate clone, so the MCP server did not need to be stopped. |

## Rules for every step

### R-1. Build stays green
`./mvnw test` passes after every step, locally and in CI once the branch is pushed.

### R-2. Existing tests are not modified
The context tests get their token from a new test resource file, not from edits.

### R-3. Scope of production changes
Only the files listed for the step: `application.yml`, `logback-spring.xml`, `GitHubProperties.java`. `GitHubApiClient` and the tools do not change.

### R-4. Preserve existing local changes
Check `git status` before starting.

### R-5. Change report after every step
| Item | Content |
|---|---|
| Files changed | |
| Tests added | |
| Test result | `N tests, 0 failures` |
| Deviations | none / D-004-nn |

### R-6. Commits
One commit per step, message `TASK-004 #8 <type>: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Tests | Shared code? |
|---|---|---|---|---|
| 0 | Pre-implementation checks and regression impact | AS-01 to AS-04 | | No |
| 1 | Test token for context tests | NFR-03 | T-REG-01 | No |
| 2 | Logging off stdout, stable log location | FR-01 to FR-03 | T-STDIO-01, T-STDIO-02, T-LOG-01 | Configuration |
| 3 | Startup validation | FR-04 to FR-07 | T-CFG-01 to T-CFG-05 | `GitHubProperties` |
| 4 | Verification | all | built JAR, CI | No |
| 5 | Documentation (separate approval) | | | No |

## Step 0: Pre-implementation checks
- AS-01: start the current JAR without `GITHUB_TOKEN` and read back the bound token length through a throw-away check (no GitHub call), or confirm from the Spring Boot binder behaviour.
- AS-02: list the logback resources inside the Spring Boot 4.1 JAR.
- AS-03: confirm the `classpath:/config/` location with Spring Boot 4.1 documentation or a throw-away test.
- AS-04: confirm Hibernate Validator is on the runtime classpath (`./mvnw dependency:tree`).
- Run the `regression-impact-analysis` skill for `GitHubProperties`, `application.yml` and the new logback file.

**Done when:** findings recorded in feature SDD §17.

## Step 1: Test token for context tests
**Changes:** add `src/test/resources/config/application.yml` with `github.api.token: test-token`.
**Tests:** full suite without `GITHUB_TOKEN` set in the shell, to imitate CI.
**Done when:** 234 tests pass (integration test skipped) with no token.

## Step 2: Logging off stdout, stable log location
**Changes:** add `logback-spring.xml`; change `logging.file.name` in `application.yml`.
**Tests:** `StdioProtocolChannelTest` (T-STDIO-01, T-STDIO-02, T-LOG-01).
**Done when:** the new test passes, and it fails when `logback-spring.xml` is removed (checked once, not committed).

## Step 3: Startup validation
**Changes:** `GitHubProperties` (`@Validated`, constraints); `token: ${GITHUB_TOKEN:}` in `application.yml`.
**Tests:** `GitHubPropertiesValidationTest` (T-CFG-01 to T-CFG-05).
**Done when:** all pass and the full suite passes without `GITHUB_TOKEN`.

## Step 4: Verification
- Full suite locally; push; CI green.
- Built JAR: stdout of `initialize`, `tools/list` and one failing tool call (bad argument, no GitHub call) contains only JSON-RPC; stderr has the logs.
- Built JAR without `GITHUB_TOKEN`: exits at startup; stderr names `github.api.token`.
- `tools/list` unchanged against the previous JAR.
- Run `regression-impact-analysis` on the full diff.

## Step 5: Documentation
Update `sdd/SDD.md` (§11 configuration and logging, §10 security, L6, L11, L12), the architecture review (ARCH-01, ARCH-06, ARCH-23, ARCH-25), `README.md` (log location, `GITHUB_MCP_LOG_DIR`, startup failure), `coding-standards.md` §6, and `traceability.md`.

## Follow-up tasks (not part of TASK-004)
- ARCH-22: application logging in project code.
- ARCH-18: turn off unused MCP capabilities.
- L20: concurrent requests over STDIO.
