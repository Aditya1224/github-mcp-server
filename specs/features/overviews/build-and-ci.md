# Feature: Build and CI

Feature overview. Each task of this feature has its own Feature SDD `specs/features/TASK-NNN/design.md`, written to the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md) (legacy tasks up to TASK-011 also have `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Purpose | Automated build and test on every pull request, branch protection, and repository hygiene |
| MCP tools | None. This feature changes no tool. |
| Stories | [TASK-003](../TASK-003/design.md): CI workflow, branch protection, repository hygiene |
| Related | [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) (ARCH-19) |
