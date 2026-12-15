# Feature: Server runtime

Feature overview. Each task of this feature has its own Feature SDD `specs/features/TASK-NNN/design.md`, written to the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md) (legacy tasks up to TASK-011 also have `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Purpose | How the server process starts, logs and checks its configuration, independent of any single tool |
| MCP tools | None directly; affects all four through the STDIO channel |
| Stories | [TASK-004](../TASK-004/design.md): STDIO-safe logging and startup checks |
| Related | [SDD.md](../../architecture/SDD.md) §15.2, §13.1 · [Architecture review](../../reviews/architecture-review.md) (ARCH-01, ARCH-06, ARCH-23, ARCH-25) |
