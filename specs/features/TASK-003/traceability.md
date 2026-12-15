# Traceability: TASK-003, CI and repository hygiene

| Item | Value |
|---|---|
| Task | TASK-003 |
| GitHub issue | [#7](https://github.com/Aditya1224/github-mcp-server/issues/7) |
| Branch | `feature/task003-ci-and-hygiene` |
| Pull request | [#14](https://github.com/Aditya1224/github-mcp-server/pull/14) (description contains `Closes #7`) |
| Commits | `d020586` SDD, plan, traceability · `3bbc394` CI workflow, executable `mvnw` · `40231d9` hygiene · `5e2c1cf` CI evidence · `1546a47` branch protection record · documentation step (this file) |
| Status | Implemented and verified |
| Related | [Feature SDD](design.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Workflow runs `./mvnw test` on pull requests to `develop` and `main` | FR-01, FR-02, FR-03 | Met |
| Branch protection: check must pass, 1 approving review | FR-05 | Met (administrators excluded, OQ-02) |
| Delete `HELP.md`, stop tracking `.vscode/` | FR-06 | Met |
| Portable `.mcp.json` | FR-07 | Met when Claude Code is started in the project folder |
| AC: integration test skipped in CI | FR-03 | Met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Change | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | §11.2 | `.github/workflows/ci.yml` | T-CI-01 | AC-01 | Verified |
| FR-02 | §11.2 | `ci.yml` (upload on failure) | T-CI-02 | AC-02 | Verified |
| FR-03 | §10 | `ci.yml` (`permissions`, no secrets) | T-CI-03 | AC-03 | Verified |
| FR-04 | §11.1 | `mvnw` mode `100755` | T-CI-01 | AC-01 | Verified |
| FR-05 | §10, OQ-02 | Branch protection on `develop` and `main` | T-PROT-01 | AC-04 | Verified |
| FR-06 | §11.1 | `HELP.md` deleted, `.vscode/` untracked | `git ls-files` | AC-05 | Implemented |
| FR-07 | OQ-01, §17.1 | `.mcp.json`, `README.md` | T-MCP-01 | AC-06 | Verified |
| NFR-04 | §1.3 | none under `src/`, `pom.xml`, `application.yml` | T-REG-01 | AC-07 | Implemented |

## 3. Acceptance criteria

Evidence: feature SDD §17.3.

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Pass | T-CI-01 on #14 |
| AC-02 | Pass | T-CI-02, throw-away draft #15, closed unmerged |
| AC-03 | Pass | T-CI-03 |
| AC-04 | Pass | T-PROT-01 |
| AC-05 | Pass | `git ls-files` lists neither `HELP.md` nor `.vscode/` |
| AC-06 | Pass, limited | T-MCP-01; works when Claude Code is started in the project folder |
| AC-07 | Pass | T-REG-01 |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| ARCH-19 | Resolved |
| ARCH-12 | Unchanged; the integration test is skipped in CI |
| ARCH-13 | Not observed on the Linux CI runner; still seen on Windows |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|
| — | None | |

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| `.mcp.json` relative path depends on Claude Code being started in the project folder | Documented in `README.md` |
| ARCH-13 (30-second test JVM wait on Windows) | Later story |
| Code coverage and static analysis in CI | Later story |
