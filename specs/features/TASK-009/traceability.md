# Traceability: TASK-009, Lean SDDs without state that goes stale

| Item | Value |
|---|---|
| Task | TASK-009 |
| GitHub issue | [#13](https://github.com/Aditya1224/github-mcp-server/issues/13) |
| Branch | `feature/task009-lean-sdds` |
| Pull request | [#27](https://github.com/Aditya1224/github-mcp-server/pull/27) to `develop` |
| Commits | `85b9150` design, plan, traceability · `46bb6d1` step 1 rules and templates · `a722923` step 2 review · `8b8ff80` step 3 `SDD.md` · `b221ac0` step 4 diagrams, register, overviews, D-009-01 · step 5 traceability (this file) |
| Related | [Feature SDD](design.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Remove git state, commit hashes, PR or issue status and test counts from `sdd/` | FR-01 | Met |
| Keep each fact in one place (finding status in the review only) | FR-02, FR-03 | Met |
| Shorten story SDDs; move implementation logs out | FR-05, FR-06 (from the next story on, OQ-01) | Met |
| Keep the `sdd/` layout and the existing rules | NFR-02 | Met |
| AC: no current commit hash, PR state or test count | FR-01 | Met |
| AC: each ARCH status in one document | FR-02, FR-03 | Met |
| AC: rules and templates describe the leaner content | FR-05, FR-06 | Met |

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
| AC-01 | Met | T-DOC-01: no commit hash as current state, PR or issue state, or test count in `SDD.md`, the review, the diagrams, the overviews, the README, the rules or the templates (the only hits are the rule texts that forbid them) |
| AC-02 | Met | T-DOC-02: no finding status outside the review. T-DOC-03: the same 25 ARCH IDs before and after, each once (11 open with one status line, 14 resolved rows) |
| AC-03 | Met | Steps 1 and 4 diffs: `sdd-workflow.md` §7, `testing-standards.md` §5, the three templates |

## 3a. Verification evidence (2026-12-15)

| Check | Result |
|---|---|
| T-DOC-04 | 87 relative links in the current documents, rules and templates; none broken |
| T-DOC-05 | `SDD.md` 787 lines (was 954; limit 800, D-009-01); `architecture-review.md` 430 lines (was 861; limit 450). Changes only under `sdd/` and `.claude/rules/` |
| T-REG-01 | `./mvnw test` passed locally after steps 2, 3 and 4; CI result on the PR |

## 4. Deviations

| ID | Summary | Approved |
|---|---|---|
| D-009-01 | NFR-01: the `sdd/SDD.md` limit is raised from 700 to 800 lines. After removing all stale and duplicated content, `SDD.md` v2.0 has 787 lines of current design (tool contracts, configuration, security, error mapping); further cuts would remove design content. The review limit (450) is met. | Owner, 2026-12-15 |

## 5. Gaps and follow-ups

| Gap | Action |
|---|---|
| Merged story folders keep their implementation records (OQ-01) | None, unless the owner chooses the alternative |
| Enterprise SDD review (tool contracts, token lifecycle, quota and retry budget, observability, failure modes, trade-offs), requested during step 4 | Out of TASK-009 scope; a separate story (TASK-010), approved by the owner on 2026-12-15 |
