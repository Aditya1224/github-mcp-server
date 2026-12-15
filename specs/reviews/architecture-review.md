# Architecture Review: GitHub MCP Server

| Item | Value |
|---|---|
| Project | `github-mcp-server` 0.0.1 |
| Review revision | 6 |
| Review date | 2026-12-16 (revision 1: 2026-12-13) |
| Companion document | [SDD.md](../architecture/SDD.md) |
| Reviewer role | `github-mcp-architect` agent |

This document is the only place where a finding's status is written (`.claude/rules/sdd-workflow.md` §9). Other documents name findings by ID.

---

## 0. Change log

| Revision | Date | Change |
|---|---|---|
| 1 | 2026-12-13 | First review: 20 findings (ARCH-01 to ARCH-20), runtime probe over STDIO. |
| 2 | 2026-12-15 | Re-verified against the source; 5 new findings (ARCH-21 to ARCH-25). |
| 3 | 2026-12-15 | Re-checked against TASK-002; statuses then updated by TASK-003 to TASK-008 as each story was merged. |
| 4 | 2026-12-15 | TASK-009: one current status per finding; resolved findings reduced to one row each (§4.2); the roadmap lists open work only; "Differences from SDD.md" removed (all rows were incorporated into SDD v1.1). Full earlier text is in git history. |
| 5 | 2026-12-15 | TASK-010: enterprise review of the SDD; 4 new findings (ARCH-26 to ARCH-29); roadmap rows for its [TBD] items. |
| 6 | 2026-12-16 | TASK-011: one ID per weakness. SDD limitations that duplicated findings were retired (SDD Appendix B.2); new finding ARCH-30 for the verified lost-replies defect; ARCH-10 now records the dot-only repository names; roadmap rows for the governance follow-ups. |
| 7 | 2026-12-16 | TASK-012: documents moved from `sdd/` to `specs/`; SDD section references renumbered to the System SDD v4.0; decisions now ADR-001 and ADR-002 (formerly AD-01, AD-02); new finding ARCH-31. |

### Status markers

| Marker | Meaning |
|---|---|
| **OPEN** | Still present |
| **PARTLY RESOLVED** | Fixed in part; the status line says what remains |
| **RESOLVED** | No longer present; listed in §4.2 with the story that resolved it |
| **PROPOSED** | Number reserved by a story (sdd-workflow §7.5) until the story writes the full finding |

---

## 1. Summary

The server is small, readable and layered by feature: tool classes → shared client and paging → configuration. The token is kept out of code, results and logs, inputs are checked before any network call, and every tool returns a compact, allow-listed result with read-only annotations and a description that states its scope and its untrusted fields.

The three serious MCP-level problems of revision 1 (log lines on stdout, tools advertised as destructive, silently truncated raw payloads) are resolved, as are 11 further findings (§4.2). What remains is smaller: error detail and redirects (ARCH-09, ARCH-14), duplicated input checks (ARCH-10), some test and build hygiene (ARCH-11, -12, -13, -16), unused capabilities (ARCH-18), diagnostics (ARCH-22) and the client abstraction (ARCH-15). Revision 5 added four contract and robustness gaps (ARCH-26 to ARCH-29). None needs a redesign.

### 1.1 Open findings by severity

| Severity | Count | IDs |
|---|---|---|
| Critical | 0 | — |
| High | 0 | — |
| Medium | 3 | ARCH-09, ARCH-10, ARCH-11 |
| Low | 10 | ARCH-12 to ARCH-16, ARCH-22, ARCH-26 to ARCH-28, ARCH-30 |
| Informational | 4 | ARCH-18, ARCH-20, ARCH-29, ARCH-31 |
| **Open total** | **17** | Resolved: 14 (§4.2) |

### 1.2 Open findings index

