# Implementation Plan: TASK-003, CI and repository hygiene

| Item | Value |
|---|---|
| Task | TASK-003 |
| GitHub issue | [#7](https://github.com/Aditya1224/github-mcp-server/issues/7) |
| Branch | `feature/task003-ci-and-hygiene` |
| Status | **Done** (steps 0–5, each approved by the project owner, 2026-12-15) |
| Plan version | 1.0 |
| Parent documents | [Feature SDD](design.md) · [SDD.md](../../architecture/SDD.md) · [Traceability](traceability.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved |
| 1.0 | 2026-12-15 | All steps done |

## Rules for every step

### R-1. Build stays green
`./mvnw test` passes after every step.

### R-2. Existing tests are not modified
This story changes no test.

### R-3. Scope of production changes
No file under `src/`, `pom.xml` or `application.yml` changes in any step.

### R-4. Preserve existing local changes
Check `git status` before starting. `.vscode/` files stay on disk.

### R-5. Change report after every step
| Item | Content |
|---|---|
| Files changed | |
| Tests added | |
| Test result | `N tests, 0 failures` |
| Deviations | none / D-003-nn |

### R-6. Commits
One commit per step, message `TASK-003 #7 <type>: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Tests | Repository setting? |
|---|---|---|---|---|
| 0 | Pre-implementation checks | OQ-01 | | No |
| 1 | CI workflow and executable `mvnw` | FR-01 to FR-04 | T-REG-01 | No |
| 2 | Repository hygiene | FR-06, FR-07 | T-MCP-01, T-REG-01 | No |
| 3 | Pull request and CI verification | FR-01 to FR-03 | T-CI-01 to T-CI-03 | No |
| 4 | Branch protection | FR-05 | T-PROT-01 | **Yes** |
| 5 | Documentation (separate approval) | all | | No |

## Step 0: Pre-implementation checks
- Check whether Claude Code starts a project-scoped MCP server in the project folder, so that a relative JAR path in `.mcp.json` works (OQ-01).
- Confirm the owner's `gh` login has admin rights on the repository (AS-02).
- Confirm Actions are enabled for the repository (AS-01).

**Done when:** findings recorded in feature SDD §17, and OQ-01 decided.

## Step 1: CI workflow and executable `mvnw`
**Changes:** add `.github/workflows/ci.yml` as in feature SDD §11.2; `git update-index --chmod=+x mvnw`.
**Tests:** `./mvnw test` locally (T-REG-01).
**Done when:** the workflow file and mode change are committed.

## Step 2: Repository hygiene
**Changes:** delete `HELP.md`; `git rm --cached -r .vscode`; update `.mcp.json` per the OQ-01 decision; update the registration section of `README.md`.
**Tests:** T-MCP-01 from a fresh clone in a temporary folder; `./mvnw test`.
**Done when:** a fresh clone registers the server without editing a path.

## Step 3: Pull request and CI verification
- Push the branch and open the pull request to `develop` with `Closes #7`.
- T-CI-01: the `test` check runs and passes.
- T-CI-03: the Surefire report shows the integration test skipped.
- T-CI-02: on a separate throw-away branch, add a failing test, open a draft pull request, confirm the check fails and the artifact is uploaded; close the draft and delete the branch. Nothing from it is merged.

**Done when:** results recorded in feature SDD §17.

## Step 4: Branch protection
The `test` check must have run once (step 3) before it can be required.
- Apply protection to `develop` and `main` with `gh api` per the OQ-02 and OQ-03 decisions.
- T-PROT-01: read the settings back; confirm `gh pr merge` without approval is refused.

**Done when:** settings recorded in feature SDD §17.

## Step 5: Documentation
Update `sdd/SDD.md` (build and test section, ARCH-19 limitation L13), the architecture review (ARCH-19), `traceability.md`, and the `sdd-workflow` rule (CI check on every pull request).

## Follow-up tasks (not part of TASK-003)
- ARCH-13: shorten the 30-second test JVM wait, which also slows CI.
- Code coverage and static analysis in CI.
