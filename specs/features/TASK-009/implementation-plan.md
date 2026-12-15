# Implementation Plan: TASK-009, Lean SDDs without state that goes stale

| Item | Value |
|---|---|
| Task | TASK-009 |
| GitHub issue | [#13](https://github.com/Aditya1224/github-mcp-server/issues/13) |
| Branch | `feature/task009-lean-sdds` |
| Status | **Approved** (project owner, 2026-12-15) |
| Plan version | 0.2 |
| Parent documents | [Feature SDD](design.md) · [Traceability](traceability.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved |

## Rules for every step
- **R-1** Documentation only: files under `sdd/`, `.claude/rules/` and `README.md`. Merged story folders (`TASK-002` to `TASK-008`) are not changed (OQ-01).
- **R-2** Content is removed or moved, never changed in meaning. Each change report lists every removed section and where its content now lives, or "stale state".
- **R-3** `./mvnw test` passes after every step (sanity).
- **R-4** One commit per step, `TASK-009 #13 docs: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Checks |
|---|---|---|---|
| 0 | Inventory (feature SDD §2.1), recorded with this draft | | |
| 1 | Rules and templates | FR-05, FR-06 | Diff review |
| 2 | `architecture-review.md` restructure | FR-02, FR-03 | T-DOC-03 (ID set before and after) |
| 3 | `SDD.md` | FR-01, FR-02, FR-04 | T-DOC-01, T-DOC-02 on `SDD.md` |
| 4 | Diagrams, decision register, feature overviews, `README.md` | FR-01, FR-02 | T-DOC-01, T-DOC-02 |
| 5 | Verification: all checks, PR with `Closes #13`, CI; traceability and this story's records | FR-07, FR-08, NFR-01 – 03 | T-DOC-01 – 05, T-REG-01 |

## Step 1
- `sdd-workflow.md`: document layout says what a story SDD holds; a new section "What `sdd/` never records" (feature SDD §5.1); step 8 puts verification evidence in `traceability.md`; finding status only in the review.
- `testing-standards.md` §5: live-check evidence in the story's `traceability.md`.
- Templates: feature SDD without §17 implementation record; traceability with "Verification evidence"; implementation plan's step "Documentation" lists what to update and what not to record.

## Step 2
Restructure the review as feature SDD §5.2. Before editing, save the list of ARCH IDs and their current status (scratchpad) for T-DOC-03.

## Step 3
Edit `SDD.md` as feature SDD §5.3.

## Step 4
Remove state and status copies from `sdd/architecture/*.md`, `sdd/features/*/SDD.md` (overviews only) and `README.md`.

## Step 5
Run T-DOC-01 to T-DOC-05 and the suite; push; PR to `develop` with `Closes #13`; CI. Fill in `traceability.md` (verification evidence section, as the new template), update this story's SDD statuses, then merge and release after approval. After the release, ask the owner before deleting the branch.
