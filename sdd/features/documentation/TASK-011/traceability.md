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

| Date | Step | Result |
|---|---|---|
| 2026-12-16 | 1 | Links resolve (28); `./mvnw test` passed |
| 2026-12-16 | 2 | Decision text in one document only (Rationale rows: SDD.md 0, register 2); links resolve; `./mvnw test` passed |
| 2026-12-16 | 3 | Retired IDs appear only in SDD Appendix B.2 and in dated change-history rows; review: 30 IDs, 16 status lines; 85 links resolve; `./mvnw test` passed |
| 2026-12-16 | 4 | `.claude/arch-snapshot.md` removed; no reference left; guide lists `CLAUDE.md` and the task SDD; links resolve; `./mvnw test` passed |

## 4. Deviations
| ID | Summary | Approved |
|---|---|---|
| D-011-01 | Plan rule R-1 lists the files that change; step 1 also edits `.claude/agents/github-mcp-architect.md` (folder diagram, template name, two section references) and `.claude/skills/regression-impact-analysis/SKILL.md` (task SDD instead of `traceability.md`), so they do not contradict the new rules. Consistency only; agent slimming (G7) stays out of scope. | Owner, 2026-12-16 |

## 5. Gaps and follow-ups
| Gap | Action |
|---|---|
| CI items GOV-09 to GOV-12, agent and skill slimming (G7), feature-overview open items (CX-07), `SessionStart` hook (G9) | Later tasks; roadmap rows added in step 3 |
