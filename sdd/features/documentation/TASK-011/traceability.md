# Traceability: TASK-011, Governance fixes

| Item | Value |
|---|---|
| Task | TASK-011 |
| GitHub issue | [#33](https://github.com/Aditya1224/github-mcp-server/issues/33) |
| Branch | `feature/task011-governance-fixes` |
| Pull request | Opened in plan step 5 |
| Commits | Added per plan step |
| Related | [Story SDD](SDD.md) · [Implementation plan](implementation-plan.md) |

## 1. Requirements to documents and checks
| Requirement | Documents | Check |
|---|---|---|
| FR-01, FR-02 | `CLAUDE.md` | T-CONT-01 |
| FR-03 to FR-07 | `.claude/rules/sdd-workflow.md`, `testing-standards.md` | Diff review |
| FR-08 | `sdd/templates/` | Diff review |
| FR-09 | `architecture-decisions.md`, `SDD.md` §8 | T-DOC-05 |
| FR-10 | `SDD.md`, review, diagrams, overviews, README, guide | T-DOC-03 |
| FR-11 | `.claude/arch-snapshot.md`, guide | T-DOC-04 |
| NFR-01 | all | T-DOC-01, T-DOC-02, T-DOC-04 |

## 2. Acceptance criteria
| AC | Result | Evidence |
|---|---|---|
| AC-01 – AC-04 | Not run | |

## 3. Verification evidence

## 4. Deviations
| ID | Summary | Approved |
|---|---|---|

## 5. Gaps and follow-ups
| Gap | Action |
|---|---|
| CI items GOV-09 to GOV-12, agent and skill slimming (G7), feature-overview open items (CX-07), `SessionStart` hook (G9) | Later tasks; roadmap rows added in step 3 |
