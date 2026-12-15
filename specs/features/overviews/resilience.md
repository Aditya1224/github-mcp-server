# Feature: Resilience

Feature overview. Each task of this feature has its own folder `TASK-nnn/` with one `SDD.md`, created from `sdd/templates/task-sdd-template.md` (folders up to TASK-011 also hold `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Purpose | How the server behaves when GitHub or the network fails for a short time, and what it tells the client about waiting |
| MCP tools | All four, through `GitHubApiClient`; no tool contract changes |
| Stories | [TASK-006](../TASK-006/design.md): bounded retry and `Retry-After` parsing |
| Related | [SDD.md](../../architecture/SDD.md) §8.6.3, §10.5 · [Architecture review](../../reviews/architecture-review.md) (ARCH-21, ARCH-24) |
