# Implementation Plan: TASK-006, Bounded retry and `Retry-After` parsing

| Item | Value |
|---|---|
| Task | TASK-006 |
| GitHub issue | [#10](https://github.com/Aditya1224/github-mcp-server/issues/10) |
| Branch | `feature/task006-retry-backoff` |
| Status | **Done** (steps 0–6, each approved by the project owner, 2026-12-15) |
| Plan version | 1.0 |
| Parent documents | [Feature SDD](design.md) · [SDD.md](../../architecture/SDD.md) · [Traceability](traceability.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved |
| 1.0 | 2026-12-15 | All steps done. The step 5 JAR was built in a separate clone, so the running MCP server did not need to be stopped. |

## Rules for every step
- **R-1** `./mvnw test` passes after every step, without `GITHUB_TOKEN`.
- **R-2** Existing tests are not modified. Baseline tests from step 1 stay unchanged afterwards.
- **R-3** One kind of change per step.
- **R-4** Change report after every step (files, tests, result, deviations).
- **R-5** One commit per step, `TASK-006 #10 <type>: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Tests | Production change? |
|---|---|---|---|---|
| 0 | Pre-implementation checks, regression impact | AS-01–AS-03 | | No |
| 1 | Baseline tests for the client | FR-04, NFR-02 | T-BASE-01, T-BASE-02 | No |
| 2 | Settings `max-attempts`, `retry-backoff` | FR-09 | T-CFG-01 | `GitHubProperties`, `application.yml` |
| 3 | Bounded retry with backoff | FR-01–FR-05, FR-10 | T-RETRY-01–06 | `GitHubApiClient` |
| 4 | `Retry-After` parsing | FR-06–FR-08 | T-RA-01–03 | `GitHubApiClient` |
| 5 | Verification | all | full suite, CI, built JAR | No |
| 6 | Documentation (separate approval) | | | No |

## Step 0: Pre-implementation checks
- AS-01: small JDK probe (closed port, unroutable address, slow stub) recording the exception classes.
- AS-02: `grep` the tests for 502/503/504.
- AS-03: parse sample dates with `RFC_1123_DATE_TIME`.
- Run `regression-impact-analysis`.
**Done when:** findings recorded in feature SDD §17.

## Step 1: Baseline tests
**Changes:** new `github/GitHubApiClientBaselineTest` with a counting stub: one request and the exact message for 200, 401, 403, 404, 429, 500 and the three rate-limit message forms.
**Done when:** they pass on the unchanged client.

## Step 2: Settings
**Changes:** `GitHubProperties` gets `maxAttempts` (default 3, `@Min(1) @Max(5)`) and `retryBackoff` (default 500 ms, `@NotNull`, `@DurationMin(nanos = 0)`, `@DurationMax(seconds = 5)`); `application.yml` gets both values. No behaviour change yet.
**Tests:** T-CFG-01 added to a new test class (the TASK-004 validation test stays unchanged).

## Step 3: Retry
**Changes:** retry loop in `getResponse` as in feature SDD §6.1 and FR-05.
**Tests:** new `GitHubApiClientRetryTest` (T-RETRY-01–06).
**Done when:** full suite passes; baseline unchanged and green.

## Step 4: `Retry-After`
**Changes:** `createRateLimitException` uses the parsing of §6.2.
**Tests:** T-RA-01–03 in a new test class; T-BASE-02 still green (numeric seconds unchanged).

## Step 5: Verification
Full suite; push; pull request to `develop` with `Closes #10`; CI green; built JAR in a separate clone: `tools/list` identical (snapshot), startup with defaults, startup refused with `max-attempts` 0. No GitHub request.

## Step 6: Documentation
`sdd/SDD.md` (§7.3 client, §11 configuration, §13 errors, §14 tests, limitations), `README.md` configuration table, sequence diagram error path, architecture review (ARCH-21, ARCH-24), `traceability.md`.
