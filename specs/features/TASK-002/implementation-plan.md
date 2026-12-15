# Implementation Plan: TASK-002, Enhance `list_repositories`

| Item | Value |
|---|---|
| Feature SDD | [SDD.md](design.md) (version 1.0, implemented) |
| Parent documents | [SDD.md](../../architecture/SDD.md) v1.3 · [Architecture review](../../reviews/architecture-review.md) rev. 3 |
| Plan version | 0.3 |
| Document date | 2026-12-15 |
| Status | **Steps 0–8 done** (2026-12-15); every step was approved by the project owner before it started. Committed as `9e1bc78` (rule R-6); not yet merged into `develop`. Results: feature SDD §17. |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft: steps 0–8 |
| 0.2 | 2026-12-15 | Added **step 1A** (baseline regression tests for `list_issues`, `get_repository`, `get_issue`) before step 2. Added the mandatory **change report** after every step. Added the rule to preserve local changes. Step 1 and step 5: `RepositoryMapper` is created inside `RepositoryTools`, so the `RepositoryTools(GitHubApiClient)` constructor, which the baseline tests use, stays unchanged. |
| 0.3 | 2026-12-15 | Record of execution. Maximum page size changed from 100 to **35** during step 4 by the project owner (feature SDD §17.1, D-01); steps 3 and 4 updated. Step 7: T-CON-01 automated through `McpSyncServer.listTools()`. Step 6 lesson added (do not package while the MCP server runs). |

**Numbering.** The new step is called 1A so that steps 0–8 keep the numbers the feature SDD refers to (for example "plan step 0", "plan step 7").

---

## Rules for every step

### R-1. Build stays green
`./mvnw test` passes at the end of every step, before the next step starts.

### R-2. Existing tests are not modified
- The tests that existed before TASK-002 are **not modified, renamed, moved or deleted**: `GithubMcpServerApplicationTests`, `GitHubApiClientMockTest` (9 tests), `GitHubApiClientIntegrationTest`.
- The baseline tests added in step 1A are treated the same way from the moment step 1A is finished. A later step that makes a baseline test fail has changed behaviour it was not allowed to change, and must be fixed in production code, not in the test.

### R-3. Scope of production changes
- No change to `pom.xml` or `application.yml` unless OQ-06 or OQ-07 is approved with a change.
- No logging and no `System.out` in `src/main` (ARCH-01 is not fixed yet).
- `getRepository`, `listIssues` and `getIssue` in `RepositoryTools` are not touched by any step.
- The `RepositoryTools(GitHubApiClient)` constructor keeps its signature (needed by the baseline tests, step 1A).

### R-4. Preserve existing local changes
- Before a step starts, record the working-tree state: `git status --short --untracked-files=all` and `git diff --stat`.
- Never run `git stash`, `git reset`, `git checkout -- <file>`, `git restore`, `git clean` or any other command that discards or hides local changes.
- Never edit, overwrite or delete a file that the step does not list, including the untracked `sdd/features/` placeholders.
- If a file outside the step's list shows up as changed, **stop** and report it before doing anything else.

### R-5. Mandatory change report after every step
At the end of each step, before asking for approval to continue, report:

1. **Files changed**, from comparing the state recorded under R-4 with `git status --short --untracked-files=all` and `git diff --stat` after the step:

   | Change | Path | Expected in this step? |
   |---|---|---|
   | Created | … | Yes / **No** |
   | Modified | … | Yes / **No** |
   | Deleted | … | Yes / **No** |

   Every created, modified and deleted file is listed, including test resources and documentation. "None" is written explicitly when a category is empty. Build output under `target/` is excluded (git-ignored).
2. **Any unexpected file** (a "No" in the last column), with the reason, or a statement that there are none.
3. **Test results:** tests run, failures, errors and skipped, per test class, from `target/surefire-reports`.
4. **Confirmation** that the pre-existing tests and, from step 1A on, the baseline tests are unchanged: `git diff --stat` shows no change under their paths.

### R-6. Commits
One commit per step, on the feature branch, only when the developer asks for it.

---

