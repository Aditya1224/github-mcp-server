# Traceability: TASK-006, Bounded retry and `Retry-After` parsing

| Item | Value |
|---|---|
| Task | TASK-006 |
| GitHub issue | [#10](https://github.com/Aditya1224/github-mcp-server/issues/10) |
| Branch | `feature/task006-retry-backoff` |
| Pull request | To be opened in plan step 5 (description contains `Closes #10`) |
| Commits | To be added per plan step |
| Status | Not started |
| Related | [Feature SDD](SDD.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Bounded retry with backoff for 5xx and network timeouts | FR-01–FR-05 | Not met |
| Parse `Retry-After` as seconds or HTTP date; never copy the raw value | FR-06–FR-08 | Not met |
| Keep the existing status-to-message mapping | FR-03, NFR-02 | Not met |
| AC: transient 502 then 200 returns the result | FR-01 | Not met |
| AC: retries stop at the configured maximum with the existing message | FR-03 | Not met |
| AC: 401, 403, 404 never retried | FR-04 | Not met |
| AC: malformed `Retry-After` falls back to the default wait | FR-08 | Not met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01, FR-02 | §6.1 | `GitHubApiClient` | T-RETRY-01, T-RETRY-03 | AC-01 | |
| FR-03 | §6.1 | `GitHubApiClient` | T-RETRY-02, T-RETRY-03 | AC-02 | |
| FR-04 | §6.1 | `GitHubApiClient` | T-BASE-01, T-RETRY-04 | AC-03 | |
| FR-05 | §1.2 S2 | `GitHubApiClient` | T-RETRY-05 | | |
| FR-06–FR-08 | §6.2 | `GitHubApiClient` | T-RA-01–03, T-BASE-02 | AC-04 | |
| FR-09 | §8 | `GitHubProperties`, `application.yml` | T-CFG-01 | | |
| FR-10 | §6.1 | `GitHubApiClient` | T-RETRY-06 | | |
| NFR-02 | §12 | — | T-BASE-01, T-BASE-02, existing tests | AC-05 | |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 – AC-05 | Not run | |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| ARCH-21 | To be resolved |
| ARCH-24 | To be resolved |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| ARCH-22 logging of retries | Later story |
| ARCH-09 error type, ARCH-14 redirects and 2xx | Later story |
