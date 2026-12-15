# Implementation Plan: TASK-005, Package by feature

| Item | Value |
|---|---|
| Task | TASK-005 |
| GitHub issue | [#9](https://github.com/Aditya1224/github-mcp-server/issues/9) |
| Branch | `feature/task005-package-by-feature` |
| Status | **Done** (steps 0–7, each approved by the project owner, 2026-12-15) |
| Plan version | 1.0 |
| Parent documents | [Feature SDD](design.md) · [SDD.md](../../architecture/SDD.md) · [Traceability](traceability.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved |
| 1.0 | 2026-12-15 | All steps done. Built JARs for T-REG-03 in separate clones, so the running MCP server did not need to be stopped. |

## Rules for every step

### R-1. Build stays green
`./mvnw test` passes after every step, locally (without `GITHUB_TOKEN`) and in CI once pushed.

### R-2. Existing tests change only as NFR-02 allows
Package, import and type-name lines, and the one startup log string (OQ-03). Nothing else.

### R-3. Move, do not change
Use `git mv`. Method bodies and annotations stay identical. One kind of change per step.

### R-4. Preserve existing local changes
Check `git status` before starting.

### R-5. Change report after every step
| Item | Content |
|---|---|
| Files changed | |
| Tests added | |
| Test result | `N tests, 0 failures` |
| Deviations | none / D-005-nn |

### R-6. Commits
One commit per step, message `TASK-005 #9 <type>: <summary>`, only after approval.

## Step overview
| Step | Title | Requirements | Tests | Moves code? |
|---|---|---|---|---|
| 0 | Pre-implementation checks and regression impact | AS-01, AS-02 | | No |
| 1 | Contract snapshot before any move | FR-01 | T-SNAP-01 | No |
| 2 | `config` → `github` | S1 | T-REG-01 | Yes |
| 3 | Split `RepositoryTools`; remove `tools` | S2 | T-SNAP-01, T-REG-01 | Yes |
| 4 | Rename the application class | S3 | T-REG-01 | Yes |
| 5 | Package-private feature classes; `PackageDependencyTest` | S4, S5 | T-ARCH-01, T-ARCH-02 | No (modifiers only) |
| 6 | Verification | all | T-REG-02, T-REG-03, CI | No |
| 7 | Documentation (separate approval) | S7 | | No |

## Step 0: Pre-implementation checks
- List every reference to `config`, `tools`, `RepositoryTools`, `GithubMcpServerApplication` in `src`, `sdd`, `.claude` (rules, skills, agent), `README.md` and `.mcp.json`.
- AS-02: confirm the repository DTOs are used only by `RepositoryTools` and same-package tests.
- Run the `regression-impact-analysis` skill.

**Done when:** findings recorded in feature SDD §17.

## Step 1: Contract snapshot
**Changes:** add `ToolSnapshotTest` and `src/test/resources/contract/tools-list.json`, generated once from the current code.
**Done when:** the snapshot test passes on the unchanged code.

## Step 2: `config` → `github`
**Changes:** `git mv` the three classes and their four test classes (`GitHubApiClient*Test`, `GitHubPropertiesValidationTest`); update `package` and `import` lines.
**Done when:** full suite and T-SNAP-01 pass.

## Step 3: Split `RepositoryTools`
**Changes:** `git mv tools/RepositoryTools.java repository/RepositoryTools.java`; move `listIssues` and `getIssue` unchanged into the new `issue/IssueTools.java`. Move `RepositoryToolsTest` to `repository/`; split `RepositoryToolsBaselineTest` into `repository/RepositoryToolsBaselineTest` (`get_repository` group) and `issue/IssueToolsBaselineTest` (`list_issues`, `get_issue` groups).
**Done when:** full suite and T-SNAP-01 pass; the baseline still has 61 tests in total.

## Step 4: Rename the application class
**Changes:** `git mv` `GithubMcpServerApplication` → `GitHubMcpServerApplication` and its test; update the class reference and the startup log string in `StdioProtocolChannelTest`.
**Done when:** full suite passes, including the process test.

## Step 5: Encapsulation and package rules
**Changes:** remove `public` from the four repository-internal classes (OQ-02); add `PackageDependencyTest`.
**Tests:** T-ARCH-01; T-ARCH-02 once with a forbidden import (not committed).
**Done when:** full suite passes.

## Step 6: Verification
- Full suite; push; open the pull request to `develop` with `Closes #9`; CI green.
- T-REG-02: `git diff -M origin/develop` reviewed and summarised in §17.
- T-REG-03: built JAR (in a separate clone) against the previous JAR.
- `regression-impact-analysis` on the full diff.

## Step 7: Documentation
Update `coding-standards.md` §2 (package table and rules), `testing-standards.md`, `sdd/SDD.md` (§5–§7 and wherever classes are named), `sdd/architecture/component-architecture.md` and the other diagrams, `README.md` (project structure), the skills and the agent, the architecture review (ARCH-15), and `traceability.md`.

## Follow-up tasks (not part of TASK-005)
- ARCH-10: one shared owner/repository validator (fits TASK-007/TASK-008).
- L7: `GitHubClient` interface.