| ID | Title | Severity | Component | Priority | Status |
|---|---|---|---|---|---|
| ARCH-09 | Error contract loses GitHub detail and exposes Java internals | Medium | `GitHubApiClient`, framework | P2 | OPEN |
| ARCH-10 | Input validation duplicated, with different rules | Medium | `RepositoryTools` | P2 | OPEN |
| ARCH-11 | No tests for the tool layer or the MCP contract; client branches untested | Medium | `src/test` | P1 | PARTLY RESOLVED |
| ARCH-12 | Integration test tied to one GitHub account | Low | `GitHubApiClientIntegrationTest` | P3 | OPEN |
| ARCH-13 | Every build waits 30 s for the test JVM to exit | Low | `GitHubMcpServerApplicationTests` (named `GithubMcpServerApplicationTests` before TASK-005) | P3 | OPEN |
| ARCH-14 | Only HTTP 200 counts as success; redirects not followed | Low | `GitHubApiClient` | P3 | OPEN |
| ARCH-15 | Client class in `config` package, with no abstraction | Low | `config` package | P3 | PARTLY RESOLVED |
| ARCH-16 | Declared but unused dependencies | Low | `pom.xml` | P3 | OPEN |
| ARCH-18 | Server advertises capabilities it does not provide | Informational | MCP auto-configuration | P3 | OPEN |
| ARCH-20 | Synchronous, single-client design | Informational | Architecture | — | OPEN |
| ARCH-22 | No application-level logging or diagnostics | Low | All `src/main` classes | P2 | OPEN |
| ARCH-26 | No output schema or error codes in tool results | Low | MCP tools | P3 | OPEN |
| ARCH-27 | Response bodies read whole with no size cap; `get_issue` body unbounded | Low | `GitHubApiClient`, `get_issue` | P3 | OPEN |
| ARCH-28 | A call cancelled by the client keeps running | Low | Framework, `GitHubApiClient` | P3 | OPEN |
| ARCH-29 | No versioning or deprecation rule for tool changes | Informational | Tool contract | P3 | OPEN |
| ARCH-30 | Replies lost when several calls are in flight | Low | STDIO transport (mcp-core 2.0.0) | P3 | OPEN |
| ARCH-31 | SDD template compliance is enforced only by instructions | Informational | Documentation process | P3 | OPEN |

**Priority key.** P1: fix in the next iteration. P2: plan soon. P3: backlog.

---

## 2. Review method and evidence

| Revision | Method |
|---|---|
| 1 (2026-12-13) | Read the source; ran the test suite; runtime probe of the built JAR over STDIO (`initialize`, `tools/list`, three invalid `tools/call`), stdout and stderr captured separately, no request to GitHub; startup without `GITHUB_TOKEN`; measured `list_repositories` sizes (75 repositories of a large organisation: about 450 KB). |
| 2 (2026-12-15) | Read every source, test, build and configuration file and `sdd/`; re-checked line references; searched for loggers (none) and for token patterns in the workspace (none). No build or runtime probe. |
| 3 (2026-12-15) | Re-checked against the TASK-002 source and suite. Later statuses come from each story's verification (their `traceability.md` or implementation records). |
| 4 (2026-12-15) | Restructure only (TASK-009); no new evidence. |
| 5 (2026-12-15) | Enterprise review of `SDD.md` against the source and configuration (TASK-010); no runtime probe. |

Evidence inside a finding was recorded in the revision it names; line numbers refer to the code at that time.

---

## 3. Strengths (keep these)

| Area | Evidence |
|---|---|
| Layering, one-way dependencies | Packages by feature (`repository`, `issue`) using only the shared `github` and `pagination` packages; no cycles; checked on every build by `PackageDependencyTest` (TASK-005) |
| Constructor injection, immutable fields | `RepositoryTools`, `IssueTools`, `GitHubApiClient` |
| One reused `HttpClient` with timeouts | `GitHubApiClient`: connect timeout on the client, read timeout per request |
| Token kept out of code, results and logs | `application.yml` `token: ${GITHUB_TOKEN:}`, validated at startup; tests assert the token is absent from results and errors |
| Inputs checked before any I/O | Regex, allow-list and range checks in every tool; they also block path and query injection into the URL |
| Careful rate-limit handling | Primary limit, secondary limit and 429, each with a retry hint; never retried automatically |
| Correct interrupt handling | `GitHubApiClient` restores the interrupt flag |
| Realistic HTTP tests without a mocking library | JDK `HttpServer` stubs on a random port |
| STDIO-aware | `web-application-type: none`, `banner-mode: off`, console logs on stderr, tested by `StdioProtocolChannelTest` |
| Framework schema validation works | A wrong argument type or a missing required argument is rejected before the method runs (runtime, rev. 1) |

---

## 4. Findings

### 4.1 Open findings

### ARCH-09: Error contract loses GitHub detail and exposes Java internals

**Status: OPEN.** Unchanged since revision 1.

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

