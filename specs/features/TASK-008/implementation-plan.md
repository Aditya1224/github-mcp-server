# Implementation Plan: TASK-008, `get_repository` to the `list_repositories` standard

| Item | Value |
|---|---|
| Task | TASK-008 |
| GitHub issue | [#12](https://github.com/Aditya1224/github-mcp-server/issues/12) |
| Branch | `feature/task008-get-repository` |
| Status | **Done** (steps 0–5, 2026-12-15) |
| Plan version | 0.3 |
| Parent documents | [Feature SDD](design.md) · [SDD.md](../../architecture/SDD.md) · [Traceability](traceability.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved |
| 0.3 | 2026-12-15 | Steps 0–5 done; commits in feature SDD §17.2 |

## Rules for every step
- **R-1** `./mvnw test` passes after every step, without `GITHUB_TOKEN`.
- **R-2** Existing tests change only as listed in feature SDD §14.2.
- **R-3** `GitHubApiClient`, `pagination`, `issue`, `pom.xml` and `application.yml` are not changed. In `RepositoryMapper` only methods are added; existing ones keep their code.
- **R-4** Change report after every step.
- **R-5** One commit per step, `TASK-008 #12 <type>: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Tests | Contract change? |
|---|---|---|---|---|
| 0 | Pre-implementation checks (live, read-only), regression impact | AS-01, AS-02 | | No |
| 1 | `RepositoryDetail` and the additive `RepositoryMapper` methods | FR-02 – 04, NFR-01 | T-DET-01 – 04 | No |
| 2 | `get_repository` returns the compact result; baseline stub and B-GR-01 changed (§14.2) | FR-01 – 04, FR-06 | T-GR-01 – 04 | No (result only) |
| 3 | Title, annotations, description; `ToolContractTest` change; snapshot regenerated | FR-05 | T-CON-03, T-SNAP-03 | Yes |
| 4 | Verification: PR with `Closes #12`, CI, built JAR, live read-only check | all | T-LIVE-01 | No |
| 5 | Documentation (separate approval) | | | No |

Only step 3 changes what `tools/list` publishes, so only step 3 regenerates `src/test/resources/contract/tools-list.json`. Its change report shows the diff, which may touch only `get_repository`.

## Step 0
- AS-01, AS-02: one read-only `GET /repos/Aditya1224/github-mcp-server` with the owner's token, recording only field presence, types and size; the data is deleted afterwards.
- `regression-impact-analysis` for the `RepositoryMapper` and `RepositoryTools` changes.

## Step 1
New package-private record `RepositoryDetail`; `RepositoryMapper.toDetail(String)` and `toJson(RepositoryDetail)`; synthetic fixture `src/test/resources/github/repo-detail.json`; new `RepositoryDetailMapperTest`. Not wired into the tool yet.

## Step 2
`RepositoryTools.getRepository` returns `repositoryMapper.toJson(repositoryMapper.toDetail(body))`. `RepositoryToolsBaselineTest` changes exactly as §14.2. New `RepositoryDetailToolsTest`.

## Step 3
`@McpTool` title, annotations and description of §5.1. `ToolContractTest.otherToolsUnchanged` changes as §14.2. Snapshot regenerated and its diff reviewed.

## Step 4
Push, pull request to `develop` with `Closes #12`, CI. Built JAR in a separate clone: STDIO probe with a synthetic token compared with the TASK-007 JAR (only `get_repository` differs; errors unchanged). T-LIVE-01 with the owner's token, read-only, counts only.

## Step 5
`sdd/SDD.md` (§2.3 AD-01, §7, §8, §10.3, §14, limitations L2, L14, L15, L17), diagrams, `README.md`, architecture review (ARCH-02, 04, 05, 07 resolved), decision register (AD-01 implemented for all tools), feature overview (open items taken), `traceability.md`.
