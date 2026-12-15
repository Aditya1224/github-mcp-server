# Traceability: Issue management

| Item | Value |
|---|---|
| Task | Not yet assigned (no TASK-nnn issue exists for this feature) |
| Origin | [Issue #1](https://github.com/Aditya1224/github-mcp-server/issues/1), TASK-001 §3 MCP tools: `list_issues`, `create_issue` |
| Branch | None yet |
| Pull request | None |
| Status | **Not started.** [SDD.md](SDD.md) and [implementation-plan.md](implementation-plan.md) are empty. |
| Related | [SDD.md §8](../../SDD.md#8-mcp-tool-specifications) · [Architecture review](../../architecture-review.md) · [Repository listing traceability](../repository-listing/traceability.md) |

## 1. Origin requirements to current state

| Origin item (issue #1) | Tool | Current state | Status |
|---|---|---|---|
| Read existing GitHub Issues | `list_issues` | **[Implemented]** `RepositoryTools#listIssues`. Returns GitHub's raw JSON; one page only; includes pull requests | Partly met |
| Read existing GitHub Issues | `get_issue` | **[Implemented]** `RepositoryTools#getIssue`. Returns GitHub's raw JSON | Met, with ARCH-04 |
| Create GitHub Issues through authorized MCP tools, after human approval | `create_issue` | Not implemented | Not met |

## 2. Known gaps to address in the feature SDD

| Gap | Source | Notes |
|---|---|---|
| No pagination; results silently cut off | AD-02, ARCH-03, limitation L1 | Reuse the `pagination` package (`PageRequest`, `PageInfo`, `LinkHeader`) |
| Raw GitHub JSON, about 5 KB per issue | ARCH-04 | Add an `IssueSummary` DTO and mapper |
| Pull requests returned as issues | ARCH-08 | Confirmed live on 2026-12-15: PRs #3 and #4 appear in `list_issues` for this repository |
| Description does not mention private repositories | AD-01, ARCH-07 | |
| Default annotations advertise the tools as destructive | ARCH-02 | |
| Untrusted title and body | ARCH-05 | State it in the description |
| `create_issue` is a write tool | issue #1 §5 | Needs explicit approval flow, least-privilege token (Issues: write), and `destructiveHint` set correctly |

## 3. Requirements to design, code and tests

To be filled in when the feature SDD defines FR and NFR IDs (see `sdd/templates/traceability-template.md`).

| Requirement | Design | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|

## 4. Existing tests that cover current behaviour

| Test | Covers |
|---|---|
| `RepositoryToolsBaselineTest` | Exact endpoints, defaults and validation of `list_issues` and `get_issue` (pinned during TASK-002) |
| `ToolContractTest` | Published contract of `list_issues` and `get_issue` unchanged |

These tests pin today's behaviour. A change to `list_issues` will change them on purpose. The feature SDD must list which baseline assertions change and why.
