# Feature: Issue management

Feature overview. Each task of this feature has its own Feature SDD `specs/features/TASK-NNN/design.md`, written to the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md) (legacy tasks up to TASK-011 also have `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Origin | [Issue #1](https://github.com/Aditya1224/github-mcp-server/issues/1), TASK-001 §3 MCP tools: `list_issues`, `create_issue` |
| MCP tools | `list_issues`, `get_issue` (implemented), `create_issue` (not implemented) |
| Code today | package `issue`: `IssueTools` (`listIssues`, `getIssue`) since TASK-005; `IssueMapper`, `IssueSummary`, `IssueDetail`, `IssuePage` (package-private) since TASK-007 |
| Stories | The Feature SDDs under `../TASK-*/` that name this feature |
| Related | [SDD.md §4](../../architecture/SDD.md#94-input-and-output-contracts) · [Architecture review](../../reviews/architecture-review.md) · [Repository listing TASK-002](../TASK-002/design.md) (the standard the issue tools follow) |

## 1. Origin requirements and current state

| Origin item (issue #1) | Tool | Current state | Status |
|---|---|---|---|
| Read existing GitHub Issues | `list_issues` | **[Verified]** Paginated per AD-02 (default 30, maximum 35, `hasNextPage`), compact items, pull requests removed (TASK-007) | Met |
| Read existing GitHub Issues | `get_issue` | **[Verified]** Compact result with body; a pull request number is rejected (TASK-007) | Met |
| Create GitHub Issues through authorized MCP tools, after human approval | `create_issue` | Not implemented | Not met |

## 2. Feature-wide open items

Gaps that no story has taken yet. A story that takes one moves it into its own SDD and removes it here in its documentation step.

| Gap | Source | Notes |
|---|---|---|
| `create_issue` is a write tool | issue #1 §5 | Needs an explicit approval flow, a least-privilege token (Issues: write), and correct `destructiveHint` |
| `state` is a free string in the schema | SDD §9.5 | The allowed values are only in the description, not a schema `enum` |
| Owner and repository checks written out per tool; lenient owner regex | ARCH-10 | Shared with `get_repository`; pinned by B-LI-10 and B-GI-07 |

## 3. Tests that pin current behaviour

| Test | Covers |
|---|---|
| `issue/IssueToolsBaselineTest` | Endpoints, defaults and validation of `list_issues` and `get_issue` (pinned in TASK-002, changed on purpose by TASK-007 as listed in its SDD §14.2) |
| `issue/IssueToolsTest`, `issue/IssueMapperTest` | Paging, pull-request removal and rejection, compact results (TASK-007) |
| `issue/IssueToolContractTest`, `ToolSnapshotTest` | Published contract of `list_issues` and `get_issue` |

A story that changes these tools must list which existing assertions change and why.