## Step overview
| Step | Stage (review roadmap) | Title | Effort | Depends on |
|---|---|---|---|---|
| 0 | — | Pre-implementation checks and branch | XS | Approval of SDD §16.1 |
| 1 | Response shaping (roadmap 6) | `RepositorySummary` and `RepositoryMapper` | S | 0 |
| **1A** | **Regression safety (ARCH-11)** | **Baseline tests for `list_issues`, `get_repository`, `get_issue`** | **S** | **0** |
| 2 | Pagination (roadmap 7) | `GitHubResponse` and `GitHubApiClient.getResponse` (shared) | S | 0, **1A** |
| 3 | Pagination (roadmap 7) | `PageRequest`, `PageInfo`, `LinkHeader` | S | 0 |
| 4 | Pagination (roadmap 7) | `RepositoryPage` envelope and JSON output | XS | 1, 3 |
| 5 | Endpoint and description (roadmap 8) | `RepositoryVisibility` and the new `listRepositories` | S | **1A**, 2, 3, 4 |
| 6 | Annotations (ARCH-02) | Tool annotations and title for `list_repositories` | XS | 5; **only if OQ-04 is approved** |
| 7 | Verification | Contract check, full regression, live verification | S | 5 (6) |
| 8 | Documentation | README, parent SDD and diagrams | S | 7; **separate approval** |

Steps 1, 1A and 3 are independent of each other. Step 1A must be finished before step 2, because step 2 is the first change to code that the three other tools use. It may be done before step 1.

**Why `listRepositories` changes only once (step 5).** The review's order is response shaping → pagination → endpoint. The building blocks follow that order. Wiring each stage into the tool as it is finished would publish three different tool contracts in a row. Building first and switching once publishes a single new contract.

---

## Step 0: Pre-implementation checks and branch

**Goal:** confirm the facts the design depends on, before any code is written. No source changes.

| Check | How | Answers |
|---|---|---|
| 0.1 GitHub `/user/repos` parameters: `visibility`, `affiliation`, `sort`, `direction`, `per_page` (max 100, default 30), `page`; 422 when `type` is combined with `visibility` or `affiliation` | Current GitHub REST reference, "List repositories for the authenticated user" | AS-01 |
| 0.2 Jackson 3 on the compile classpath | `./mvnw dependency:tree -Dincludes=tools.jackson.core` | AS-04, OQ-06 |
| 0.3 How Spring AI 2.0.0 handles an unknown argument (`owner`) and absent optional `Integer` parameters | Throw-away probe: start the current JAR over STDIO and call `list_repositories` with an extra argument; record the result. No source change. | OQ-03, AS-05 |
| 0.4 How to read registered tool definitions in a test | Look for a Spring AI bean that exposes the tool specifications, or fall back to a scripted STDIO probe | Feature SDD §14.4, step 7 |
| 0.5 Branch | Create `feature/task002-list-repositories` from the base agreed in OQ-08 | OQ-08 |

**Affected files:** none. Probe scripts, if any, go in the session scratchpad, not in the repository.
**Tests:** none.
**Change report (R-5):** expected "none" in all three categories.
**Done when:** every check has a recorded result, and any failed assumption has been resolved with the developer.

---

## Step 1: Response shaping: `RepositorySummary` and `RepositoryMapper`

**Goal:** turn GitHub's repository JSON into compact records (FR-06, ARCH-04). Not wired into any tool yet.

**Affected files**
| File | Change |
|---|---|
| `src/main/java/com/aditya/github/mcp/repository/RepositorySummary.java` | New record with the 8 fields of SDD §6.2 |
| `src/main/java/com/aditya/github/mcp/repository/RepositoryMapper.java` | New **plain, stateless class** (not a Spring bean; see step 5). `List<RepositorySummary> toSummaries(String json)`: read the body as a JSON tree, require an array of objects, copy the allow-listed fields; missing or `null` → `null` (strings) or `0` (`openIssuesCount`). Invalid JSON, a non-array or a non-object element → `IllegalStateException("Unexpected response from GitHub API.")` without the body. |
| `src/test/resources/github/user-repos-page.json` | New fixture: a realistic `/user/repos` array of 2–3 repositories with all GitHub fields, including `owner`, `permissions` and `*_url` templates. Synthetic data only. |
| `src/test/java/com/aditya/github/mcp/repository/RepositoryMapperTest.java` | New |

**Tests:** T-MAP-01 (fields mapped), T-MAP-02 (null and missing fields), T-MAP-03 (unknown fields ignored, dropped fields absent), T-MAP-04 (invalid JSON, object instead of array, non-object element → fixed message, body not in message).
**Dependencies:** step 0.2 (JSON library confirmed).
**Change report (R-5):** expected created: the 4 files above. Modified: none. Deleted: none.
**Done when:** the mapper tests pass and nothing outside the `repository` package and the new test resource has changed.