**Status: OPEN.** The owner and repository checks are still written out per tool (`RepositoryTools`, `IssueTools`); TASK-007 and TASK-008 kept them unchanged on purpose. The repository regex `[A-Za-z0-9._-]{1,100}` also accepts names made only of dots (`.`, `..`), giving paths such as `/repos/o/..` (pinned by `RepositoryToolsBaselineTest`; the GitHub response was not tested).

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

**Status: PARTLY RESOLVED.** Tool-layer tests exist for all four tools (TASK-002, TASK-007, TASK-008), the published contract is pinned (`ToolContractTest`, `IssueToolContractTest`, `ToolSnapshotTest`), stdout purity is tested by a process test (`StdioProtocolChannelTest`, TASK-004), and the client branches for timeouts, interrupts, retries and `Retry-After` are tested (TASK-006). Remaining: no coverage tool (JaCoCo needs approval), and the duplicate 403 test in `GitHubApiClientMockTest` (item 4 below) is still present.

| Field | Detail |
|---|---|
| Severity | **Medium** |
| Affected component | `src/test` |
| Priority | P1 |

**Evidence**
- Tests exist only for `GitHubApiClient` (`GitHubApiClientMockTest`; `GitHubApiClientIntegrationTest`, a live test) and context loading (`GithubMcpServerApplicationTests`).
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

**Status: OPEN.** Unchanged since revision 1.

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

**Status: OPEN.** Unchanged since revision 1.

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

**Status: OPEN.** Unchanged since revision 1.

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

**Status: PARTLY RESOLVED.** The client, properties and response are in package `github` and the code is packaged by feature, checked by `PackageDependencyTest` (TASK-005). The interface part stays open: no second implementation or decorator is needed yet.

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

**Status: OPEN.** Lombok is still declared and unused; `spring-boot-starter-validation` is used since TASK-004.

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

### ARCH-18: Server advertises capabilities it does not provide

**Status: OPEN.** Unchanged since revision 1.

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

### ARCH-20: Synchronous, single-client design

**Status: OPEN** (accepted by design for local, single-client use). Related: ARCH-30.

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

### ARCH-22: No application-level logging or diagnostics

**Status: OPEN.** First reported in revision 2.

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

### ARCH-26: No output schema or error codes in tool results

**Status: OPEN.** First reported in revision 5. Low · MCP tools · P3.

**Evidence:** `outputSchema` is `null` for all four tools in `src/test/resources/contract/tools-list.json`; results are a JSON document in one `text` item; errors are text only (SDD §9.7). **Impact:** clients cannot validate results or tell error kinds apart except by matching message text. **Recommendation** *(source change: needs approval)*: check whether Spring AI 2.0.0 can publish output schemas and `structuredContent`; add a stable error code per condition together with ARCH-09.

### ARCH-27: Response bodies read whole with no size cap

**Status: OPEN.** First reported in revision 5. Low · `GitHubApiClient`, `get_issue` · P3.

**Evidence:** `GitHubApiClient` reads every body with `HttpResponse.BodyHandlers.ofString()`; `get_issue` passes `body` on whole (SDD §9.7, §12.2 F12). **Impact:** memory use and result size depend on GitHub's limits, not the server's; a long issue body fills model context. **Recommendation** *(source change: needs approval)*: a body-size cap in the client with a fixed error, and a decision on truncating `body`.

### ARCH-28: A call cancelled by the client keeps running

**Status: OPEN.** First reported in revision 5. Low · framework, `GitHubApiClient` · P3.

**Evidence:** No project code handles MCP cancellation; with retries a call can take up to about 90 s (SDD §10.4, §12.2 F14). **Impact:** after a client timeout the server keeps the request, and in `SYNC` mode it may delay the next call. **Recommendation:** find out how Spring AI 2.0.0 reports `notifications/cancelled` to tool code, and the MCP client's tool timeout; then decide on cancellation or a shorter retry budget.

### ARCH-29: No versioning or deprecation rule for tool changes

**Status: OPEN.** First reported in revision 5. Informational · tool contract · P3.

**Evidence:** The server always reports version `0.0.1`; TASK-002 changed `list_repositories` incompatibly without a version change (SDD §9.7). **Impact:** clients cannot tell when a tool contract changed. **Recommendation** *(process and configuration: needs approval)*: adopt the breaking and additive rules of SDD §9.7, a semantic version in `spring.ai.mcp.server.version`, and a deprecation period.

