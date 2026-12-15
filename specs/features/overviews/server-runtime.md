# Feature: Server runtime

Feature overview. Each task of this feature has its own folder `TASK-nnn/` with one `SDD.md`, created from `sdd/templates/task-sdd-template.md` (folders up to TASK-011 also hold `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Purpose | How the server process starts, logs and checks its configuration, independent of any single tool |
| MCP tools | None directly; affects all four through the STDIO channel |
| Stories | [TASK-004](../TASK-004/design.md): STDIO-safe logging and startup checks |
| Related | [SDD.md](../../architecture/SDD.md) §15.2, §13.1 · [Architecture review](../../reviews/architecture-review.md) (ARCH-01, ARCH-06, ARCH-23, ARCH-25) |
