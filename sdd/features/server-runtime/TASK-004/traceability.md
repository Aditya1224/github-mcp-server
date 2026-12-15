# Traceability: TASK-004, STDIO-safe logging and startup checks

| Item | Value |
|---|---|
| Task | TASK-004 |
| GitHub issue | [#8](https://github.com/Aditya1224/github-mcp-server/issues/8) |
| Branch | `feature/task004-stdio-logging-startup-checks` |
| Pull request | To be opened in plan step 4 (description contains `Closes #8`) |
| Commits | To be added per plan step |
| Status | Not started |
| Related | [Feature SDD](SDD.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| All log output away from stdout | FR-01, FR-02 | Not met |
| Stable log file location | FR-03 | Not met |
| Automated test that stdout carries only MCP messages | FR-01 (T-STDIO-01) | Not met |
| Validate token present and base URL HTTPS at startup | FR-04, FR-05, FR-06 | Not met |
| AC: refuses to start without `GITHUB_TOKEN`, message without token | FR-04, FR-07 | Not met |
| AC: existing tools behave as before | NFR-01 | Not met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | §11.2 | `logback-spring.xml` | T-STDIO-01 | AC-01 | |
| FR-02 | §11.2 | `logback-spring.xml` | T-STDIO-02 | AC-02 | |
| FR-03 | §11.1 | `application.yml` | T-LOG-01 | AC-06 | |
| FR-04 | §11.1 | `GitHubProperties`, `application.yml` | T-CFG-01, T-CFG-02 | AC-03 | |
| FR-05 | §11.1 | `GitHubProperties` | T-CFG-03 | AC-04 | |
| FR-06 | §11.1 | `GitHubProperties` | T-CFG-04 | | |
| FR-07 | §10 | `GitHubProperties` | T-CFG-05 | AC-03 | |
| NFR-01 | §12 | none | T-REG-01 | AC-05 | |
| NFR-03 | §11.1 | `src/test/resources/config/application.yml` | T-REG-01 in CI | | |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 – AC-06 | Not run | |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| ARCH-01 | To be resolved (logs off stdout) |
| ARCH-06 | To be resolved (startup validation) |
| ARCH-23 | To be resolved (log location) |
| ARCH-25 | To be resolved (HTTPS base URL) |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| ARCH-22, ARCH-18, L20 | Later stories |