---

## Step 1A: Baseline regression tests for `list_issues`, `get_repository`, `get_issue`

**Goal:** record the **current** behaviour of the three tools that TASK-002 must not change, as automated tests, before any shared code is touched. Today no test covers `RepositoryTools` (ARCH-11), so the "unchanged" claim in the feature SDD (AC-16) cannot be checked without them.

**Principles**
- **Test-only step.** No production file is created or modified. All tests pass against the code as it is at commit `3bd69ab`.
- Tests describe what the code does **today**, including known weaknesses, so that any change is visible. Where a test pins a known weakness, its name and a comment say so and name the finding (for example ARCH-10). Fixing that weakness later is a deliberate, reviewed change to the baseline, made in that later task, not in TASK-002.
- `list_repositories` is **not** baselined: step 5 replaces it on purpose, and its new behaviour is covered by the step 5 tests.

**Affected files**
| File | Change |
|---|---|
| `src/test/java/com/aditya/github/mcp/tools/RepositoryToolsBaselineTest.java` | New. JUnit 5 and Mockito (`spring-boot-starter-test` provides both; the inline mock maker loads at test time, as seen in the 2026-12-15 run). |

No other file. In particular, no change to `src/main`, to the existing tests, to `pom.xml` or to `application.yml`.

**Test design**
- `GitHubApiClient` is a Mockito mock. The tool is created with `new RepositoryTools(client)`, the constructor that exists today.
- Success cases stub `client.get(anyString())` to return a fixed string, for example `"{\"marker\":\"x\"}"`, then check:
  - the tool returns that exact string, unchanged (pass-through);
  - `client.get` was called **once** with the exact endpoint string;
  - there were no other interactions with the client (`verifyNoMoreInteractions`).
- Failure cases check the exception type, the exact message, and that the client was never called (`verifyNoInteractions`).
- Tests that depend on lower-casing run with the default locale forced to `Locale.ROOT` and restored afterwards, so the result does not depend on the machine.

**Test cases: `list_issues`**
| ID | Input (`owner`, `repo`, `state`) | Expected today |
|---|---|---|
| B-LI-01 | `o`, `r`, `null` | `get("/repos/o/r/issues?state=open&per_page=100")` |
| B-LI-02 | `o`, `r`, `"   "` (blank) | Same endpoint: blank state defaults to `open` |
| B-LI-03 | `o`, `r`, `"open"` / `"closed"` / `"all"` | `state=open` / `state=closed` / `state=all`, `per_page=100` |
| B-LI-04 | `o`, `r`, `" CLOSED "` | `state=closed` (trimmed and lower-cased) |
| B-LI-05 | `o`, `r`, `"merged"` | `IllegalArgumentException`: `State must be open, closed, or all`; no client call |
| B-LI-06 | `" o "`, `" r "`, `null` | `get("/repos/o/r/issues?state=open&per_page=100")` (owner and repo trimmed) |
| B-LI-07 | `null` / `""` / `"  "` as owner, or as repo | `IllegalArgumentException`: `Owner and repository name are required`; no client call |
| B-LI-08 | owner `a/b`, owner of 40 characters, repo `r?x`, repo `r/x`, repo of 101 characters | `IllegalArgumentException`: `Invalid owner or repository name`; no client call |
| B-LI-09 | owner of 39 characters; repo of 100 characters; repo `my.repo_name-1` | Accepted; endpoint contains the values unchanged |
| B-LI-10 | owner `-bad-` | **Accepted** (pins the lenient owner rule `[A-Za-z0-9-]{1,39}`, ARCH-10) |
| B-LI-11 | owner `a/b`, state `merged` | Owner/repo error, not the state error (owner and repo are checked first) |
| B-LI-12 | valid input; client throws `IllegalStateException("GitHub API rate limit exceeded. …")` | The same exception instance propagates unchanged |

