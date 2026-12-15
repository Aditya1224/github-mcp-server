# Feature: Repository listing

Feature overview. Each user story of this feature has its own folder `TASK-nnn/` with its own `SDD.md`, `implementation-plan.md` and `traceability.md`. A story edits only its own folder, so stories developed in parallel do not conflict (see `.claude/rules/sdd-workflow.md` §6).

| Item | Value |
|---|---|
| MCP tools | `list_repositories`, `get_repository` |
| Code | package `repository` (`RepositoryTools.java` and DTOs, since TASK-005), package `pagination` |
| Decisions | AD-01, AD-02 ([architecture decisions](../../architecture/architecture-decisions.md)) |
| Parent | [SDD.md](../../SDD.md) §8 |

## Stories

The `TASK-*` folders in this directory are the list of stories. This overview does not keep its own list, so that two stories never edit the same line here.

## Feature-wide open items

Gaps that no story has taken yet. A story that takes one moves it into its own SDD and removes it here in its documentation step.

| Gap | Source |
|---|---|
| `list_repositories` lists only owned repositories, not collaborator or organisation repositories | TASK-002 R1, R2; SDD.md L22 |
| `get_repository` accepts `..` and `.` as repository names; checks written out per tool | TASK-002 SDD §17.5, ARCH-10, L21 (TASK-008 OQ-03: left for a shared-validator story) |
| Renamed repositories (HTTP 301) fail | ARCH-14, L10 |
