# Traceability: TASK-003, CI and repository hygiene

| Item | Value |
|---|---|
| Task | TASK-003 |
| GitHub issue | [#7](https://github.com/Aditya1224/github-mcp-server/issues/7) |
| Branch | `feature/task003-ci-and-hygiene` |
| Pull request | To be opened in plan step 3 (description contains `Closes #7`) |
| Commits | To be added per plan step |
| Status | Not started |
| Related | [Feature SDD](SDD.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Workflow runs `./mvnw test` on pull requests to `develop` and `main` | FR-01, FR-02, FR-03 | Not met |
| Branch protection: check must pass, 1 approving review | FR-05 | Not met |
| Delete `HELP.md`, stop tracking `.vscode/` | FR-06 | Not met |
| Portable `.mcp.json` | FR-07 | Not met |
| AC: integration test skipped in CI | FR-03 | Not met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Change | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | §11.2 | `.github/workflows/ci.yml` | T-CI-01 | AC-01 | |
| FR-02 | §11.2 | `ci.yml` (upload on failure) | T-CI-02 | AC-02 | |
| FR-03 | §10 | `ci.yml` (`permissions`, no secrets) | T-CI-03 | AC-03 | |
| FR-04 | §11.1 | `mvnw` mode | T-CI-01 | AC-01 | |
| FR-05 | §10, OQ-02 | Branch protection setting | T-PROT-01 | AC-04 | |
| FR-06 | §11.1 | `HELP.md`, `.vscode/` | `git ls-files` | AC-05 | |
| FR-07 | OQ-01 | `.mcp.json`, `README.md` | T-MCP-01 | AC-06 | |
| NFR-04 | §1.3 | none under `src/` | T-REG-01 | AC-07 | |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 – AC-07 | Not run | |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| ARCH-19 | Remaining parts addressed: `.mcp.json` path, `HELP.md`, `.vscode/` |
| ARCH-12 | Unchanged; the integration test is skipped in CI |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| ARCH-13 slows CI by about 30 s | Later story |