**Test cases: `get_repository`**
| ID | Input (`owner`, `repo`) | Expected today |
|---|---|---|
| B-GR-01 | `o`, `r` | `get("/repos/o/r")`; return value passed through |
| B-GR-02 | `" o "`, `" r "` | `get("/repos/o/r")` |
| B-GR-03 | `null` / `""` / `"  "` as owner, or as repo | `IllegalArgumentException`: `Owner and repository name are required`; no client call |
| B-GR-04 | owner `a/b`, owner of 40 characters, repo `r?x`, repo `../x`, repo of 101 characters | `IllegalArgumentException`: `Invalid owner or repository name`; no client call |
| B-GR-05 | owner of 39 characters; repo of 100 characters; repo `my.repo_name-1` | Accepted |
| B-GR-06 | owner `-bad-` | **Accepted** (pins ARCH-10) |
| B-GR-07 | client throws `IllegalArgumentException("GitHub resource not found.")` | Same exception propagates unchanged |
| B-GR-08 | repo `..` | **Accepted**: `get("/repos/o/..")`. The repo regex `[A-Za-z0-9._-]{1,100}` allows a name made only of dots. Pins current behaviour; see the note below the `get_issue` table. |

**Test cases: `get_issue`**
| ID | Input (`owner`, `repo`, `issueNumber`) | Expected today |
|---|---|---|
| B-GI-01 | `o`, `r`, `7` | `get("/repos/o/r/issues/7")`; return value passed through |
| B-GI-02 | `o`, `r`, `1` and `Integer.MAX_VALUE` | Accepted; number appears unchanged in the endpoint |
| B-GI-03 | `o`, `r`, `0` and `-1` | `IllegalArgumentException`: `Issue number must be positive`; no client call |
| B-GI-04 | `" o "`, `" r "`, `7` | `get("/repos/o/r/issues/7")` |
| B-GI-05 | `null` / `""` / `"  "` as owner, or as repo | `IllegalArgumentException`: `Owner and repository name are required`; no client call |
| B-GI-06 | owner `a/b`, repo `r?x`, owner of 40 characters, repo of 101 characters | `IllegalArgumentException`: `Invalid owner or repository name`; no client call |
| B-GI-07 | owner `-bad-` | **Accepted** (pins ARCH-10) |
| B-GI-08 | owner `a/b`, `issueNumber` `0` | Owner/repo error, not the issue-number error (checked first) |
| B-GI-09 | client throws `IllegalStateException("GitHub authentication failed. Check your token.")` | Same exception propagates unchanged |

**Observation found while designing B-GR-08 (not in SDD.md or the review).** The repository-name rule used by `get_repository`, `list_issues` and `get_issue` accepts `.` and `..`, which produce paths such as `/repos/o/..` and `/repos/o/../issues`. The JDK client sends the path without normalising it, and GitHub is expected to answer 404, so the practical risk is low. It weakens the "no path traversal" statement in SDD §10.3 item 5 and should be handled in the shared-validator follow-up (ARCH-10), for example by rejecting names made only of dots. TASK-002 does not change it.

**Deliberately not covered here**
| Behaviour | Why not |
|---|---|
| Lower-casing under a Turkish default locale (ARCH-17) | It is a known defect. Pinning it would make the follow-up fix look like a regression. B-LI-04 runs under `Locale.ROOT` instead. |
| Framework schema checks (missing arguments, wrong types) | Framework behaviour, not `RepositoryTools`; covered by the contract check in step 7 |
| HTTP status mapping | Already covered by `GitHubApiClientMockTest` (9 tests) |

**Dependencies:** step 0 (branch).
**Change report (R-5):** expected created: `RepositoryToolsBaselineTest.java`. Modified: none. Deleted: none. Any change under `src/main` is unexpected and stops the step.
**Done when:**
- all B-* tests pass against unchanged production code;
- `git diff --stat` shows no change under `src/main` and none to the existing test files;
- the total test count is the previous 11 plus the new baseline tests, with 0 failures.

---

## Step 2: Pagination: `GitHubResponse` and `GitHubApiClient.getResponse` (shared change)

**Goal:** make response headers available, without changing `get()` for the other tools (SDD §7.4, ARCH-03).

**Affected files**
| File | Change |
|---|---|
| `src/main/java/com/aditya/github/mcp/config/GitHubResponse.java` | New record `GitHubResponse(int statusCode, String body, java.net.http.HttpHeaders headers)` |
| `src/main/java/com/aditya/github/mcp/config/GitHubApiClient.java` | Move the body of `get()` into a new public `GitHubResponse getResponse(String endpoint)`, which returns `new GitHubResponse(200, response.body(), response.headers())` on HTTP 200. `get()` becomes `return getResponse(endpoint).body();`. Status mapping, request headers, timeouts and rate-limit methods are moved, **not edited**. |
| `src/test/java/com/aditya/github/mcp/config/GitHubApiClientResponseTest.java` | New test class with its own stub server, so the existing `GitHubApiClientMockTest` stays unmodified |

