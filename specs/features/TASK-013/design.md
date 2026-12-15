# TASK-013: Record release and branch-deletion approvals in the Feature SDD

| Field | Value |
|---|---|
| Document Title | TASK-013: Record release and branch-deletion approvals in the Feature SDD |
| Document Type | Feature SDD |
| Document ID | SDD-TASK-013 |
| Version | 1.1 |
| Status | Implemented |
| Created Date | 2026-12-16 |
| Last Updated | 2026-12-16 |
| Author/Owner | Aditya1224 |
| Related Issues | [#39](https://github.com/Aditya1224/github-mcp-server/issues/39) |
| Related ADRs | Not applicable — process change, no architectural decision |
| Tier | 3 (process: changes the SDD documentation standard) |
| Branch | `feature/task013-release-approval-record` |
| Pull Request | [#40](https://github.com/Aditya1224/github-mcp-server/pull/40) |

## 1. Document Control and Metadata

### 1.1 Open questions
| ID | Question | Proposed answer | Decision (owner, date) |
|---|---|---|---|
| Q1 | How do gate C and branch-deletion rows reach the Feature SDD, given that it is already merged into `develop` when they are approved? | **Option A (recommended):** a short release-record branch `release/<YYYY-MM-DD>` from `develop` appends the rows to each released task's Approvals log; its PR to `develop` is merged under the same gate C approval once CI passes; then the release PR `develop` → `main` is opened. One rule for every release, including releases of several tasks. Cost: one extra small PR and CI run per release. **Option B:** the owner may approve gate C and branch deletion together with gate B; the rows are then written on the task branch before its merge. No extra PR, but it covers only single-task releases approved in advance, so Option A is still needed otherwise. See §6. | Option A, Aditya1224, 2026-12-16 (selected "Release branch (Recommended)") |
| Q2 | Record TASK-012's release (#38) and branch-deletion approvals in its Approvals log now? | Yes, as the first use of the new rule; the rows quote the owner's selection and link the PR #38 comment | Yes, Aditya1224, 2026-12-16 (selected "Yes (Recommended)") |

### 1.2 Approvals log
| Date | Gate | What was approved | By |
|---|---|---|---|
| 2026-12-16 | Start of task | Changing the standard so release approvals can be logged in the task's own Feature SDD. Owner's words: "yes" (to: change the standard to allow one release row after merge). This starts the task (issue #39, branch, this document); it is not design approval (gate A). | Aditya1224 |
| 2026-12-16 | A: design | This document with Q1 = Option A (release-record branch) and Q2 = yes; implementation of plan steps 1–3 with local commits. Owner's words (selected): "Release branch (Recommended)", "Yes (Recommended)", "Approve". Not approved: push, pull request, merge. | Aditya1224 |
| 2026-12-16 | Outward-facing | Push of this branch to `origin` and a pull request to `develop` ("Closes #39"). Owner's words: "yes" (to: push the branch and open the pull request to `develop`). Not approved: merge. | Aditya1224 |
| 2026-12-16 | B: merge to `develop` | Merge of [#40](https://github.com/Aditya1224/github-mcp-server/pull/40) into `develop` after CI `test` passes on its head commit. Owner's words: "yes" (to: merge PR #40 into `develop`). | Aditya1224 |
| 2026-12-16 | C: release to `main` | Release of `develop` to `main` by the release-record route (sdd-workflow §2 step 10): branch `release/2026-12-16`, its PR to `develop`, then the release PR. Owner's words: "approved" (to: release TASK-013 to `main` by this route, and delete `feature/task013-release-approval-record` and `release/2026-12-16` afterwards). Row appended after the merge (standard §5.3). | Aditya1224 |
| 2026-12-16 | Always: deleting branches | Deletion of `feature/task013-release-approval-record` and `release/2026-12-16`, locally and on GitHub, after the release. Owner's words: as in the row above. Row appended after the merge (standard §5.3). | Aditya1224 |

## 2. Objective
Every approval of a task is in its Feature SDD's Approvals log (sdd-workflow §5) except two: release to `main` (gate C) and deletion of the task branch, which happen after the task's merge into `develop`. The standard §5.3 then forbids editing the Feature SDD, so TASK-012's gate C approval exists only as a PR comment on #38.

Afterwards, gate C and branch-deletion approvals are appended to the Feature SDD by one defined route, and nothing else about a merged Feature SDD becomes editable.

| ID | In scope |
|---|---|
| S1 | Standard §5.3: a second, narrow exception for appending gate C and branch-deletion approval rows |
| S2 | Standard §11 (Approvals log row of the Feature SDD table): the rows may be appended after the merge by the route of S3 |
| S3 | `.claude/rules/sdd-workflow.md` §2 (steps 10, 11) and §4 (gate C and "Always" evidence): the route chosen in Q1 |
| S4 | TASK-012 Approvals log: its gate C and branch-deletion rows (Q2) |

**Out of scope:** Java source, tests, `pom.xml`, `application.yml`, CI; legacy Feature SDDs (TASK-002 to TASK-011), whose approvals were recorded differently; any other edit to a merged Feature SDD.

## 3. Requirements
| ID | Requirement | Source | Priority |
|---|---|---|---|
| FR-001 | The standard allows appending gate C and branch-deletion approval rows to a merged Feature SDD's Approvals log, and nothing else beyond the existing link-fix exception | #39 Scope 1 | Must |
| FR-002 | The workflow rule defines when and how those rows are written and merged, so that they reach `develop` before the release to `main` | #39 Scope 2 | Must |
| FR-003 | The standard and the workflow rule describe the same route, without repeating each other | #39 AC 1 | Must |
| FR-004 | TASK-012's Approvals log holds its gate C and branch-deletion approvals | #39 Scope 3, AC 2 | Must (if Q2 is accepted) |
| NFR-001 | No change to application behaviour, tests, `pom.xml`, `application.yml` or CI; `./mvnw test` passes; all links resolve | #39 Out of scope, AC 3 | Must |

## 4. Acceptance Criteria
| ID | Criterion (testable) | Requirements |
|---|---|---|
| AC-001 | Standard §5.3 names exactly two exceptions (link fixes; gate C and branch-deletion rows) and points to sdd-workflow for the route | FR-001, FR-003 |
| AC-002 | sdd-workflow §2 steps 10–11 and §4 describe the route of Q1; the gate C evidence is "Approvals log of each released Feature SDD" | FR-002, FR-003 |
| AC-003 | `git diff develop` of `specs/features/TASK-012/design.md` shows only appended Approvals-log rows | FR-004 |
| AC-004 | Link check: 0 broken; `./mvnw test` without `GITHUB_TOKEN` passes; `git diff develop --stat` shows no file outside `specs/` and `.claude/rules/` | NFR-001 |

## 5. Current State Analysis
- Standard §5.3: "After the task's merge, its Feature SDD is a dated record and is not edited, except to fix links when files move."
- sdd-workflow §4: gate C evidence is "Approvals log"; the "Always" row (deleting branches) is also "Approvals log". Neither says which Approvals log can still be edited after the merge.
- sdd-workflow §2 step 10 (release) and step 11 (branch cleanup) have no step that writes to the Feature SDD.
- In practice (TASK-012): the gate C and branch-deletion approvals were recorded only as a comment on PR [#38](https://github.com/Aditya1224/github-mcp-server/pull/38).
- No test or CI step reads these documents.

## 6. Proposed Design
**Standard §5.3 (FR-001, FR-003).** Replace the second bullet with: after the task's merge, its Feature SDD is a dated record and is not edited, with two exceptions: link fixes when files move, and appending gate C and branch-deletion approval rows to §1.2, by the route in `.claude/rules/sdd-workflow.md` §2. Standard §11 table, §1 row, "After gate A" column: "Approvals appended; gate C and branch-deletion rows after the merge (§5.3)".

**Workflow route (FR-002), Option A (recommended in Q1).** sdd-workflow §2:
- Step 10 becomes: after the owner approves gate C (and, usually in the same answer, the deletion of the released task branches), create `release/<YYYY-MM-DD>` from `develop`; append a gate C row, and a branch-deletion row where approved, with the owner's words, to the Approvals log of each Feature SDD in the release; PR to `develop`, merged with the admin override once CI passes, under the same gate C approval; then open the release PR `develop` → `main` with `Closes #<issue>` for every task, and merge when CI is green.
- Step 11 stays: delete the branches only after the release, and only as approved.
- §4: gate C evidence "Approvals log of each released Feature SDD (written on the release-record branch)"; the "Always" row unchanged.
- The release-record branch is the one exception to "every change has its own task branch" (§2 step 2); it may only append those rows.

Option B (not recommended alone): the owner approves gates B and C and the branch deletion in one answer; all rows are written on the task branch before its merge. It saves a PR but needs Option A anyway for releases approved later or covering several tasks. Two routes for one record would make the rule harder to follow.

**TASK-012 record (FR-004, Q2).** On this task's branch, append to TASK-012 §1.2: a gate C row (release of `develop` to `main` in #38, the owner's selection "Update local develop, Release to main, Delete task branch", with a link to the PR comment) and a branch-deletion row for `feature/task012-sdd-documentation-standard`.

## 7. Architecture Impact
None on the application. Process documents only: the standard §5.3 and §11, `sdd-workflow.md` §2 and §4, and the TASK-012 Approvals log. No ADR (process, not architecture). No finding resolved; ARCH-31 (automatic SDD checks) is unaffected.

## 8. API / MCP Contract
Not applicable — no tool, parameter, result or error message changes.

## 9. Security Impact
No effect on the token, inputs or results. `RISK-001`: the new exception could be read as permission to edit merged records more widely. Mitigation: the exception names only two row types and one branch type, and the release-record branch may only append them (§6).

## 10. Failure Scenarios
| Failure | Behaviour | Client sees | Test |
|---|---|---|---|
| CI fails on the release-record PR | The release waits; the failure is fixed on that branch | Not applicable (documentation) | CI `test` on the PR |
| `develop` changes between the release-record merge and the release PR | The release PR simply contains the newer `develop`; the owner approves gate C for what it contains | Not applicable | Release PR description lists the tasks |
| The owner approves the release but not the branch deletion | Only the gate C row is written; branches stay | Not applicable | Read the Approvals log |

## 11. Testing Strategy
| ID | Test | Covers | Type | Test class |
|---|---|---|---|---|
| TC-001 | Read standard §5.3 and §11 and sdd-workflow §2 and §4 side by side: one route, no contradiction, no duplicated text | AC-001, AC-002 | Manual review | Not applicable |
| TC-002 | `git diff develop -- specs/features/TASK-012/design.md`: added lines only, all in §1.2 | AC-003 | `git` | Not applicable |
| TC-003 | Link and anchor check over all tracked Markdown files | AC-004 | Scripted check | Not applicable |
| TC-004 | `./mvnw test` without `GITHUB_TOKEN`; `git diff develop --stat` | AC-004 | Automated, `git` | All |

## 12. Implementation Record

### 12.1 Plan
| Step | Change | Files | Requirements |
|---|---|---|---|
| 0 | Issue #39, branch, this document | `specs/features/TASK-013/design.md` | — |
| 1 | Standard §5.3 and §11; sdd-workflow §2 and §4 (route of Q1) | `specs/standards/SDD-DOCUMENTATION-STANDARD.md`, `.claude/rules/sdd-workflow.md` | FR-001 to FR-003 |
| 2 | TASK-012 Approvals log rows (if Q2 accepted) | `specs/features/TASK-012/design.md` | FR-004 |
| 3 | Verification and evidence | this document | AC-001 to AC-004 |

### 12.2 Progress log
| Date | Step | What changed | Commit | Tests run | Result |
|---|---|---|---|---|---|
| 2026-12-16 | 0 | Issue #39 created; branch created from `develop` at `ad34f0b`; this document drafted | see next row | Compliance check (§13); heading comparison with the standard's skeleton | See §13 |
| 2026-12-16 | 0 | Commit of step 0 | `0e054fa` | — | — |
| 2026-12-16 | 1 | Gate A recorded (§1.1, §1.2; version 1.0, status Approved). Standard §5.3 (second exception, pointing to sdd-workflow §2 step 10) and §11 Approvals-log row; standard version 1.1. sdd-workflow §2 step 10 (release-record branch `release/<YYYY-MM-DD>`, its PR to `develop`, then the release PR), step 11, §4 gate C and "Always" evidence | see step 2 row | Link check (60 files, 290 links, 0 broken); `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |
| 2026-12-16 | 1 | Commit of step 1 | `2b8f6cd` | — | — |
| 2026-12-16 | 2 | TASK-012 §1.2: gate C row (release #38, owner's selection, link to the PR #38 comment) and branch-deletion row appended | see step 3 row | `git diff develop --numstat` (2 added, 0 removed, both in §1.2); link check (290 links, 0 broken); `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |
| 2026-12-16 | 2 | Commit of step 2 | `594f808` | — | — |
| 2026-12-16 | 3 | Verification evidence (§13); status Implemented, version 1.1 | listed by `git log` | AC checks (grep, `git diff develop`), link check; `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |

## 13. Verification Evidence
All checks run on 2026-12-16 on branch `feature/task013-release-approval-record` after step 2 (`594f808`).

| Date | AC / TC | Result | Evidence |
|---|---|---|---|
| 2026-12-16 | AC-001, TC-001 | Pass | Standard §5.3 names two exceptions (link fixes; gate C and branch-deletion rows) and points to sdd-workflow §2 step 10; §11 Approvals-log row refers to §5.3. The route is written only in sdd-workflow. |
| 2026-12-16 | AC-002, TC-001 | Pass | sdd-workflow §2 step 10.1–10.3 (release-record branch, its PR to `develop`, release PR), step 11, §4 gate C and "Always" rows |
| 2026-12-16 | AC-003, TC-002 | Pass | `git diff develop` of TASK-012: 2 lines added in §1.2, 0 removed |
| 2026-12-16 | AC-004, TC-003, TC-004 | Pass | Link check: 60 files, 290 links, 0 broken. `git diff develop --stat`: only `.claude/rules/sdd-workflow.md`, `specs/standards/`, `specs/features/TASK-012/`, `specs/features/TASK-013/`. `./mvnw test` without `GITHUB_TOKEN` after every step (§12.2). |
| 2026-12-16 | NFR-001 | Pass | CI check `test` on [#40](https://github.com/Aditya1224/github-mcp-server/pull/40): [run 49642296778](https://github.com/Aditya1224/github-mcp-server/actions/runs/49642296778) |

Not yet observed: a release carried out by the new route; the first one will be the release of this task.

Compliance of this document (standard §14), checked at presentation and again after implementation:

| # | Check | Result | Note |
|---|---|---|---|
| 1 | Document type | Pass | Feature SDD at `specs/features/TASK-013/design.md` |
| 2 | Metadata | Pass | All fields; Pull Request not yet opened |
| 3 | Headings | Pass | Compared with the standard's skeleton |
| 4 | Section order | Pass | Same comparison |
| 5 | Formatting | Pass | |
| 6 | Terminology | Pass | |
| 7 | Requirements | Pass | FR-001…, AC-001…, TC-001…, RISK-001 |
| 8 | Traceability | Pass | Issue → FR → AC → design → TC; PR to be added |
| 9 | Diagrams | Not applicable | No diagram needed |
| 10 | Evidence | Pass | Every claim in §12–§13 comes from a run or a commit of this task |
| 11 | Preservation | Not applicable | New document |
| 12 | Consistency | Pass | Changes only process documents |

## 14. Deviations

### 14.1 Scope changes
| Date | Change | Requirements updated | Approved by |
|---|---|---|---|

### 14.2 Deviations
| ID | Deviation from the approved design | Reason | Approved (owner, date) |
|---|---|---|---|

## 15. References
- Issue [#39](https://github.com/Aditya1224/github-mcp-server/issues/39); pull request [#40](https://github.com/Aditya1224/github-mcp-server/pull/40)
- [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md) §5.3, §11
- Process: `.claude/rules/sdd-workflow.md` §2, §4
- [TASK-012](../TASK-012/design.md) (the release whose approval this records); release PR [#38](https://github.com/Aditya1224/github-mcp-server/pull/38)