### ARCH-30: Replies lost when several calls are in flight

**Status: OPEN.** First reported in revision 6 (found during TASK-002). Low · STDIO transport · P3.

**Evidence:** **[Verified]** With several `tools/call` requests sent without waiting for each reply, only one reply arrived and the server logged `RuntimeException: Failed to enqueue message` (`StdioServerTransportProvider`, mcp-core 2.0.0); SDD §12.2 F13. **Impact:** a client that sends parallel tool calls may wait forever for the missing replies. Claude Code sends one call at a time, so the usual client is not affected. **Recommendation** *(investigation)*: find out whether the cause is the probe's client pattern, mcp-core 2.0.0 or configuration (SDD A12); fix it or document the one-call-at-a-time rule as a contract.

### ARCH-31: SDD template compliance is enforced only by instructions

**Status: OPEN.** First reported in revision 7 (TASK-012). Informational · Documentation process · P3.

**Evidence:** **[Implemented]** The templates are defined once, in `specs/standards/SDD-DOCUMENTATION-STANDARD.md`, and `.claude/rules/sdd-workflow.md` §11 makes Claude Code read and apply them. Nothing checks the result automatically: CI runs only `./mvnw -B test`. **Impact:** a Feature SDD with a missing or renamed mandatory heading, or a broken link, is found only by review. **Recommendation** *(CI, needs approval)*: a CI step that lists the headings of every `specs/features/TASK-NNN/design.md` from TASK-012 on and of `specs/architecture/SDD.md` against the templates, and checks relative links and anchors.

---

### 4.2 Resolved findings

One row per finding. The finding's full text, evidence and recommendation are in git history and in the resolving story's SDD.

| ID | Title | Severity | Resolved by |
|---|---|---|---|
| ARCH-01 | Log output is written to the STDIO protocol channel | High | [TASK-004](../features/TASK-004/design.md) |
| ARCH-02 | Read-only tools advertised as destructive | Medium | [TASK-002](../features/TASK-002/design.md), [TASK-007](../features/TASK-007/design.md), [TASK-008](../features/TASK-008/design.md) |
| ARCH-03 | List results silently cut off at 100 | High | [TASK-002](../features/TASK-002/design.md), [TASK-007](../features/TASK-007/design.md) |
| ARCH-04 | Raw, unbounded GitHub payloads returned to the model | High | [TASK-002](../features/TASK-002/design.md), [TASK-007](../features/TASK-007/design.md), [TASK-008](../features/TASK-008/design.md) |
| ARCH-05 | Untrusted GitHub content passed to the model unchanged (prompt injection) | Medium | [TASK-002](../features/TASK-002/design.md), [TASK-007](../features/TASK-007/design.md), [TASK-008](../features/TASK-008/design.md). Residual risk: SDD L14 (text is passed on unchanged by design) |
| ARCH-06 | Missing token not detected at startup | Medium | [TASK-004](../features/TASK-004/design.md) |
| ARCH-07 | Tool descriptions say "public"; behaviour does not match decision AD-01 | Medium | [TASK-002](../features/TASK-002/design.md), [TASK-007](../features/TASK-007/design.md), [TASK-008](../features/TASK-008/design.md) |
| ARCH-08 | `list_issues` returns pull requests as issues | Medium | [TASK-007](../features/TASK-007/design.md) |
| ARCH-17 | Locale-sensitive `toLowerCase()` | Low | [TASK-007](../features/TASK-007/design.md) |
| ARCH-19 | Key code uncommitted; client registration not portable; local settings not ignored | Informational | TASK-001, [TASK-003](../features/TASK-003/design.md) |
| ARCH-21 | No retry or backoff for transient failures | Low | [TASK-006](../features/TASK-006/design.md) |
| ARCH-23 | Log file path depends on the launching process's working directory | Low | [TASK-004](../features/TASK-004/design.md) |
| ARCH-24 | `Retry-After` assumed to be in seconds | Informational | [TASK-006](../features/TASK-006/design.md) |
| ARCH-25 | Token sent to any configured base URL, including plain HTTP | Low | [TASK-004](../features/TASK-004/design.md) |

---

## 5. Quality attribute assessment (revision 4)

