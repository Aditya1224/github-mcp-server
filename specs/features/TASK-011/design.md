# Feature SDD: TASK-011, Governance: continuity, proportionate gates, single task SDD

> **Legacy Feature SDD, mapped (TASK-012).** Written before the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md). Everything below the line is the original record, unchanged except for link targets updated when the files moved. This block adds the standard metadata and maps the document to the 15-section Feature SDD template (standard §11.1); the document is not claimed to comply with that template.

| Field | Value |
|---|---|
| Document Title | Feature SDD: TASK-011, Governance: continuity, proportionate gates, single task SDD |
| Document Type | Feature SDD (legacy, mapped) |
| Document ID | SDD-TASK-011 |
| Version | 0.2 (as recorded below) |
| Status | Implemented — merged into `develop` ([PR #34](https://github.com/Aditya1224/github-mcp-server/pull/34)); the original status line below is kept as recorded: "Verified" |
| Created Date | 2026-12-16 (first commit of the file) |
| Last Updated | 2026-12-16 (TASK-012: this block and link targets) |
| Author/Owner | Aditya1224 |
| Related Issues | [#33](https://github.com/Aditya1224/github-mcp-server/issues/33) |
| Related ADRs | [ADR-001](../../architecture/adr/ADR-001-repository-access-scope.md) (AD-01) · [ADR-002](../../architecture/adr/ADR-002-client-controlled-pagination.md) (AD-02) |
| Tier | Not documented (tiers were introduced by TASK-011) |
| Branch | `feature/task011-governance-fixes` |
| Pull Request | [#34](https://github.com/Aditya1224/github-mcp-server/pull/34) |

**Section map to the Feature SDD template**

| Standard section | Where in this record |
|---|---|
| 1. Document Control and Metadata | the header table below; §8 Open questions |
| 2. Objective | §1 Objective and scope |
| 3. Requirements | §3 Requirements |
| 4. Acceptance Criteria | §7 Acceptance criteria |
| 5. Current State Analysis | §2 Current state (baseline) |
| 6. Proposed Design | §4 Design |
| 7. Architecture Impact | Not present in this document |
| 8. API / MCP Contract | Not present in this document |
| 9. Security Impact | §5 Risks |
| 10. Failure Scenarios | Not present in this document |
| 11. Testing Strategy | §6 Checks |
| 12. Implementation Record | [implementation-plan.md](implementation-plan.md) |
| 13. Verification Evidence | [traceability.md](traceability.md) |
| 14. Deviations | [traceability.md](traceability.md) |
| 15. References | the header table below |

---


| Item | Value |
|---|---|
| Task | TASK-011 |
| GitHub issue | [#33](https://github.com/Aditya1224/github-mcp-server/issues/33) |
| Feature | [Documentation](../overviews/documentation.md) |
| Status | Verified |
| Version | 0.2 |
| Date | 2026-12-15 |
| Related | [Implementation plan](implementation-plan.md) · [Traceability](traceability.md) · [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft, from the engineering governance assessment of 2026-12-15 (recommendations G1–G5, G8, GOV-05, CX-04 to CX-06) |
| 0.2 | 2026-12-16 | Approved by the owner; OQ-01 to OQ-06 as proposed |

This document holds design only (current rules, sdd-workflow §7).

## 1. Objective and scope

### 1.1 Objective
Make the SDD process enforceable, proportionate to risk, and recoverable by a new Claude Code session from the repository and GitHub alone. Remove the duplication the assessment found. No code changes.

### 1.2 In scope
| ID | Item | Assessment ref |
|---|---|---|
| S1 | `CLAUDE.md` at the repository root: session-start procedure, where each kind of information lives, approval gates. No system facts. | G1, GOV-02 |
| S2 | `sdd-workflow.md`: one task `SDD.md` per task from TASK-012 on; risk tiers; gates; append-only progress log (including failed runs), approvals log and scope-change log; branch-deletion rule; number reservation only when stories run in parallel | G2–G5, GOV-01, GOV-03 to GOV-07, CX-02, CX-03, CX-09 |
| S3 | `testing-standards.md`: failed runs stay visible in the progress log, with the fix and the retest | GOV-05 |
| S4 | One template `sdd/templates/task-sdd-template.md` replaces the three templates | G8, CX-01 |
| S5 | Full ADR text only in `architecture-decisions.md`; `SDD.md` §8 keeps the index with links | CX-05, GOV-08 |
| S6 | One ID per weakness: `ARCH-nn` for anything to fix; `Lnn` only for accepted, by-design limitations; the risk register keyed by source ID instead of `R-nn` | CX-04 |
| S7 | Remove `.claude/arch-snapshot.md`; `CLAUDE.md` replaces its orientation role | CX-06 |

### 1.3 Out of scope
- Java source, `pom.xml`, `application.yml` and CI. The CI items GOV-09 to GOV-12 are a later task.
- Agent and skill slimming (G7), the feature-overview open items (CX-07), and a `SessionStart` hook (G9).
- Merged story folders TASK-002 to TASK-010. They stay unchanged as dated records.

## 2. Current state (baseline)
- **Task documents:** each task has three files. Approvals are given in chat only; all 21 merged PRs show no recorded review.
- **Progress and failures:** progress is written at the end of a task, and failed runs are not recorded.
- **Instructions:** there is no `CLAUDE.md`. The rule "ask before deleting a branch" exists only in a personal memory file outside the repository.
- **Decisions:** the ADR text is in `SDD.md` §8.2–§8.3, and a summary is in the decision register.
- **Weaknesses:** limitations `L3`–`L22` duplicate findings, for example L8 and ARCH-10. Risks `R-01` to `R-10` repeat both.
- **Snapshot:** `.claude/arch-snapshot.md` repeats `SDD.md` facts.

## 3. Requirements

| ID | Requirement | Scope |
|---|---|---|
| FR-01 | `CLAUDE.md` defines a session-start procedure: branch, status, stashes, recent commits; the task `SDD.md` from the branch name; the issue and PR through `gh`; the progress log compared with `git log`; a status summary before any work. Uncommitted work is never discarded. | S1 |
| FR-02 | `CLAUDE.md` lists where each kind of information lives and the approval gates, and links the rules instead of restating them | S1 |
| FR-03 | `sdd-workflow.md` defines tiers 1–3 with the sections and gates each needs. Design approval covers the plan's steps; approval is also required for requirement changes, deviations, deletions, `pom.xml`, `application.yml` and CI changes, PR merge and release. | S2 |
| FR-04 | Every new task `SDD.md` has append-only logs. The progress log has one row per step, commit and test run, including failures. The approvals log has date, gate, what and who. The scope-change log has the change and the requirements updated. | S2, S3, S4 |
| FR-05 | Work outside the approved requirements stops, is asked for, and is then recorded as a requirement change, not as a deviation | S2 |
| FR-06 | Before an admin merge, the owner's approval is recorded as a PR comment that quotes it, and in the approvals log | S2 |
| FR-07 | Branches are deleted only after the release to `main` and only with the owner's approval, and the rule lives in `sdd-workflow.md` | S2 |
| FR-08 | One template, `task-sdd-template.md`, with sections marked by tier; the three old templates are removed | S4 |
| FR-09 | AD-01 and AD-02 full text exist only in `architecture-decisions.md`; `SDD.md` §8 has the index, one-line decisions and links | S5 |
| FR-10 | Every weakness has one ID: `ARCH-nn` where a finding exists or is created (L20 becomes ARCH-30), `L4`, `L14`, `L22` stay as accepted limitations; `R-nn` IDs are removed and the risk register cites the source ID. Retired numbers are listed in `SDD.md` Appendix B. | S6 |
| FR-11 | `.claude/arch-snapshot.md` is removed and nothing links to it | S7 |
| NFR-01 | No stale state; every link and section reference resolves; only `CLAUDE.md`, `.claude/rules/`, `sdd/` and `docs/` change | all |

## 4. Design

### 4.1 Tiers and gates (S2)
| Tier | Typical change | Task `SDD.md` sections | Gate A: design | Extra |
|---|---|---|---|---|
| 1 | Bug fix, small docs fix | Problem, scope, baseline, requirements, tests, logs | Owner OK, logged | — |
| 2 | Feature, tool change | Plus design, impact (regression-impact-analysis skill), plan | Logged approval | Baseline tests for shared code |
| 3 | Architecture, security, shared code, new dependency | All sections, ADR, threat analysis | Logged approval; ADR accepted | Security checks |

Gate B is the merge to `develop`: CI green, plus a PR approval comment. Gate C is the release to `main`: CI green.

### 4.2 Where information lives (CLAUDE.md table)
| Information | Place |
|---|---|
| Requirement as asked | GitHub issue |
| Approved requirements, design, plan, progress, approvals, evidence, deviations | Task `SDD.md` |
| Code change | Git; the task `SDD.md` lists commit IDs only |
| Review, CI result, merge state | GitHub PR (linked) |
| Current architecture | `sdd/SDD.md` |
| Decisions | `sdd/architecture/architecture-decisions.md` |
| Findings, status, roadmap | `sdd/architecture-review.md` |

### 4.3 Weakness IDs (S6)
| Old | New | Reason |
|---|---|---|
| L3, L5 | ARCH-20 | Same weakness |
| L7 | ARCH-15 | Same |
| L8, L21 | ARCH-10 | Same (L21 is part of the validator finding) |
| L9 | ARCH-22 | Same |
| L10 | ARCH-14 | Same |
| L12 | ARCH-16 | Same |
| L16 | ARCH-18 | Same |
| L18 | ARCH-09 | Same |
| L20 | **ARCH-30** (new, Low) | Verified defect with no finding |
| L4, L14, L22 | unchanged | Accepted by design or residual; nothing to fix |
| R-01 to R-10 | removed | Each row cites its source (ARCH, L, threat model §5.6, §6.1) |

## 5. Risks
| Risk | Mitigation |
|---|---|
| A rule change contradicts another rule, the agent or a skill | Search the rules, agent and skills for the old wording; listed in the step report |
| Renumbering breaks references | Cross-reference and link checks; Appendix B lists the retired numbers |
| Logs become noisy | One row per step, commit or test run; no narrative |

## 6. Checks
| ID | Check |
|---|---|
| T-DOC-01 | No stale state in the changed documents |
| T-DOC-02 | No finding status outside the review |
| T-DOC-03 | `L3, L5, L7–L10, L12, L16, L18, L20, L21` and `R-01`–`R-10` appear nowhere outside Appendix B and frozen story folders |
| T-DOC-04 | Every link and every system-SDD section reference resolves |
| T-DOC-05 | AD-01 and AD-02 decision text appears in one document only |
| T-CONT-01 | Continuity: a fresh read-only subagent given only `CLAUDE.md`, the repository and `gh` states the task, its last step and its next step correctly (OQ-06) |
| T-REG-01 | `./mvnw test` and CI pass |

## 7. Acceptance criteria
| AC | Criterion | Check |
|---|---|---|
| AC-01 | A new session can state the active task, its last step and its next step from the repository and GitHub alone | T-CONT-01 |
| AC-02 | New tasks need one task file; approvals and test runs, including failures, are logged in it | FR-04, FR-08; diff review |
| AC-03 | Each decision text exists once; each weakness has one ID | T-DOC-03, T-DOC-05 |
| AC-04 | No broken links; no stale state | T-DOC-01, T-DOC-02, T-DOC-04 |

## 8. Open questions
| ID | Question | Proposed answer | Decision |
|---|---|---|---|
| OQ-01 | Which format does TASK-011 itself use? | The current three files; the single-file rule applies from TASK-012 | As proposed (owner, 2026-12-16) |
| OQ-02 | Approvals during TASK-011 | The new gate model: this design approval covers the steps; stop only for requirement changes, deviations, deletions, PR merge and release | As proposed (owner, 2026-12-16) |
| OQ-03 | Weakness IDs as in §4.3, with L20 as new finding ARCH-30 | Yes | As proposed (owner, 2026-12-16) |
| OQ-04 | Reserve ARCH-30 with a separate PR? | No: no other story is in progress; the new rule (S2) needs reservation only for parallel stories | As proposed (owner, 2026-12-16) |
| OQ-05 | Who records the merge approval on the PR (FR-06)? | Claude posts it from your GitHub account, quoting your words and the date, only after you approve in the session | As proposed (owner, 2026-12-16) |
| OQ-06 | Verify continuity (T-CONT-01) with a fresh read-only subagent? | Yes, once, in the verification step | As proposed (owner, 2026-12-16) |
