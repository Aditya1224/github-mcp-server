# Implementation Plan: TASK-011, Governance fixes

| Item | Value |
|---|---|
| Story SDD | [SDD.md](design.md) |
| Status | Verified |
| Version | 0.2 |
| Date | 2026-12-15 |

## Rules
- **R-1:** Only `CLAUDE.md`, `.claude/rules/`, `.claude/arch-snapshot.md` (removal), `sdd/` and `docs/` change.
- **R-2:** After each step, report the change and the checks. Under OQ-02, continue without asking unless a gate applies.
- **R-3:** Commits are named `TASK-011 #33 docs: …`.

## Steps
| Step | Change | Requirements |
|---|---|---|
| 0 | Issue #33, branch, story documents | — |
| 1 | `sdd-workflow.md`, `testing-standards.md`, `task-sdd-template.md` (old templates removed), `CLAUDE.md` | FR-01 to FR-08 |
| 2 | ADR text moved to `architecture-decisions.md`; `SDD.md` §8 index | FR-09 |
| 3 | Weakness IDs: `SDD.md` §9.1–§9.2, Appendix B, review (ARCH-30, and roadmap rows for the follow-ups), diagrams, overviews, README, learning guide | FR-10 |
| 4 | Remove `.claude/arch-snapshot.md`; update the learning guide's file table | FR-11 |
| 5 | Verification T-DOC-01 to T-DOC-05, T-CONT-01, T-REG-01; traceability; PR to `develop` (approval comment, merge); release to `main`; ask before deleting the branch | all |
