# Implementation Plan: TASK-007, Issue tools to the `list_repositories` standard

| Item | Value |
|---|---|
| Task | TASK-007 |
| GitHub issue | [#11](https://github.com/Aditya1224/github-mcp-server/issues/11) |
| Branch | `feature/task007-issue-tools` |
| Status | **Done** (steps 0–6, 2026-12-15) |
| Plan version | 0.3 |
| Parent documents | [Feature SDD](design.md) · [SDD.md](../../architecture/SDD.md) · [Traceability](traceability.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved |
| 0.3 | 2026-12-15 | Steps 0–6 done; commits in feature SDD §17.2 |

## Rules for every step
- **R-1** `./mvnw test` passes after every step, without `GITHUB_TOKEN`.
- **R-2** Existing tests change only as listed in feature SDD §14.2.
- **R-3** `GitHubApiClient`, `pagination`, `repository`, `pom.xml` and `application.yml` are not changed.
- **R-4** Change report after every step.
- **R-5** One commit per step, `TASK-007 #11 <type>: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Tests | Contract change? |
|---|---|---|---|---|
| 0 | Pre-implementation checks (live, read-only), regression impact | AS-01–03 | | No |
| 1 | `IssueMapper` and records | FR-03, FR-05, FR-06, FR-10, NFR-01 | T-MAP-01–05 | No |
| 2 | `list_issues`: paging, summaries, PR removal, `Locale.ROOT`; baseline list group updated (§14.2) | FR-01–05, FR-09, FR-11 | T-ISS-01–09 | Yes (`list_issues` parameters) |
| 3 | `get_issue`: detail result, PR rejection; baseline get group updated | FR-06, FR-07 | T-ISS | No |
| 4 | Titles, annotations, descriptions; contract test; snapshot regenerated | FR-08 | T-CON-02, T-SNAP-02 | Yes |
| 5 | Verification: CI, built JAR, live read-only check | all | T-LIVE-01 | No |
| 6 | Documentation (separate approval) | | | No |

Steps 2 and 4 both change the published contract, so each regenerates `src/test/resources/contract/tools-list.json` to keep the build green. Each step's change report shows the snapshot diff, which may touch only `list_issues` (step 2: the `page` and `perPage` parameters) or `list_issues` and `get_issue` (step 4: titles, annotations, descriptions).

## Step 0
- AS-01, AS-02: one read-only call each, through the built JAR or `curl` with the user's token, recording only counts and the presence of `pull_request` and `Link: rel="next"`.
- AS-03: GitHub REST documentation for issue labels.
- `regression-impact-analysis`.

## Step 1
New `IssueMapper`, `IssueSummary`, `IssueDetail`, `IssuePage` (package-private) and `IssueMapperTest` with synthetic fixtures under `src/test/resources/github/`. Not wired into the tools yet.

## Step 2
`IssueTools.listIssues(owner, repo, state, page, perPage)`; baseline list group updated exactly as §14.2; new `IssueToolsTest` list tests.

## Step 3
`IssueTools.getIssue` maps with `IssueMapper` and rejects pull requests; baseline get group stubs updated as §14.2.

## Step 4
`@McpTool` titles, annotations and descriptions; `IssueToolContractTest`; `ToolContractTest.otherToolsUnchanged` keeps only `get_repository`; snapshot regenerated and its diff reviewed (only the two issue tools change).

## Step 5
Push, pull request with `Closes #11`, CI. Built JAR in a separate clone: `tools/list` shows the new contract. T-LIVE-01 against this repository, read-only, counts only.

## Step 6
`sdd/SDD.md` (§7.4, §8, §14, limitations), diagrams, `README.md` (tools, limitations), architecture review (ARCH-02, 03, 04, 05, 07, 08, 17 for the issue tools), decision register (AD-01, AD-02 "implemented for"), feature overview (open items taken), `traceability.md`.