| Attribute | Rating | Rationale |
|---|---|---|
| Maintainability | Good | Small classes, packaged by feature. Reduced by duplicated validation (ARCH-10). |
| Reliability | Good | Error mapping, timeouts, startup checks and bounded retries of temporary failures. Redirects are not followed (ARCH-14). |
| Security | Good | Token validated and kept out of results; HTTPS base URL enforced; allow-listed results; untrusted fields named in every description. Third-party text still reaches the model unchanged (SDD L14). |
| Performance | Good | Compact results; one request per call. |
| Scalability | Adequate for scope | Single-client STDIO by design (ARCH-20). |
| Extensibility | Good | A new feature adds one package; shared paging and client. A shared validator would help (ARCH-10). |
| Testability | Good | Tool, contract, snapshot, client and process tests. No coverage tool (ARCH-11). |
| Observability | Fair | Logs off stdout with a stable location; no application-level logging (ARCH-22). |

---

## 6. Recommended roadmap

The only list of future work (`.claude/rules/sdd-workflow.md` §9). Every item needs approval before any change to source, configuration or `pom.xml`.

| Step | Items | Type of change | Effort |
|---|---|---|---|
| 1 | ARCH-10: one shared owner/repository validator, one owner regex, reject dot-only repository names; declare `list_issues` `state` as a schema enum | Source | S |
| 2 | ARCH-09, ARCH-14: GitHub error detail, any 2xx as success, follow redirects | Source | S |
| 3 | ARCH-22: request logging to stderr and the log file (needs an approved design) | Source | S |
| 4 | ARCH-11 remainder, ARCH-12, ARCH-13: coverage tool (needs `pom.xml` approval), duplicate 403 test, account-independent integration test, faster test JVM exit | Tests, build | S |
| 5 | ARCH-15 interface part, ARCH-16, ARCH-18: housekeeping | Source, `pom.xml`, configuration | S |
| 6 | ARCH-20: concurrent use and remote deployment, only if the scope changes | Architecture | L |
| 7 | ARCH-26, ARCH-29: output schemas, error codes (with ARCH-09), versioning and deprecation rule | Source, configuration, process | M |
| 8 | ARCH-27, ARCH-28: body-size cap, `get_issue` body decision, cancellation | Investigation, source | S |
| 9 | ARCH-30: find out whether the lost replies come from the client pattern, mcp-core 2.0.0 or configuration; fix or document | Investigation | S |
| 10 | ARCH-31: CI check of SDD headings, links and anchors | CI | S |

**Not tied to a finding** (kept here so the roadmap is the only list of future work):

| Item | Addresses | Type of change | Effort |
|---|---|---|---|
| Optional ETag / `If-None-Match` caching to save rate-limit quota | SDD L4 | Source | M |
| Mark untrusted fields in tool output, beyond the descriptions, and document the risk for client users | SDD L14 | Source, docs | M |
| New requirements-engineering tools: issue comments, labels, milestones, search, pull request details | Project purpose | New features | M each |
| Release and CI readiness (governance assessment 2026-12-15): CI also builds the JAR; release version and tags (GOV-09); secret scanning (GOV-10; dependency scanning is in the next row); automated documentation checks for links, stale state and IDs (GOV-11); PR template with the gate-B checklist (GOV-12) | Governance | CI, process | M |
| Process tooling (governance assessment): slim the `github-mcp-architect` agent and merge the `sdd-architecture-review` skill into it (G7); feature overviews link to this roadmap instead of listing open items (CX-07); optional `SessionStart` hook running the `CLAUDE.md` checks (G9) | Governance | `.claude/`, docs | S |
| Enterprise operations (SDD [TBD] items): per-session call budget (SDD §10.4), token rotation and leak runbook (§11.1.2), proxy and custom CA support (§11.1.2), data-classification policy for AI access (§11.4), dependency scanning and SBOM in CI (§4.2) | SDD §11.1.2, §11.4, §10.4, §4.2 | Process, source, CI | M |

---

## 7. Assumptions and open questions

| # | Item | Type |
|---|---|---|
| Q1 | The effect of `spring.ai.mcp.server.stdio=false` in tests (ARCH-13) needs checking against the framework. | Open |
| Q6 | Severity ratings assume local, single-user use with Claude Code. They would rise for shared or remote deployment. | Assumption |
| Q7 | Whether Spring Boot 4.1.2 binds `GITHUB_API_BASE_URL` to `github.api.base-url` through relaxed binding follows standard Spring Boot behaviour but was not tested in this project. | Assumption |
