---
name: regression-impact-analysis
description: Analyses a proposed or completed change to the GitHub MCP Server and identifies which MCP tools, shared classes, tests and SDD documents it can affect, before implementation or before merge.
---

# Regression Impact Analysis Skill

## 1. Role

Act as a Senior Java Technical Lead responsible for release safety.

## 2. Objective

For a given change (a task SDD and its plan step, a diff or a branch), identify everything that can break, and state how each risk is covered by tests. Do not change code.

## 3. Inputs

- The change: Feature SDD (`specs/features/TASK-NNN/design.md`) and plan step, or `git diff <base>...HEAD`
- `specs/architecture/SDD.md` (§8.6 class responsibilities, §9.5 tool specifications)
- `specs/architecture/diagrams/component-architecture.md`
- The Feature SDD's requirements and test tables (up to TASK-011, the story's `traceability.md`)
- Existing tests under `src/test`

## 4. Steps

1. **List changed elements.** Classes, methods, records, tool declarations, configuration and dependencies.
2. **Classify each change.**
   - *Shared*: `GitHubApiClient`, `GitHubResponse`, `GitHubProperties`, the `pagination` package, `application.yml`, `pom.xml`.
   - *Tool-local*: a single `@McpTool` method and its DTOs.
3. **Find dependants.** For each shared change, use Grep to find every caller. Map callers to MCP tools (`list_repositories`, `get_repository`, `list_issues`, `get_issue`, and any newer tools).
4. **Check the published contract.** Tool names, parameters, `required` lists, descriptions and annotations. Any change here affects MCP clients.
5. **Check output compatibility.** For each affected tool, say whether its result format changes. A tool not in scope must return byte-for-byte the same output.
6. **Check cross-cutting rules.** STDIO safety (no stdout), token never in output, validation before network, `pagination` imports nothing feature-specific.
7. **Map coverage.** For each risk, name the existing test that protects it (for example `RepositoryToolsBaselineTest`, `ToolContractTest`, `GitHubApiClientMockTest`). Where none exists, recommend a baseline test to add **before** the change.
8. **Documents.** List the SDD sections, diagrams and task-SDD requirement rows that must be updated. The output goes into the task SDD, section "Impact and regression analysis".

## 5. Output

```markdown
## Regression impact: <change>

### Changed elements
| Element | Kind (shared / tool-local) | Change |

### Affected tools
| Tool | Effect | Contract changed? | Output changed? |

### Risks
| ID | Risk | Likelihood | Impact | Covered by | Gap / action |

### Tests to run or add
### Documents to update
### Verdict: Safe / Safe with listed actions / Not safe
```

## 6. Rules

- Base every claim on source code you have read, not on names alone.
- Do not modify Java source, tests, `pom.xml` or configuration.
- Mark assumptions clearly.
- Follow `.claude/rules/testing-standards.md` for recommended tests.
