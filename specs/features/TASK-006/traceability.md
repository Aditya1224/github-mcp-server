# Traceability: TASK-006, Bounded retry and `Retry-After` parsing

| Item | Value |
|---|---|
| Task | TASK-006 |
| GitHub issue | [#10](https://github.com/Aditya1224/github-mcp-server/issues/10) |
| Branch | `feature/task006-retry-backoff` |
| Pull request | [#21](https://github.com/Aditya1224/github-mcp-server/pull/21) (description contains `Closes #10`) |
| Commits | `feff4bc` SDD, plan, traceability · `165fff7` baseline tests · `a4e46ff` retry settings · `77367fb` retry with backoff · `225ced8` `Retry-After` parsing · `c55f12d` verification evidence · documentation step (this file) |
| Status | Implemented and verified |
| Related | [Feature SDD](design.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Bounded retry with backoff for 5xx and network timeouts | FR-01–FR-05 | Met for 502, 503, 504 and connection failures (OQ-01, OQ-02) |
| Parse `Retry-After` as seconds or HTTP date; never copy the raw value | FR-06–FR-08 | Met |
| Keep the existing status-to-message mapping | FR-03, NFR-02 | Met |
| AC: transient 502 then 200 returns the result | FR-01 | Met |
| AC: retries stop at the configured maximum with the existing message | FR-03 | Met |
| AC: 401, 403, 404 never retried | FR-04 | Met |
| AC: malformed `Retry-After` falls back to the default wait | FR-08 | Met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01, FR-02 | §6.1 | `GitHubApiClient.getResponse`, `isRetryable` | `GitHubApiClientRetryTest` (T-RETRY-01, T-RETRY-03) | AC-01 | Verified |
| FR-03 | §6.1 | `GitHubApiClient.getResponse`, `toResult` | `GitHubApiClientRetryTest` (T-RETRY-02, T-RETRY-03) | AC-02 | Verified |
| FR-04 | §6.1 | `GitHubApiClient.isRetryable` | `GitHubApiClientBaselineTest` (T-BASE-01), T-RETRY-04 | AC-03 | Verified |
| FR-05 | §1.2 S2 | `GitHubApiClient.backoffMillis`, `pause` | T-RETRY-05 | | Verified |
| FR-06–FR-08 | §6.2 | `GitHubApiClient.retryAfterText` | `GitHubApiClientRetryAfterTest` (T-RA-01–03), T-BASE-02 | AC-04 | Verified |
| FR-09 | §8 | `GitHubProperties`, `application.yml` | `GitHubPropertiesRetrySettingsTest` (T-CFG-01); built JAR with `max-attempts=0` | | Verified |
| FR-10 | §6.1 | `GitHubApiClient.pause` | T-RETRY-06 | | Verified |
| NFR-01 | §4 | defaults 3 / 500 ms | T-RETRY-05 | | Verified |
| NFR-02 | §12 | — | T-BASE-01, T-BASE-02, existing client tests unchanged, `ToolSnapshotTest`, built JAR | AC-05 | Verified |
| NFR-03 | §10 | `retryAfterText` | T-RA-03, T-RETRY-02, T-CFG-01 | | Verified |
| NFR-04 | §4 | `pom.xml` unchanged | diff review | | Implemented |
| NFR-05 | §4 | — | test waits of 2–200 ms | | Implemented |

## 3. Acceptance criteria

Evidence: feature SDD §17.3.

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Pass | T-RETRY-01 |
| AC-02 | Pass | T-RETRY-02, T-RETRY-03 |
| AC-03 | Pass | T-BASE-01 |
| AC-04 | Pass | T-RA-03 |
| AC-05 | Pass | T-REG-01 (312 tests, CI green); built JAR identical tools and errors |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| ARCH-21 | Resolved |
| ARCH-24 | Resolved |
| L4 | Partly resolved: retry added; caching not added; rate limits deliberately not retried |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|
| — | None. Refinement RF-1 within the approved design (feature SDD §17.1) | Project owner, 2026-12-15 |

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| ARCH-22 logging of retries | Later story |
| ARCH-09 error type, ARCH-14 redirects and 2xx | Later story |
| Retry not observed against real GitHub (a 503 cannot be produced on demand) | Covered by stub tests |
