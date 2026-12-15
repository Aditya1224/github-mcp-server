# Feature: Resilience

Feature overview. Each user story of this feature has its own folder `TASK-nnn/` with its own `SDD.md`, `implementation-plan.md` and `traceability.md`, created from `sdd/templates/` (see `.claude/rules/sdd-workflow.md` §6).

| Item | Value |
|---|---|
| Purpose | How the server behaves when GitHub or the network fails for a short time, and what it tells the client about waiting |
| MCP tools | All four, through `GitHubApiClient`; no tool contract changes |
| Stories | [TASK-006](TASK-006/SDD.md): bounded retry and `Retry-After` parsing |
| Related | [SDD.md](../../SDD.md) §3.5.3, §6 · [Architecture review](../../architecture-review.md) (ARCH-21, ARCH-24) |