**Tests**
- T-CLI-01: `getResponse` returns status, body and a `Link` header set by the stub.
- T-CLI-02: `getResponse` throws the same exception types and messages as `get` for 401, 403, 404, 429 and 500.
- T-CLI-03: `get(e)` equals `getResponse(e).body()`.
- T-CLI-04: the stub records request headers; `Authorization: Bearer test-token`, `Accept` and `X-GitHub-Api-Version` are sent.
- T-SEC-02 (client part): no exception message contains `test-token`.
- **Regression:** all 9 tests in `GitHubApiClientMockTest` and all step 1A baseline tests pass unchanged. The baseline tests also confirm that the three tools still call `get()`, not `getResponse()`.

**Dependencies:** step 1A (baseline in place).
**Risk:** this is the only change that touches code used by every tool (R5). Review the diff to confirm that the mapping logic moved without edits.
**Change report (R-5):** expected created: `GitHubResponse.java`, `GitHubApiClientResponseTest.java`. Modified: `GitHubApiClient.java`. Deleted: none.
**Done when:** all client tests, old and new, and all baseline tests pass, and the diff of `GitHubApiClient` contains only the method split.

---

## Step 3: Pagination: `PageRequest`, `PageInfo`, `LinkHeader`

**Goal:** generic, reusable pagination building blocks (SDD §8, NFR-08).

**Affected files**
| File | Change |
|---|---|
| `src/main/java/com/aditya/github/mcp/pagination/PageRequest.java` | New record `(int page, int perPage)`. Constants `DEFAULT_PAGE = 1`, `DEFAULT_PER_PAGE = 30`, `MAX_PER_PAGE = 35` (values per OQ-01, OQ-02, OQ-07; 100 in v0.2, changed to 35 in step 4, feature SDD D-01). `static PageRequest of(Integer page, Integer perPage)` applies defaults and throws `IllegalArgumentException` with the messages of SDD §9.1. |
| `src/main/java/com/aditya/github/mcp/pagination/PageInfo.java` | New record `(int page, int perPage, int itemCount, boolean hasNextPage)` |
| `src/main/java/com/aditya/github/mcp/pagination/LinkHeader.java` | New final utility class. `static boolean hasNext(HttpHeaders headers)` per SDD §8.4. Never throws; never returns a URL. |
| `src/test/java/com/aditya/github/mcp/pagination/PageRequestTest.java` | New |
| `src/test/java/com/aditya/github/mcp/pagination/LinkHeaderTest.java` | New |

**Tests:** T-PAGE-01..07, T-LINK-01..06 (SDD §14.1).
**Dependencies:** none.
**Constraint:** classes in `pagination` import only JDK types (AC-19).
**Change report (R-5):** expected created: the 5 files above. Modified: none. Deleted: none.
**Done when:** tests pass and `pagination` has no project imports.

---

## Step 4: Pagination: `RepositoryPage` envelope and JSON output

**Goal:** the result shape of SDD §6.1.

**Affected files**
| File | Change |
|---|---|
| `src/main/java/com/aditya/github/mcp/repository/RepositoryPage.java` | New record `(List<RepositorySummary> items, PageInfo pagination, Filter filter)` with nested record `Filter(String visibility, String affiliation)`. `items` is never `null` (empty list instead). |
| `src/main/java/com/aditya/github/mcp/repository/RepositoryMapper.java` | Add `String toJson(RepositoryPage page)`. Field order as in SDD §6.3; `null` values written as `null`. |
| `src/test/java/com/aditya/github/mcp/repository/RepositoryMapperTest.java` | Extend (created in step 1 of this task, so not a pre-existing test) |

**Tests:** T-MAP-05 (`MAX_PER_PAGE` items with maximum-length descriptions ≤ 100 KB, for plain, quote, CJK and control-character descriptions; at 100 items this failed, which led to the change to 35), T-MAP-06 (golden JSON for the §6.3 example, compared as parsed JSON, plus a check on field order).
**Dependencies:** steps 1 and 3.
**Change report (R-5):** expected created: `RepositoryPage.java`. Modified: `RepositoryMapper.java`, `RepositoryMapperTest.java`. Deleted: none.
**Done when:** tests pass.

