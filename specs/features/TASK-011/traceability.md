# Traceability: TASK-011, Governance fixes

| Item | Value |
|---|---|
| Task | TASK-011 |
| GitHub issue | [#33](https://github.com/Aditya1224/github-mcp-server/issues/33) |
| Branch | `feature/task011-governance-fixes` |
| Pull request | [#34](https://github.com/Aditya1224/github-mcp-server/pull/34) |
| Commits | `a43eb51` (step 0), `2f04711` (1), `5dbb358` (2), `de01e3c` (3), `3a81c5a` (4), step 5 commit listed in the PR |
| Related | [Story SDD](design.md) · [Implementation plan](implementation-plan.md) |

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
| AC-01 | Met | T-CONT-01, 2026-12-16: a fresh read-only subagent given only `CLAUDE.md`, the repository and `gh` named TASK-011 / #33, last step 4 and next step 5 correctly. Its four gaps (old-format records, `origin/develop`, unpushed branch, commit IDs missing here) were fixed in step 5. |
| AC-02 | Met | `task-sdd-template.md` with progress, approvals and scope-change logs; `sdd-workflow.md` §1, §5; `testing-standards.md` §4 |
| AC-03 | Met | T-DOC-05: AD-01 and AD-02 records only in `architecture-decisions.md`; T-DOC-03: retired IDs only in `SDD.md` Appendix B.2 and dated change-history rows (D-011-02) |
| AC-04 | Met | T-DOC-01, T-DOC-02 (no hits outside the rule text), T-DOC-04 (links resolve) |

## 3. Verification evidence

| Date | Step | Result |
|---|---|---|
| 2026-12-16 | 1 | Links resolve (28); `./mvnw test` passed |
| 2026-12-16 | 2 | Decision text in one document only (Rationale rows: SDD.md 0, register 2); links resolve; `./mvnw test` passed |
| 2026-12-16 | 3 | Retired IDs appear only in SDD Appendix B.2 and in dated change-history rows; review: 30 IDs, 16 status lines; 85 links resolve; `./mvnw test` passed |
| 2026-12-16 | 4 | `.claude/arch-snapshot.md` removed; no reference left; guide lists `CLAUDE.md` and the task SDD; links resolve; `./mvnw test` passed |
| 2026-12-16 | 5 | T-DOC-01 to T-DOC-05 pass; T-CONT-01 passed with four `CLAUDE.md` gaps, fixed; `./mvnw test` passed (T-REG-01); CI on the PR |
| 2026-12-16 | 5 | CI `test` on [PR #34](https://github.com/Aditya1224/github-mcp-server/pull/34) failed: the Maven wrapper could not download Maven 3.10.0 from Maven Central (`wget: Failed to fetch`); no test ran. Not caused by this change. |
| 2026-12-16 | 5 | Re-run of the same CI run, no change: `test` passed |

## 4. Deviations
| ID | Summary | Approved |
|---|---|---|
| D-011-01 | Plan rule R-1 lists the files that change; step 1 also edits `.claude/agents/github-mcp-architect.md` (folder diagram, template name, two section references) and `.claude/skills/regression-impact-analysis/SKILL.md` (task SDD instead of `traceability.md`), so they do not contradict the new rules. Consistency only; agent slimming (G7) stays out of scope. | Owner, 2026-12-16 |
| D-011-02 | Check T-DOC-03 excludes dated change-history rows in `SDD.md` (versions 1.2 and 1.5 name L12 and L20), which stay unchanged as history; and `README.md` changed (one line, L20 → ARCH-30), listed in plan step 3 but not in NFR-01. | Owner, 2026-12-16 |

## 5. Gaps and follow-ups
| Gap | Action |
|---|---|
| CI depends on downloading Maven at each run; one run failed on that download (2026-12-16) | Part of the CI readiness roadmap row (GOV-09): cache the Maven distribution |
| CI items GOV-09 to GOV-12, agent and skill slimming (G7), feature-overview open items (CX-07), `SessionStart` hook (G9) | Later tasks; roadmap rows added in step 3 |
