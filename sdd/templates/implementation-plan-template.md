# Implementation Plan: TASK-nnn, <Feature title>

<!-- TEMPLATE. Copy to sdd/features/<feature>/TASK-nnn/ and rename (feature-sdd-template.md -> SDD.md, implementation-plan-template.md -> implementation-plan.md, traceability-template.md -> traceability.md). Then fix the links: change "../" to "../../../" and drop "-template" from the three sibling file names (feature-sdd-template.md -> SDD.md). Delete this comment. -->

| Item | Value |
|---|---|
| Task | TASK-nnn |
| GitHub issue | #<n> |
| Branch | `feature/task<nnn>-<short-name>` |
| Status | Draft / Approved / Done |
| Plan version | 0.1 |
| Parent documents | [Feature SDD](feature-sdd-template.md) · [SDD.md](../SDD.md) · [Traceability](traceability-template.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | YYYY-MM-DD | First draft |

## Rules for every step

### R-1. Build stays green
`./mvnw test` passes after every step.

### R-2. Existing tests are not modified
Unless the feature SDD records an approved reason.

### R-3. Scope of production changes
Only the files listed for the step. Shared classes change additively.

### R-4. Preserve existing local changes
Check `git status` before starting. Do not overwrite uncommitted work.

### R-5. Change report after every step
| Item | Content |
|---|---|
| Files changed | |
| Tests added | |
| Test result | `./mvnw test` passed, or the failures (the count is reported in the conversation, not recorded in `sdd/`) |
| Deviations | none / D-<task>-nn |

### R-6. Commits
One commit per step, message `TASK-nnn #<issue> <type>: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Tests | Shared code? |
|---|---|---|---|---|
| 0 | Pre-implementation checks and branch | | | No |
| 1 | Baseline regression tests for unaffected tools | NFR (compatibility) | | No |
| 2 | | FR-01 | | |
| n-1 | Verification | all | | No |
| n | Documentation (separate approval) | | | No |

## Step 0: Pre-implementation checks and branch
- Confirm the GitHub endpoint and parameters from the current REST reference.
- Confirm no new dependency is needed.
- Create the branch.

**Done when:** findings recorded in `traceability.md` ("Verification evidence") and, where they change the design, in the feature SDD as a decision.

## Step 1: Baseline regression tests
Pin the current endpoints, defaults and validation of every tool this change must not affect.

**Done when:** baseline tests pass before any production change.

## Step 2: <title>
**Changes:**
**Tests:**
**Done when:**

## Step n-1: Verification
- Full test suite.
- `tools/list` of the built JAR.
- Manual live checks (read-only), counts only.
- Run the `regression-impact-analysis` skill on the full diff.

## Step n: Documentation
Update `sdd/SDD.md`, `sdd/architecture/*` and the decision register to describe the system as it now is; finding status in `sdd/architecture-review.md` only; complete `traceability.md`. Do not record git, PR or issue state or test counts (sdd-workflow §7).

## Follow-up tasks (not part of TASK-nnn)