---

## Step 5: Authenticated-user endpoint: `RepositoryVisibility` and the new `listRepositories`

**Goal:** switch the tool to the new contract in one change (FR-01 to FR-13). This is the step that changes what MCP clients see.

**Affected files**
| File | Change |
|---|---|
| `src/main/java/com/aditya/github/mcp/repository/RepositoryVisibility.java` | New enum `PUBLIC("public")`, `PRIVATE("private")`, `ALL("all")`. `static parse(String)`: `null`/blank → `ALL`; trim; `toLowerCase(Locale.ROOT)`; unknown → `IllegalArgumentException("Visibility must be public, private, or all")`. `apiValue()`. |
| `src/main/java/com/aditya/github/mcp/tools/RepositoryTools.java` | **`listRepositories` only**, plus one new field: <br/>• New `private final RepositoryMapper repositoryMapper = new RepositoryMapper();`. The constructor `RepositoryTools(GitHubApiClient)` is **not changed** (R-3), so the baseline tests compile and run unchanged. <br/>• New signature `listRepositories(String visibility, Integer page, Integer perPage)` with `@McpToolParam(required = false)` and the descriptions of SDD §5.2. <br/>• New description (SDD §5.1). <br/>• Validate (visibility, then page/perPage) **before** any client call. <br/>• Build `/user/repos?visibility=…&affiliation=owner&sort=full_name&direction=asc&per_page=…&page=…`. <br/>• `getResponse`, `toSummaries`, `LinkHeader.hasNext`, build `RepositoryPage`, return `toJson(...)`. <br/>• Remove the owner checks from this method only. |
| `src/test/java/com/aditya/github/mcp/repository/RepositoryVisibilityTest.java` | New |
| `src/test/java/com/aditya/github/mcp/tools/RepositoryToolsTest.java` | New, Mockito-based, for `list_repositories` only. Separate from `RepositoryToolsBaselineTest`, which is not edited. |

**Tests**
- T-VIS-01..04, including a run under a Turkish default locale.
- T-TOOL-01..07 (SDD §14.3).
- T-SEC-01: no result contains `test-token`.
- **Regression:** all baseline tests (step 1A) pass unchanged, proving `list_issues`, `get_repository` and `get_issue` are unaffected. `GithubMcpServerApplicationTests` still starts the context with 4 tools.

**Dependencies:** steps 1A, 2, 3, 4; OQ-03 result from step 0.
**Risk:** R1 to R4 and R7 (SDD §12.2) become real in this step.
**Change report (R-5):** expected created: `RepositoryVisibility.java`, `RepositoryVisibilityTest.java`, `RepositoryToolsTest.java`. Modified: `RepositoryTools.java`. Deleted: none.
**Done when:** all tests pass and a diff review confirms that `getRepository`, `listIssues`, `getIssue` and the constructor are unchanged (AC-16).

---

## Step 6: Tool annotations and title (only if OQ-04 is approved)

**Goal:** advertise `list_repositories` correctly as read-only (ARCH-02, for this tool only).

**Affected files**
| File | Change |
|---|---|
| `src/main/java/com/aditya/github/mcp/tools/RepositoryTools.java` | On `listRepositories` only: `title = "List my repositories"` and `annotations = @McpTool.McpAnnotations(title = "List my repositories", readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = true)`. Attribute names confirmed in Spring AI 2.0.0 (SDD §5.1). |

**Tests:** covered by T-CON-01 in step 7. All baseline tests still pass.
**Dependencies:** step 5.
**Change report (R-5):** expected created: none. Modified: `RepositoryTools.java`. Deleted: none.
**Done when:** `tools/list` shows the new annotations for `list_repositories` only.

**Lesson from execution (v0.3):** checking `tools/list` needs a runnable JAR. Running `mvnw package` in the project while an MCP client runs `target/github-mcp-server-0.0.1.jar` fails on Windows at `spring-boot:repackage` (the file is locked) and leaves a non-runnable JAR in `target/`. While the server is running, build from a copy of the project outside `target/`, or stop the server first.

---

## Step 7: Verification

**Goal:** prove the acceptance criteria (SDD §15).

