# Traceability: TASK-007, Issue tools to the `list_repositories` standard

| Item | Value |
|---|---|
| Task | TASK-007 |
| GitHub issue | [#11](https://github.com/Aditya1224/github-mcp-server/issues/11) |
| Branch | `feature/task007-issue-tools` |
| Pull request | [#23](https://github.com/Aditya1224/github-mcp-server/pull/23) (description contains `Closes #11`) |
| Commits | `8cb5ae1` (step 0), `967ead7` (1), `f8d8668` (2), `883324d` (3), `8e33a56` (4), documentation commit (step 6) |
| Related | [Feature SDD](design.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| `list_issues` pagination per AD-02 | FR-01, FR-02, FR-04 | Met |
| Compact `IssueSummary`; compact `get_issue` | FR-05, FR-06 | Met |
| Pull requests excluded | FR-03, FR-07 | Met |
| Read-only annotations, accurate descriptions | FR-08 | Met |
| `Locale.ROOT` for `state` | FR-09 | Met |
| AC: no pull requests, correct `hasNextPage` | FR-03, FR-04 | Met |
| AC: `readOnlyHint: true`, `destructiveHint: false` | FR-08 | Met |
| AC: descriptions state scope and untrusted title and body | FR-08 | Met |
| AC: baseline-test changes listed and approved | feature SDD §14.2 | Met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | §5.1, §7, §8 | `IssueTools.listIssues` (`PageRequest.of`) | T-ISS-01, T-ISS-02, T-ISS-03 | AC-01 | [Verified] |
| FR-02 | §6 | `IssueTools.listIssues` (`getResponse`) | T-ISS-01, T-ISS-02, T-ISS-08, B-LI-01 – 04, 06, 09, 10 | AC-01 | [Verified] |
| FR-03 | §5.2, §6 | `IssueMapper.toSummaries` | T-MAP-02, T-ISS-05, T-ISS-06, T-LIVE-01 | AC-01 | [Verified] |
| FR-04 | §7 | `IssueTools.listIssues` (`LinkHeader.hasNext`) | T-ISS-04, T-ISS-06, T-ISS-08, T-LIVE-01 | AC-01 | [Verified] |
| FR-05 | §5.2 | `IssueMapper`, `IssueSummary`, `IssuePage` | T-MAP-01, T-MAP-02, T-MAP-05 | | [Implemented] |
| FR-06 | §5.3 | `IssueMapper.toDetail`, `IssueDetail` | T-MAP-03, T-MAP-05, T-ISS-10, B-GI-01, T-LIVE-01 | | [Verified] |
| FR-07 | §5.4, §9 | `IssueMapper.toDetail` | T-MAP-03, T-ISS-11, T-LIVE-01 | | [Verified] |
| FR-08 | §5.1 | `IssueTools` `@McpTool` title, annotations, description | T-CON-02a, T-CON-02b, T-CON-02c, T-SNAP-02, JAR probe | AC-02, AC-03 | [Verified] |
| FR-09 | §8 | `IssueTools.listIssues` (`Locale.ROOT`) | T-ISS-09, B-LI-02 – 05 | | [Implemented] |
| FR-10 | §5.4 | `IssueMapper.parse` | T-MAP-04, T-ISS-07, T-ISS-12 | | [Implemented] |
| FR-11 | §8 | unchanged checks | B-LI-05, 07, 08, 11; B-GI-02 – 08; T-ISS-03 | | [Implemented] |
| NFR-01 | §4 | `IssueMapper.toJson` | T-MAP-05 (full page of 35) | | [Implemented] |
| NFR-02 | §4 | `IssueTools` | T-ISS-01, T-ISS-02, T-ISS-10, T-ISS-11 | | [Implemented] |
| NFR-03 | §10 | allow-listed fields; descriptions | T-ISS-08, T-MAP-05, T-CON-02c, T-LIVE-01 | AC-03 | [Verified] |
| NFR-04 | §11 | package-private types in `issue` | `PackageDependencyTest` | | [Implemented] |
| NFR-05 | §4 | no change to shared code or build files | T-REG-01, diff review | AC-05 | [Implemented] |

## 3. Tests

| Test ID | Class |
|---|---|
| T-MAP-01 – 05 | `issue/IssueMapperTest` |
| T-ISS-01 – 09 | `issue/IssueToolsTest` (`ListIssues`, `EndToEnd`) |
| T-ISS-10 – 12 | `issue/IssueToolsTest` (`GetIssue`), RF-2 |
| T-CON-02a – c | `issue/IssueToolContractTest`, RF-3 |
| T-SNAP-02 | `ToolSnapshotTest` with `src/test/resources/contract/tools-list.json` |
| B-LI, B-GI | `issue/IssueToolsBaselineTest`, changed per feature SDD §14.2 |
| T-REG-01 | Full suite: 368 testcases, 0 failures, 1 skipped; CI on PR #23 |
| T-LIVE-01 | Manual, feature SDD §17.3 |

## 4. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Met | T-MAP-02, T-ISS-04 – 06, T-LIVE-01 |
| AC-02 | Met | T-CON-02b, snapshot |
| AC-03 | Met | T-CON-02c |
| AC-04 | Met | Feature SDD §14.2, OQ-05 |
| AC-05 | Met | Snapshot diffs, JAR probe, repository tests unchanged |

## 5. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| AD-01 | Implemented for the issue tools (descriptions) |
| AD-02 | Implemented for `list_issues` |
| ARCH-02, 03, 04, 05, 07, 08, 17 | Resolved for the issue tools |

## 6. Deviations

| ID | Summary | Approved |
|---|---|---|
| None | | |

## 7. Gaps and follow-ups

| Gap | Action |
|---|---|
| `get_repository` (ARCH-02, 04, 07) | TASK-008 |
| ARCH-10 shared validator | TASK-008 or later |
| `create_issue` | Later story with its own approval design |
