# Traceability: TASK-002, Enhance `list_repositories`

| Item | Value |
|---|---|
| Task | TASK-002 |
| GitHub issue | [#2](https://github.com/Aditya1224/github-mcp-server/issues/2) (open, status In progress, as of 2026-12-15) |
| Branch | `feature/task002-list-repositories` |
| Pull request | None yet. TASK-002 exists only on `feature/task002-list-repositories`; it is not merged into `develop` or `main`. Commit `9f26845` merges `origin/feature/task002-list-repositories` (which already contained PR #3, TASK-001) **into** this branch; it is not a merge into `main`. The PR to `develop` must contain `Closes #2`. |
| Commits | `9e1bc78` TASK-002 feat: list the authenticated user's repositories with pagination. The message has no `#2` because it predates sdd-workflow §4, so GitHub does not link it. History is not rewritten; the PR description links the issue instead. |
| Status | **Implemented and verified** (feature SDD §17) |
| Related | [Feature SDD](SDD.md) · [Implementation plan](implementation-plan.md) · [Architecture decisions](../../../architecture/architecture-decisions.md) |

## 1. Issue #2 to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Scope: authenticated-user repositories only | FR-01, FR-05 | Met |
| Scope: public, private and all visibility filters | FR-02, FR-09 | Met (`private` verified only with an empty result: the token sees no private repositories) |
| Scope: pagination | FR-03, FR-07, FR-08, FR-13 | Met |
| Scope: maximum page size of 100 | FR-04 | **Changed:** maximum is 35 (deviation D-01, approved 2026-12-15). Issue #2 text still says 100. |
| Scope: structured DTO response | FR-06, FR-07 | Met |
| Scope: error handling and validation | FR-10, FR-11 | Met |
| AC: returns only repositories accessible to the authenticated account | FR-01 | Met (narrower: owned only, `affiliation=owner`) |
| AC: supports all visibility filters | FR-02 | Met |
| AC: pagination works correctly | FR-03, FR-04, FR-08 | Met (AC-14 live walk) |
| AC: existing MCP tools continue working | NFR-06 | Met (AC-16 byte-for-byte comparison) |

## 2. Requirements to design, code and tests

Code paths are relative to `src/main/java/com/aditya/github/mcp/`. Tests are under `src/test/java/com/aditya/github/mcp/`.

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance |
|---|---|---|---|---|
| FR-01 owned repositories only | §7.1, §7.2 | `tools/RepositoryTools#listRepositories` | `RepositoryToolsTest` (T-TOOL-01) | AC-01, AC-02 |
| FR-02 visibility filter | §5.2, §9.1 | `repository/RepositoryVisibility#parse`, `#apiValue` | `RepositoryVisibilityTest` (T-VIS-01..04), `RepositoryToolsTest` (T-TOOL-02) | AC-03, AC-09 |
| FR-03 `page` | §5.2, §8.2 | `pagination/PageRequest#of` | `PageRequestTest` (T-PAGE-01..03) | AC-04, AC-09 |
| FR-04 `perPage`, max 35 | §5.2, §8.2, §17.1 | `pagination/PageRequest` (`MAX_PER_PAGE`) | `PageRequestTest` (T-PAGE-04..07) | AC-04, AC-09 |
| FR-05 one request, exact endpoint | §7.1 | `tools/RepositoryTools#listRepositories`, `config/GitHubApiClient#getResponse` | `RepositoryToolsTest` (T-TOOL-01, T-TOOL-03, T-TOOL-08), `GitHubApiClientResponseTest` (T-CLI-04) | AC-05, AC-06 |
| FR-06 `RepositorySummary` only | §6.2 | `repository/RepositorySummary`, `repository/RepositoryMapper#toSummaries` | `RepositoryMapperTest` (T-MAP-01..04, T-MAP-06) | AC-07, AC-12 |
| FR-07 pagination metadata | §6.1 | `pagination/PageInfo#of`, `repository/RepositoryPage` | `RepositoryToolsTest` (T-TOOL-04) | AC-08 |
| FR-08 `hasNextPage` from `Link` | §8.4 | `pagination/LinkHeader#hasNext` | `LinkHeaderTest` (T-LINK-01..06), `GitHubApiClientResponseTest` (T-CLI-01), `RepositoryToolsTest` (T-TOOL-08, T-TOOL-08b) | AC-08 |
| FR-09 effective filter echoed | §6.1 | `repository/RepositoryPage.Filter` | `RepositoryToolsTest` (T-TOOL-04) | AC-08 |
| FR-10 validation before network | §9.1 | `PageRequest#of`, `RepositoryVisibility#parse` | `RepositoryToolsTest` (T-TOOL-05) | AC-09 |
| FR-11 GitHub error mapping | §9.2 | `config/GitHubApiClient#getResponse` | `GitHubApiClientMockTest`, `GitHubApiClientResponseTest` (T-CLI-02), `RepositoryToolsTest` (T-TOOL-07a, T-TOOL-07b) | AC-10 |
| FR-12 description and scope | §5.1 | `@McpTool` on `listRepositories` | `ToolContractTest` (T-CON-01) | AC-11 |
| FR-13 empty page | §6.4 | `RepositoryMapper`, `PageInfo` | `RepositoryToolsTest` (T-TOOL-06) | AC-08 |
| NFR-01, NFR-02 payload size | §6.2 | `RepositoryMapper#toJson` | `RepositoryMapperTest` (T-MAP-05), live check | AC-12, AC-13 |
| NFR-03 one request per call | §7.1 | `listRepositories` | `RepositoryToolsTest` (T-TOOL-01, `times(1)`) | AC-06 |
| NFR-05 credentials | §10.1 | `GitHubApiClient` | `RepositoryToolsTest` (T-SEC-01), `GitHubApiClientResponseTest` (T-SEC-02) | AC-15 |
| NFR-06 compatibility | §7.4, §12 | `GitHubApiClient#get` delegates to `getResponse` | `RepositoryToolsBaselineTest`, `GitHubApiClientResponseTest` (T-CLI-03), `ToolContractTest` | AC-16, AC-17 |
| NFR-07 STDIO safety | §12.3 | no logger, no `System.out` in `src/main` | code review | AC-18 |
| NFR-08 reuse | §11.5 | `pagination` imports only `java.net.http.HttpHeaders` | code review | AC-19 |
| NFR-10 no new dependency | §11.2 | `pom.xml` unchanged | diff review | AC-20 |

## 3. Acceptance criteria

Automated: `./mvnw test`, 2026-12-15, **234 tests, 0 failures**. Live checks: feature SDD §17.4.

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Pass | Live: 11 repositories, every `fullName` starts with `Aditya1224/` |
| AC-02 | Pass | T-CON-01 |
| AC-03 | Pass, limited | Live: public 11, private 0, all 11. `private` checked only with an empty result |
| AC-04 – AC-08 | Pass | T-TOOL-01..04, T-TOOL-06, T-MAP-*, T-LINK-* |
| AC-09 | Pass | T-TOOL-05; live `perPage=36` rejected |
| AC-10 | Pass | T-CLI-02, T-TOOL-07a, T-TOOL-07b, `GitHubApiClientMockTest` |
| AC-11 | Pass | T-CON-01 |
| AC-12 | Pass | Live: 59.2 KB before, 2.9 KB after |
| AC-13 | Pass | T-MAP-05: worst case 91.2 KB at 35 items |
| AC-14 | Pass | Live walk with `perPage=5`: 3 pages, 11 repositories, each once |
| AC-15 | Pass | T-SEC-01, T-SEC-02; live invalid-token message |
| AC-16 | Pass | Old and new JAR give byte-for-byte identical results for the other three tools |
| AC-17 | Pass | Pre-existing tests unchanged; T-CLI-03 |
| AC-18 – AC-20 | Pass | Code and diff review |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| AD-01 | Implemented for `list_repositories` (owned repositories only) |
| AD-02 | Implemented for `list_repositories`; `pagination` package ready for `list_issues` |
| ARCH-02 | Resolved for `list_repositories` (read-only annotations); other tools open |
| ARCH-03 | Resolved for `list_repositories`; `list_issues` open |
| ARCH-04 | Resolved for `list_repositories` (compact DTO) |
| ARCH-05 | Description warns that `description` is untrusted |
| ARCH-07 | Resolved for `list_repositories`; other three descriptions open |
| ARCH-11 | Partly resolved: tool-layer and contract tests added |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|
| D-01 | Maximum `perPage` 35 instead of 100 | Project owner, 2026-12-15 |
| D-02 | `RepositoryMapper` created inside `RepositoryTools`; constructor unchanged | Plan v0.2 rule R-3 |

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| Issue #2 is not linked to commit `9e1bc78` or to a PR | Open the PR to `develop` with `Closes #2` in its description |
| Issue #2 still states a maximum page size of 100 | Update the issue text to 35 (D-01) |
| `private` filter not tested against real private data | Re-run AC-03 with a token that can see a private repository |
| `list_issues` pagination and DTO | [Issue management overview](../../issue-management/SDD.md) |
| Concurrent `tools/call` requests lose replies (feature SDD §17.2, L20) | Separate follow-up task. Reserve an `ARCH-nn` on `develop` first (sdd-workflow §6.5). |
| `ToolContractTest.fourTools` and `otherToolsUnchanged` have no test ID | Add IDs in a later story (changing existing tests needs approval) |
| `RepositoryMapperTest` T-MAP-06 uses the real account and repository names instead of synthetic data | Replace with `example-user/...` in a later story, recorded and approved under testing-standards §4 |