| Activity | Detail | Criteria |
|---|---|---|
| 7.1 Contract test | T-CON-01, using the hook found in step 0.4: parameters `visibility`, `page`, `perPage`; none required; no `owner`; description text; annotations (if step 6 was done). If no in-process hook exists, a scripted STDIO probe, documented as manual. | AC-02, AC-11 |
| 7.2 Full regression | `./mvnw test`: pre-existing tests (11) and baseline tests unchanged and green, plus the new tests | AC-16, AC-17 |
| 7.3 Live verification | SDD §14.6 steps 1–5 with a real fine-grained token. Record counts and sizes only; no private repository names in the record. | AC-01, AC-03, AC-12, AC-14 |
| 7.4 Live regression of the other tools | One read-only call each to `list_issues`, `get_repository` and `get_issue` on a known repository, compared with a call made before step 2 (same arguments, same output shape) | AC-16 |
| 7.5 Code review checks | No logger or `System.out` added; `pagination` has no project imports; `pom.xml` and `application.yml` unchanged | AC-18, AC-19, AC-20 |
| 7.6 Optional | Run the `java-code-review` skill on the diff | — |

**Affected files:** possibly `src/test/java/com/aditya/github/mcp/ToolContractTest.java` (new), depending on step 0.4.
**Dependencies:** step 5 (and 6).
**Change report (R-5):** expected created: at most `ToolContractTest.java`. Modified: none. Deleted: none. Also a final **cumulative** report: every file created, modified and deleted by TASK-002 across all steps, from `git diff --stat <base>...HEAD` plus untracked files.
**Done when:** every AC in SDD §15 is marked pass, with evidence.

---

## Step 8: Documentation (separate approval)

**Goal:** bring the documentation in line with the code. Each change needs approval, because the parent SDD, the review and the README were outside this task's write scope.

| File | Change |
|---|---|
| `README.md` | Tool table: new parameters and endpoint for `list_repositories`; private repositories are listed; recommended fine-grained token with "Metadata: read-only" (SDD §10.3); the breaking change (`owner` removed) |
| `sdd/features/repository-listing/SDD.md` | §11.1, §11.4 and §12.1: `RepositoryMapper` is a plain class created by `RepositoryTools`, not a constructor argument (plan v0.2 change); test inventory gains step 1A; status from draft to implemented |
| `sdd/SDD.md` (through the `sdd-update` skill) | §2.3 AD-01 gap table and AD-02 status for `list_repositories`; A9 answered with `/user/repos` only, no organisation support; A10 answers; §8 list_repositories; §8.2–§8.5; §9; §11 (constant maximum, OQ-07); §14 test inventory (baseline tests); §15 L1, L2, L17 for this tool; Appendix A9, A10, A11 |
| `sdd/architecture/sequence-diagrams.md` | Diagram 2 replaced by the feature SDD §7.5 flow |
| `sdd/architecture/component-architecture.md` | New packages and classes (feature SDD §11.4, §11.5) |
| `sdd/architecture-review.md` | Only if a new review revision is requested: ARCH-03, ARCH-04, ARCH-07 partly resolved for `list_repositories`; ARCH-11 partly resolved (tool-layer tests exist) |

**Dependencies:** step 7.
**Change report (R-5):** every documentation file created, modified or deleted.
**Done when:** the documents describe the implemented behaviour and are approved.

---

## Follow-up tasks (not part of TASK-002)

| Follow-up | Contents | Reuses from TASK-002 |
|---|---|---|
| Issue listing | AD-02 pagination for `list_issues`, `IssueSummary`, pull-request filter (ARCH-08), `Locale.ROOT` (ARCH-17). Updates baseline tests B-LI-* deliberately. | `getResponse`, `PageRequest`, `PageInfo`, `LinkHeader`, baseline tests |
| Remaining tool metadata | Annotations for the other three tools (ARCH-02); `get_repository` description (ARCH-07) | Pattern from step 6 |
| Shared validator | One owner rule for all tools (ARCH-10). Updates B-LI-10, B-GR-06, B-GI-07 deliberately. | Baseline tests |
| Startup validation | `@Validated` token and https base URL (ARCH-06, ARCH-25) | — |
| Client hardening | 2xx success, redirects, `GitHubApiException`, `Retry-After` parsing, limited retry (ARCH-09, ARCH-14, ARCH-21, ARCH-24) | `getResponse` |
| STDIO-safe logging | ARCH-01, then ARCH-22, ARCH-23 | — |
