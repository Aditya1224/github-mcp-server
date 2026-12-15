# Feature: Repository listing

Feature overview. Each task of this feature has its own Feature SDD `specs/features/TASK-NNN/design.md`, written to the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md) (legacy tasks up to TASK-011 also have `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| MCP tools | `list_repositories`, `get_repository` |
| Code | package `repository` (`RepositoryTools.java` and DTOs, since TASK-005), package `pagination` |
| Decisions | AD-01, AD-02 ([architecture decisions](../../architecture/SDD.md#17-architecture-decisions)) |
| Parent | [SDD.md](../../architecture/SDD.md) §4 |

## Stories

The Feature SDDs under `../TASK-*/` that name this feature are the list of stories. This overview does not keep its own list, so that two stories never edit the same line here.

## Feature-wide open items

Gaps that no story has taken yet. A story that takes one moves it into its own SDD and removes it here in its documentation step.

| Gap | Source |
|---|---|
| `list_repositories` lists only owned repositories, not collaborator or organisation repositories | TASK-002 R1, R2; SDD.md L22 |
| `get_repository` accepts `..` and `.` as repository names; checks written out per tool | TASK-002 SDD §17.5, ARCH-10 (TASK-008 OQ-03: left for a shared-validator story) |
| Renamed repositories (HTTP 301) fail | ARCH-14 |
