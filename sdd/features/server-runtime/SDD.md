# Feature: Server runtime

Feature overview. Each user story of this feature has its own folder `TASK-nnn/` with its own `SDD.md`, `implementation-plan.md` and `traceability.md`, created from `sdd/templates/` (see `.claude/rules/sdd-workflow.md` §6).

| Item | Value |
|---|---|
| Purpose | How the server process starts, logs and checks its configuration, independent of any single tool |
| MCP tools | None directly; affects all four through the STDIO channel |
| Stories | [TASK-004](TASK-004/SDD.md): STDIO-safe logging and startup checks |
| Related | [SDD.md](../../SDD.md) §3.6, §7.1 · [Architecture review](../../architecture-review.md) (ARCH-01, ARCH-06, ARCH-23, ARCH-25) |
