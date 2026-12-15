# Traceability: TASK-007, Issue tools to the `list_repositories` standard

| Item | Value |
|---|---|
| Task | TASK-007 |
| GitHub issue | [#11](https://github.com/Aditya1224/github-mcp-server/issues/11) |
| Branch | `feature/task007-issue-tools` |
| Pull request | To be opened in plan step 5 (description contains `Closes #11`) |
| Commits | To be added per plan step |
| Status | Not started |
| Related | [Feature SDD](SDD.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| `list_issues` pagination per AD-02 | FR-01, FR-02, FR-04 | Not met |
| Compact `IssueSummary`; compact `get_issue` | FR-05, FR-06 | Not met |
| Pull requests excluded | FR-03, FR-07 | Not met |
| Read-only annotations, accurate descriptions | FR-08 | Not met |
| `Locale.ROOT` for `state` | FR-09 | Not met |
| AC: no pull requests, correct `hasNextPage` | FR-03, FR-04 | Not met |
| AC: `readOnlyHint: true`, `destructiveHint: false` | FR-08 | Not met |
| AC: descriptions state scope and untrusted title and body | FR-08 | Not met |
| AC: baseline-test changes listed and approved | feature SDD §14.2 | Not met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01, FR-02, FR-04 | §5, §7 | `IssueTools.listIssues` | T-ISS | AC-01 | |
| FR-03 | §5.2, §6 | `IssueMapper` | T-MAP, T-ISS, T-LIVE-01 | AC-01 | |
| FR-05, FR-06, FR-10 | §5.2, §5.3 | `IssueMapper`, records | T-MAP | | |
| FR-07 | §5.4 | `IssueTools.getIssue` | T-ISS, T-LIVE-01 | | |
| FR-08 | §5.1 | `IssueTools` annotations | T-CON-02, T-SNAP-02 | AC-02, AC-03 | |
| FR-09 | §8 | `IssueTools.listIssues` | T-ISS-09, B-LI-04 | | |
| FR-11 | §8 | unchanged checks | baseline validation tests | | |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 – AC-05 | Not run | |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| AD-01, AD-02 | To be implemented for the issue tools |
| ARCH-02, 03, 04, 05, 07, 08, 17 | To be resolved for the issue tools |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| `get_repository` (ARCH-02, 04, 07) | TASK-008 |
| ARCH-10 shared validator | TASK-008 or later |
| `create_issue` | Later story with its own approval design |
