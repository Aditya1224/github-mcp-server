# Feature: Issue management

Feature overview. Each user story of this feature has its own folder `TASK-nnn/` with its own `SDD.md`, `implementation-plan.md` and `traceability.md`, created from `sdd/templates/`. A story edits only its own folder, so stories developed in parallel do not conflict (see `.claude/rules/sdd-workflow.md` §6).

| Item | Value |
|---|---|
| Origin | [Issue #1](https://github.com/Aditya1224/github-mcp-server/issues/1), TASK-001 §3 MCP tools: `list_issues`, `create_issue` |
| MCP tools | `list_issues`, `get_issue` (implemented), `create_issue` (not implemented) |
| Code today | package `issue`: `IssueTools.java` (`listIssues`, `getIssue`), since TASK-005 |
| Stories | None yet. No `TASK-nnn/` folder exists. |
| Related | [SDD.md §8](../../SDD.md#8-mcp-tool-specifications) · [Architecture review](../../architecture-review.md) · [Repository listing TASK-002](../repository-listing/TASK-002/SDD.md) (pagination package to reuse) |

## 1. Origin requirements and current state

| Origin item (issue #1) | Tool | Current state | Status |
|---|---|---|---|
| Read existing GitHub Issues | `list_issues` | **[Implemented]** Returns GitHub's raw JSON; one page only; includes pull requests | Partly met |
| Read existing GitHub Issues | `get_issue` | **[Implemented]** Returns GitHub's raw JSON | Met, with ARCH-04 |
| Create GitHub Issues through authorized MCP tools, after human approval | `create_issue` | Not implemented | Not met |

## 2. Feature-wide open items

Gaps that no story has taken yet. A story that takes one moves it into its own SDD and removes it here in its documentation step.

| Gap | Source | Notes |
|---|---|---|
| No pagination; results silently cut off | AD-02, ARCH-03, L1 | Reuse the `pagination` package (`PageRequest`, `PageInfo`, `LinkHeader`) |
| Raw GitHub JSON, about 5 KB per issue | ARCH-04 | Add an `IssueSummary` DTO and mapper |
| Pull requests returned as issues | ARCH-08 | Confirmed live on 2026-12-15: PRs #3 and #4 appear in `list_issues` for this repository |
| Description does not mention private repositories | AD-01, ARCH-07 | |
| Default annotations advertise the tools as destructive | ARCH-02 | |
| Untrusted title and body | ARCH-05 | State it in the description |
| `create_issue` is a write tool | issue #1 §5 | Needs an explicit approval flow, a least-privilege token (Issues: write), and correct `destructiveHint` |

## 3. Tests that pin current behaviour

| Test | Covers |
|---|---|
| `RepositoryToolsBaselineTest` | Exact endpoints, defaults and validation of `list_issues` and `get_issue` (pinned during TASK-002) |
| `ToolContractTest` | Published contract of `list_issues` and `get_issue` |

A story that changes `list_issues` will change these on purpose. Its SDD must list which baseline assertions change and why.
