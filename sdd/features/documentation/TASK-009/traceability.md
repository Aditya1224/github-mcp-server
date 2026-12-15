# Traceability: TASK-009, Lean SDDs without state that goes stale

| Item | Value |
|---|---|
| Task | TASK-009 |
| GitHub issue | [#13](https://github.com/Aditya1224/github-mcp-server/issues/13) |
| Branch | `feature/task009-lean-sdds` |
| Pull request | To be opened in plan step 5 (description contains `Closes #13`) |
| Commits | To be added per plan step |
| Related | [Feature SDD](SDD.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Remove git state, commit hashes, PR or issue status and test counts from `sdd/` | FR-01 | Not met |
| Keep each fact in one place (finding status in the review only) | FR-02, FR-03 | Not met |
| Shorten story SDDs; move implementation logs out | FR-05, FR-06 (from the next story on, OQ-01) | Not met |
| Keep the `sdd/` layout and the existing rules | NFR-02 | Not met |
| AC: no current commit hash, PR state or test count | FR-01 | Not met |
| AC: each ARCH status in one document | FR-02, FR-03 | Not met |
| AC: rules and templates describe the leaner content | FR-05, FR-06 | Not met |

## 2. Requirements to documents and checks

| Requirement | Documents | Checks | Acceptance |
|---|---|---|---|
| FR-01 | `SDD.md`, review, diagrams, overviews, README | T-DOC-01 | AC-01 |
| FR-02, FR-03 | review; all others reference IDs only | T-DOC-02, T-DOC-03 | AC-02 |
| FR-04 | `SDD.md` | Diff review | |
| FR-05, FR-06 | `.claude/rules/`, `sdd/templates/` | Diff review | AC-03 |
| FR-07 | all changed documents | Change reports (R-2) | |
| FR-08 | all changed documents | T-DOC-04 | |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 – AC-03 | Not run | |

## 4. Deviations

| ID | Summary | Approved |
|---|---|---|
| D-009-01 | NFR-01: the `sdd/SDD.md` limit is raised from 700 to 800 lines. After removing all stale and duplicated content, `SDD.md` v2.0 has 787 lines of current design (tool contracts, configuration, security, error mapping); further cuts would remove design content. The review limit (450) is met. | Owner, 2026-12-15 |

## 5. Gaps and follow-ups

| Gap | Action |
|---|---|
| Merged story folders keep their implementation records (OQ-01) | None, unless the owner chooses the alternative |
