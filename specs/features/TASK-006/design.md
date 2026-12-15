# Feature SDD: TASK-006, Bounded retry and `Retry-After` parsing

> **Legacy Feature SDD, mapped (TASK-012).** Written before the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md). Everything below the line is the original record, unchanged except for link targets updated when the files moved. This block adds the standard metadata and maps the document to the 15-section Feature SDD template (standard §11.1); the document is not claimed to comply with that template.

| Field | Value |
|---|---|
| Document Title | Feature SDD: TASK-006, Bounded retry and `Retry-After` parsing |
| Document Type | Feature SDD (legacy, mapped) |
| Document ID | SDD-TASK-006 |
| Version | 1.0 (as recorded below) |
| Status | Implemented — merged into `develop` ([PR #21](https://github.com/Aditya1224/github-mcp-server/pull/21)); the original status line below is kept as recorded: "Implemented and verified (approved by the project owner 2026-12-15)" |
| Created Date | 2026-12-15 (first commit of the file) |
| Last Updated | 2026-12-16 (TASK-012: this block and link targets) |
| Author/Owner | Aditya1224 |
| Related Issues | [#10](https://github.com/Aditya1224/github-mcp-server/issues/10) |
| Related ADRs | Not applicable — no ADR named in this document |
| Tier | Not documented (tiers were introduced by TASK-011) |
| Branch | `feature/task006-retry-backoff` |
| Pull Request | [#21](https://github.com/Aditya1224/github-mcp-server/pull/21) |

**Section map to the Feature SDD template**

| Standard section | Where in this record |
|---|---|
| 1. Document Control and Metadata | the header table below; §16 Open questions and assumptions |
| 2. Objective | §1 Objective and scope |
| 3. Requirements | §3 Functional requirements; §4 Non-functional requirements |
| 4. Acceptance Criteria | §15 Acceptance criteria |
| 5. Current State Analysis | §2 Current implementation and limitations |
| 6. Proposed Design | §6 GitHub API integration; §7 Pagination; §8 Validation |
| 7. Architecture Impact | §11 Technical component impact; §12 Dependencies and regression risks |
| 8. API / MCP Contract | §5 MCP tool contracts |
| 9. Security Impact | §10 Security |
| 10. Failure Scenarios | §9 Error handling |
| 11. Testing Strategy | §13 Requirements traceability; §14 Test strategy |
| 12. Implementation Record | §17 Implementation record; [implementation-plan.md](implementation-plan.md) |
| 13. Verification Evidence | §17 Implementation record; [traceability.md](traceability.md) |
| 14. Deviations | §17 Implementation record; [traceability.md](traceability.md) |
| 15. References | the header table below |

---


| Item | Value |
|---|---|
| Task | TASK-006 |
| GitHub issue | [#10](https://github.com/Aditya1224/github-mcp-server/issues/10) |
| Branch | `feature/task006-retry-backoff` |
| Status | **Implemented and verified** (approved by the project owner 2026-12-15) |
| Document version | 1.0 |
| Document date | 2026-12-15 |
| Parent documents | [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) · [Architecture decisions](../../architecture/SDD.md#17-architecture-decisions) |
| Related | [Implementation plan](implementation-plan.md) · [Traceability](traceability.md) · [Feature overview](../overviews/resilience.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved. OQ-01 to OQ-04 decided as proposed; the `application.yml` change of OQ-03 is approved. |
| 1.0 | 2026-12-15 | Implemented and verified (§17). No deviations. |

### How to read this document
Status labels: **[Implemented]**, **[Verified]**, **[Limitation]**, **[Proposed]** (see `.claude/rules/sdd-workflow.md`). Since v1.0 everything in §1–§16 is implemented as designed, with refinement RF-1 (§17.1); evidence is in §17.3. Template sections that do not apply are marked *Not applicable*.

---

## 1. Objective and scope

### 1.1 Objective
A short GitHub outage or network blip should not fail a tool call. `GitHubApiClient` retries a request a small, configured number of times when the failure is likely temporary, waits a little longer each time, and then fails with the **same message as today**. Separately, the rate-limit message reads `Retry-After` correctly and never copies the raw header into the error text.

### 1.2 In scope
| ID | Item |
|---|---|
| S1 | Retry in `GitHubApiClient.getResponse` (and so `get`): only for HTTP **502, 503, 504** and **connection failures** (OQ-01, OQ-02) |
| S2 | Exponential backoff with jitter: first wait from `retry-backoff`, doubled each time, capped at 4 × `retry-backoff` |
| S3 | Two new settings, validated at startup: `github.api.max-attempts` (default 3, allowed 1–5; 1 turns retry off) and `github.api.retry-backoff` (default `500ms`, allowed 0–5 s) (OQ-03) |
| S4 | `Retry-After` parsed as delta-seconds or an HTTP date; anything else falls back to the default wait text; the raw value is never copied into a message (ARCH-24) |
| S5 | Baseline tests that pin today's client behaviour for every status that must **not** change, written before any change |

### 1.3 Out of scope
- Retrying 401, 403, 404, 429 or any rate limit. Rate limits are reported to the client, as today (ARCH-21 recommendation).
- Retrying HTTP 500 (OQ-01).
- Retrying read timeouts (OQ-02).
- Logging retries: no logger without an approved design (coding-standards §6, ARCH-22).
- ETag / conditional requests, redirects, 2xx other than 200 (ARCH-14, L10).
- Changes to the error type or messages (ARCH-09).

### 1.4 Relationship to existing decisions
- **ARCH-21** (no retry): resolved by S1–S3.
- **ARCH-24** (`Retry-After` assumed seconds): resolved by S4.
- **ARCH-02** says clients cannot safely retry tools marked destructive. Server-side retry of GitHub **GETs** is safe regardless: every request this server sends is a read.
- **coding-standards §5** "GitHub HTTP errors go through the existing status mapping. Do not add a second mapping": the retry decision reads the status before the existing mapping; the mapping itself is unchanged.

## 2. Current implementation and limitations

### 2.1 Behaviour before this feature
`GitHubApiClient.getResponse` (`github/GitHubApiClient.java` lines 33–98) sends exactly one request. 200 returns; 401, 403/429, 404 and every other status throw at once; any `IOException`, including timeouts, becomes "Unable to communicate with GitHub API."

`createRateLimitException` (line 140) builds `"Retry after " + retryAfter + " seconds."` from the raw header text.

### 2.2 Limitations this feature addresses
ARCH-21, ARCH-24.

### 2.3 Limitations this feature does not address
ARCH-09 (generic exception type), ARCH-14 (redirects, 2xx), ARCH-22 (no logging), and the quirk that any non-blank `Retry-After` on a 403 is treated as a rate limit (`isRateLimitExceeded`, line 116).

## 3. Functional requirements
| ID | Requirement | Source |
|---|---|---|
| FR-01 | A 502, 503 or 504 followed by a 200 returns the 200 result | Issue AC 1 |
| FR-02 | A connection failure (`java.net.ConnectException`, `java.net.http.HttpConnectTimeoutException`) followed by a 200 returns the 200 result | Issue scope |
| FR-03 | After `max-attempts` attempts the call fails with the message it has today for the last failure ("GitHub API request failed. HTTP status: 503", "Unable to communicate with GitHub API.") | Issue AC 2 |
| FR-04 | 200, 401, 403, 404, 429 and 500, and read timeouts, are sent exactly once | Issue AC 3, OQ-01, OQ-02 |
| FR-05 | Waits between attempts: attempt *n* (n ≥ 1) waits a random time between 50 % and 100 % of `min(retry-backoff × 2^(n−1), 4 × retry-backoff)` | S2 |
| FR-06 | `Retry-After` of non-negative whole seconds gives "Retry after N seconds." (unchanged text) | ARCH-24 |
| FR-07 | `Retry-After` as an HTTP date (RFC 1123) gives "Retry after <ISO-8601 instant> UTC.", the same form as the `X-RateLimit-Reset` message | ARCH-24 |
| FR-08 | Any other `Retry-After` value gives "Wait at least 60 seconds before retrying." and never appears in the message | Issue AC 4 |
| FR-09 | `max-attempts` outside 1–5 or `retry-backoff` negative or above 5 s stops startup with a fixed message | S3, coding-standards §6 |
| FR-10 | An interrupt during a wait stops retrying and fails with "GitHub API request interrupted.", keeping the interrupt flag | Today's interrupt handling |

## 4. Non-functional requirements
| ID | Category | Requirement | How it is measured |
|---|---|---|---|
| NFR-01 | Latency | With defaults, the extra waiting is at most 0.5 + 1 = 1.5 s per call; connection attempts add at most 2 × `connect-timeout` | Calculation, T-RETRY-05 |
| NFR-02 | Compatibility | Signatures of `get`, `getResponse` and the constructor unchanged; messages unchanged except FR-07/FR-08 | Baseline tests, existing client tests unchanged |
| NFR-03 | Security | The token never appears in a message; the raw `Retry-After` value never appears in a message | T-SEC tests |
| NFR-04 | Dependencies | No new dependency (no Spring Retry, no Resilience4j) | `pom.xml` diff |
| NFR-05 | Test speed | Tests run with `retry-backoff` of a few milliseconds; no test waits a real second | Test code review |

## 5. MCP tool contracts
*Not applicable.* No tool changes; `ToolSnapshotTest` must keep passing.

## 6. GitHub API integration

### 6.1 Retry decision
| Outcome of one attempt | Retried? | Final error if attempts run out |
|---|---|---|
| 200 | — (returned) | — |
| 401, 403, 404, 429, rate limit | **No** | Unchanged |
| 500 | **No** (OQ-01) | Unchanged |
| 502, 503, 504 | **Yes** | "GitHub API request failed. HTTP status: <last status>" |
| other 4xx/5xx | **No** | Unchanged |
| `ConnectException`, `HttpConnectTimeoutException` | **Yes** | "Unable to communicate with GitHub API." |
| `HttpTimeoutException` (read timeout) and other `IOException` | **No** (OQ-02) | "Unable to communicate with GitHub API." |
| `InterruptedException` (send or wait) | **No** | "GitHub API request interrupted." |

A `Retry-After` header on a 502–504 does not change the wait (OQ-04).

### 6.2 `Retry-After` parsing (rate-limit message only)
1. Blank → existing branches (`X-RateLimit-Reset`, then the 60-second default), unchanged.
2. Matches `^\d{1,9}$` → "Retry after N seconds." (N without leading zeros).
3. Parses with `DateTimeFormatter.RFC_1123_DATE_TIME` → "Retry after <instant> UTC."
4. Otherwise → "Wait at least 60 seconds before retrying."

## 7. Pagination
*Not applicable.*

## 8. Validation
| Setting | Rule | Message |
|---|---|---|
| `github.api.max-attempts` | 1 ≤ value ≤ 5 | "must be between 1 and 5" |
| `github.api.retry-backoff` | set, 0 ≤ value ≤ 5 s | "must be set", "must be between 0 and 5 seconds" |

## 9. Error handling
Messages are unchanged apart from §6.2 steps 3–4. Retries are invisible to the client: it sees either the result or the final error.

## 10. Security
- Only GET requests exist; retrying them changes nothing on GitHub.
- The `Retry-After` value is never echoed (FR-08), so a hostile proxy cannot inject text into the message.
- No token in messages (existing T-SEC tests stay).

## 11. Technical component impact

### 11.1 Changed classes
| Class | Change |
|---|---|
| `github.GitHubApiClient` | `getResponse` wraps the existing single-attempt code in a bounded loop; new private methods `isRetryable(status)`, `isRetryable(IOException)`, `backoff(attempt)`, `retryAfterText(value)`. Constructor and public methods unchanged. |
| `github.GitHubProperties` | Two new fields with getters, setters, defaults and Bean Validation (`maxAttempts`, `retryBackoff`) |
| `application.yml` | `max-attempts: 3`, `retry-backoff: 500ms` under `github.api` (approval needed: coding-standards §1) |

### 11.2 Sequence (one call, transient 503)
```mermaid
sequenceDiagram
    participant T as Tool
    participant A as GitHubApiClient
    participant G as GitHub
    T->>A: getResponse(endpoint)
    A->>G: GET (attempt 1)
    G-->>A: 503
    A->>A: wait 250–500 ms
    A->>G: GET (attempt 2)
    G-->>A: 200
    A-->>T: GitHubResponse
```

### 11.3 How waiting is done
`Thread.sleep` on the calling thread. Jitter from `ThreadLocalRandom`. Tests set `retry-backoff` to 1–5 ms on a hand-built `GitHubProperties`, as the existing client tests already build it, so no test hook or second constructor is needed.

## 12. Dependencies and regression risks
| Risk | Mitigation |
|---|---|
| A status that should fail at once is now retried (or the reverse) | Baseline test written first: one request each for 200, 401, 403, 404, 429, 500 (T-BASE-01) |
| Messages change | Baseline: exact messages for every status (T-BASE-02); existing `GitHubApiClientMockTest` and `GitHubApiClientResponseTest` unchanged |
| Tool calls become slow | Defaults bounded (NFR-01); read timeouts not retried |
| A Spring context test now needs the new settings | Field defaults in `GitHubProperties`, plus `application.yml` |
| Shared code change affects all four tools | `regression-impact-analysis` in step 0; `ToolSnapshotTest`, tool tests unchanged |

## 13. Requirements traceability
See [Traceability](traceability.md).

## 14. Test strategy
All HTTP tests use a JDK `HttpServer` stub that returns a scripted sequence of statuses and counts requests.

| ID | Test | Covers |
|---|---|---|
| T-BASE-01 | 200, 401, 403, 404, 429, 500 each make exactly one request (written before the change) | FR-04 |
| T-BASE-02 | Exact messages for 401, 403, 404, 429, 500, numeric `Retry-After`, `X-RateLimit-Reset`, default wait (written before the change) | NFR-02, FR-06 |
| T-RETRY-01 | 502, 503, 504 then 200 → result returned, 2 requests | FR-01 |
| T-RETRY-02 | 503 on every attempt → 3 requests, message "… HTTP status: 503"; with `max-attempts` 1 → 1 request | FR-03 |
| T-RETRY-03 | Connection refused (closed port) → `max-attempts` attempts, "Unable to communicate with GitHub API." | FR-02, FR-03 |
| T-RETRY-04 | Read timeout (stub delays longer than `read-timeout`) → 1 request | FR-04 |
| T-RETRY-05 | Wait bounds: measured total wait with a known `retry-backoff` lies within FR-05 limits | FR-05, NFR-01 |
| T-RETRY-06 | Interrupt during a wait → "GitHub API request interrupted.", interrupt flag set, no further request | FR-10 |
| T-RA-01 | `Retry-After: 30` → "Retry after 30 seconds." | FR-06 |
| T-RA-02 | `Retry-After` as RFC 1123 date → "Retry after 2026-12-15T10:00:00Z UTC." | FR-07 |
| T-RA-03 | `Retry-After: soon`, `-5`, `1.5`, an injected text → default message; the raw value absent | FR-08, NFR-03 |
| T-CFG-01 | `max-attempts` 0, 6 and `retry-backoff` -1ms, 6s fail startup with the fixed message; defaults bind | FR-09 |
| T-REG-01 | Full suite after every step, CI | NFR-02 |

## 15. Acceptance criteria
| ID | Criterion | Verified by |
|---|---|---|
| AC-01 | A transient 502 followed by 200 returns the result | T-RETRY-01 |
| AC-02 | Retries stop after the configured maximum, with the existing error message | T-RETRY-02, T-RETRY-03 |
| AC-03 | 401, 403 and 404 are never retried | T-BASE-01 |
| AC-04 | A malformed `Retry-After` falls back to the default wait | T-RA-03 |
| AC-05 | Existing tests and tool contracts unchanged; full suite and CI green | T-REG-01, `ToolSnapshotTest` |

## 16. Open questions and assumptions

### 16.1 Open questions
| ID | Question | Proposed answer | Decision (date) |
|---|---|---|---|
| OQ-01 | Which 5xx statuses are retried? The issue says "5xx". | **502, 503, 504 only.** They mean "temporarily unavailable" (gateway, overload). A 500 is usually a real server error that repeats; retrying it only delays the error. | As proposed (owner, 2026-12-15) |
| OQ-02 | Retry read timeouts? A request that already waited `read-timeout` (20 s) would wait up to 40 s more. | **No.** Retry only connection failures (refused, connect timeout); a read timeout fails at once as today. Keeps the worst case near today's. | As proposed (owner, 2026-12-15) |
| OQ-03 | New settings: names, defaults and limits. Requires an `application.yml` change (approval needed). | **`github.api.max-attempts: 3`** (1–5) and **`github.api.retry-backoff: 500ms`** (0–5 s), flat names beside the timeouts. | As proposed (owner, 2026-12-15) |
| OQ-04 | Honour `Retry-After` on a 503 when choosing the wait? | **No.** Use the backoff only; a long `Retry-After` would block the tool call. | As proposed (owner, 2026-12-15) |

### 16.2 Assumptions
| ID | Assumption | Checked in |
|---|---|---|
| AS-01 | The JDK `HttpClient` reports a refused connection as `java.net.ConnectException` and a connect timeout as `HttpConnectTimeoutException`, and a read timeout as `HttpTimeoutException` (not a subclass of the connect one) | Plan step 0 (probe) |
| AS-02 | No existing test relies on a 502/503/504 being sent once | Plan step 0 (`grep`) |
| AS-03 | `RFC_1123_DATE_TIME` parses the date forms GitHub and common proxies send (`Wed, 21 Oct 2026 07:28:00 GMT`) | Plan step 0 |

## 17. Implementation record

### 17.1 Plan step 0 findings (2026-12-15)
| Check | Result |
|---|---|
| AS-01 | **Confirmed, with one detail.** JDK 21 probe: refused connection → `java.net.ConnectException`; connect timeout (unroutable address) → `java.net.http.HttpConnectTimeoutException`; read timeout → `java.net.http.HttpTimeoutException`. `HttpConnectTimeoutException` **is a subclass** of `HttpTimeoutException`, so the retry check must test for the connect timeout before treating a timeout as a read timeout (RF-1). |
| AS-02 | **Confirmed.** No test under `src/test` uses status 502, 503 or 504. Existing tests use 500, which stays not retried (OQ-01), so they keep sending one request. |
| AS-03 | **Confirmed.** `RFC_1123_DATE_TIME` parses `Wed, 21 Oct 2026 07:28:00 GMT`. The obsolete RFC 850 form (`Tuesday, 15-Dec-26 10:00:00 GMT`) does not parse and falls back to the default wait text, which FR-08 allows. |

**Refinement RF-1:** the exception check is `ConnectException` or `HttpConnectTimeoutException` → retry; any other `IOException`, including `HttpTimeoutException` → no retry. Within the approved design.

**Regression impact** (`regression-impact-analysis`): **safe with the listed actions.**

| Element | Kind | Affected tools | Covered by |
|---|---|---|---|
| `GitHubApiClient.getResponse` retry loop | Shared | All four | T-BASE-01/02 (step 1, before the change); `GitHubApiClientMockTest`, `GitHubApiClientResponseTest` unchanged; tool tests mock the client and are unaffected |
| `createRateLimitException` text | Shared | All four, rate-limit errors only | T-BASE-02 pins the numeric-seconds text; existing tests check "Retry after 30/60 seconds" |
| `GitHubProperties` new fields, `application.yml` | Shared configuration | Startup | T-CFG-01; TASK-004 `GitHubPropertiesValidationTest` unchanged; field defaults keep hand-built properties in tests working |
| Tool contract | — | None | `ToolSnapshotTest` |

Risk to watch: existing client tests build `GitHubProperties` by hand and get the default `retry-backoff` of 500 ms; since they only use statuses that are not retried, they do not wait.

### 17.2 Deviations
None. Refinement RF-1 (connect-timeout check before the timeout check) is recorded in §17.1. The status mapping was moved unchanged into a private method `toResult`, and the request building into `send`; the mapping text is identical (diff ignoring indentation).

### 17.3 Verification evidence (2026-12-15)
| Test or check | Result |
|---|---|
| T-BASE-01, T-BASE-02 | 11 tests, written in step 1 against the unchanged client, pass unchanged after steps 3 and 4 |
| T-CFG-01 | 11 tests pass: defaults 3 / 500 ms; limits 1–5 and 0–5 s; fixed messages; token absent |
| T-RETRY-01 – 06 | 16 tests pass: 502/503/504 then 200 returns the result after 2 requests; 503 throughout makes exactly `max-attempts` requests (1, 3, 5) with the existing message; 503 then 404 or 429 is mapped, not retried; refused connection retried (two waits ≥ 300 ms) and ends with "Unable to communicate with GitHub API."; read timeout sent once; wait limits 250–500, 500–1000, 1000–2000, 1000–2000 ms for a 500 ms backoff; interrupt during a wait stops after 1 request and keeps the flag |
| T-RA-01 – 03 | 15 tests pass: seconds unchanged (`007` → 7), RFC 1123 dates as ISO instants, 8 malformed or hostile values give the default text and are never copied |
| T-REG-01 | Full suite without `GITHUB_TOKEN` after every step: 270, 281, 297, **312** tests, 0 failures, 1 skipped. Existing tests unchanged. CI on the pull request: 312, 0 failures, 1 skipped |
| Built JAR | Built in a separate clone. Same STDIO session as TASK-005 T-REG-03, synthetic token: all 4 tools and 6 invalid-input results **identical** to the TASK-005 JAR; 8 of 8 stdout lines JSON-RPC. With `--github.api.max-attempts=0`: exit 1, stdout empty, stderr `Property: github.api.maxAttempts … Reason: must be between 1 and 5`, token absent. No GitHub request. |
| Retry against GitHub | Not checked live: GitHub cannot be made to return a 503 on demand. Covered by the stub tests above. |

**Regression impact on the full diff:** safe. Production changes: `GitHubApiClient` (retry loop, `Retry-After` text), `GitHubProperties` (two validated settings), `application.yml` (two values). No change to tools, `pagination`, `repository`, `issue` or `pom.xml`. All four tools get the retry through the client; their contracts and validation are unchanged (`ToolSnapshotTest`, built-JAR comparison).
