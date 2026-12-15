# Traceability: TASK-004, STDIO-safe logging and startup checks

| Item | Value |
|---|---|
| Task | TASK-004 |
| GitHub issue | [#8](https://github.com/Aditya1224/github-mcp-server/issues/8) |
| Branch | `feature/task004-stdio-logging-startup-checks` |
| Pull request | [#17](https://github.com/Aditya1224/github-mcp-server/pull/17) (description contains `Closes #8`) |
| Commits | `10363e7` SDD, plan, traceability · `f7109db` test token and log path · `a77a53a` logs to stderr, stable log location · `0a0416e` startup validation · `2f6a022` verification evidence · documentation step (this file) |
| Status | Implemented and verified |
| Related | [Feature SDD](design.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| All log output away from stdout | FR-01, FR-02 | Met |
| Stable log file location | FR-03 | Met |
| Automated test that stdout carries only MCP messages | FR-01 (T-STDIO-01) | Met |
| Validate token present and base URL HTTPS at startup | FR-04, FR-05, FR-06 | Met |
| AC: refuses to start without `GITHUB_TOKEN`, message without token | FR-04, FR-07 | Met |
| AC: existing tools behave as before | NFR-01 | Met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | §11.2 | `logback-spring.xml` | `StdioProtocolChannelTest` (T-STDIO-01) | AC-01 | Verified |
| FR-02 | §11.2 | `logback-spring.xml` | `StdioProtocolChannelTest` (T-STDIO-02) | AC-02 | Verified |
| FR-03 | §11.1 | `application.yml` `logging.file.name` | `StdioProtocolChannelTest` (T-LOG-01) | AC-06 | Verified |
| FR-04 | §11.1 | `config/GitHubProperties` (`@NotBlank token`), `application.yml` `${GITHUB_TOKEN:}` | `GitHubPropertiesValidationTest` (T-CFG-01, T-CFG-02) | AC-03 | Verified |
| FR-05 | §11.1 | `config/GitHubProperties` (`@NotBlank`, `@Pattern` on `baseUrl`) | `GitHubPropertiesValidationTest` (T-CFG-03) | AC-04 | Implemented |
| FR-06 | §11.1 | `config/GitHubProperties` (`@DurationMin`) | `GitHubPropertiesValidationTest` (T-CFG-04) | | Implemented |
| FR-07 | §10 | fixed constraint messages | `GitHubPropertiesValidationTest` (T-CFG-05) | AC-03 | Verified |
| NFR-01 | §12 | none | `ToolContractTest`, `RepositoryToolsBaselineTest`, full suite (T-REG-01) | AC-05 | Verified |
| NFR-02 | §1.3 | `pom.xml` unchanged | diff review | | Implemented |
| NFR-03 | §11.1, RF-1 | `src/test/resources/config/application.yml` | full suite without `GITHUB_TOKEN`, CI | | Verified |
| NFR-04 | §14 | `StdioProtocolChannelTest` (no `tools/call` to GitHub) | CI | | Verified |

## 3. Acceptance criteria

Evidence: feature SDD §17.3.

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Pass | T-STDIO-01; built JAR stdout 3 of 3 lines JSON-RPC |
| AC-02 | Pass | T-STDIO-02, T-LOG-01; built JAR |
| AC-03 | Pass | T-CFG-01, T-CFG-02, T-CFG-05; built JAR without token exits with the documented message |
| AC-04 | Pass | T-CFG-03 |
| AC-05 | Pass | T-REG-01; `tools/list` identical to the previous JAR |
| AC-06 | Pass | T-LOG-01 |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| ARCH-01 | Resolved |
| ARCH-06 | Resolved |
| ARCH-23 | Resolved |
| ARCH-25 | Resolved |
| L12 | Partly resolved: validation starter used; Lombok still unused |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|
| — | None. Refinements RF-1 to RF-4 are within the approved scope (feature SDD §17.1) | Project owner, 2026-12-15 |

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| ARCH-22 application logging, ARCH-18 unused capabilities, L20 concurrent requests | Later stories |
| The running MCP client keeps the old JAR until it is rebuilt | Owner rebuilds after merge (stop the server in `/mcp` first on Windows) |
