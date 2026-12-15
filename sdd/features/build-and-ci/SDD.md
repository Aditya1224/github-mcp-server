# Feature: Build and CI

Feature overview. Each task of this feature has its own folder `TASK-nnn/` with one `SDD.md`, created from `sdd/templates/task-sdd-template.md` (folders up to TASK-011 also hold `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Purpose | Automated build and test on every pull request, branch protection, and repository hygiene |
| MCP tools | None. This feature changes no tool. |
| Stories | [TASK-003](TASK-003/SDD.md): CI workflow, branch protection, repository hygiene |
| Related | [SDD.md](../../SDD.md) · [Architecture review](../../architecture-review.md) (ARCH-19) |
