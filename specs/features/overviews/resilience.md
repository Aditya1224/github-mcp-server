# Feature: Resilience

Feature overview. Each task of this feature has its own Feature SDD `specs/features/TASK-NNN/design.md`, written to the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md) (legacy tasks up to TASK-011 also have `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Purpose | How the server behaves when GitHub or the network fails for a short time, and what it tells the client about waiting |
| MCP tools | All four, through `GitHubApiClient`; no tool contract changes |
| Stories | [TASK-006](../TASK-006/design.md): bounded retry and `Retry-After` parsing |
| Related | [SDD.md](../../architecture/SDD.md) §8.6.3, §10.5 · [Architecture review](../../reviews/architecture-review.md) (ARCH-21, ARCH-24) |
