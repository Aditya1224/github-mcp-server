# CLAUDE.md

Instructions for Claude Code in this repository. This file holds procedure and pointers only. Facts about the system live in `specs/architecture/SDD.md`; rules live in `.claude/rules/` (loaded automatically) and are not repeated here.

**SDD work:** before creating or updating any SDD (Feature SDD, Main System SDD or ADR), read `specs/standards/SDD-DOCUMENTATION-STANDARD.md` and follow `.claude/rules/sdd-workflow.md` §11. The templates exist only in that standard. If it is missing, stop and tell the owner.

## 1. Start of every session

Do this before any other work, even when the request seems unrelated. Never discard, stash, reset or overwrite uncommitted work.

1. **Local state.** Run `git fetch` (read-only), `git branch --show-current`, `git status`, `git stash list` and `git log --oneline -10`. Note any staged, unstaged or untracked changes, and whether the branch exists on `origin` and is ahead of or behind it.
2. **Active task.** Take the task number from the branch name (`feature/task<nnn>-…`) and open `specs/features/TASK-<nnn>/design.md`. Read its Status, Open questions (§1.1), the last rows of the Approvals log (§1.2), the Plan (§12.1), the last rows of the Progress log (§12.2) and the Scope-change log (§14.1). Tasks up to TASK-011 are legacy records with no logs: their plan is in `implementation-plan.md`; commits, dated evidence and deviations are in `traceability.md`; approvals are the dated decisions in the open-questions table and the deviation table.
3. **GitHub.** `gh issue view <n>` for the task's issue, and `gh pr list --head <branch> --state all` for its PR and CI state.
4. **Compare.** Every commit in `git log origin/develop..HEAD` must appear in the progress log (legacy format: the commits list in `traceability.md`), and every logged commit must exist in `git log`. Report any difference, and any uncommitted change, before starting.
5. **Report, then wait.** In one short paragraph, state where the task stands: the last completed step, failing tests if any, open questions, and the next step. Then wait for the owner's instruction.

On `develop` or `main` with no task branch: report the local state and ask which task to work on.

## 2. During a task

- After each plan step: run `./mvnw test`, append a Progress-log row (including a failure, which is never removed), commit, report. Continue unless a gate applies.
- Stop and ask at every gate in `.claude/rules/sdd-workflow.md` §4. In particular: work outside the approved requirements is a **scope change**, never a deviation.
- Record every approval in the Feature SDD's Approvals log (§1.2), with the date and the owner's words.
- Staging, committing, pushing, pulling and switching branches change the repository: do them only inside an approved plan or when the owner asks.

## 3. Where things live

| Information | Place |
|---|---|
| Requirement as asked | GitHub issue |
| How documents are written (templates, metadata, IDs, compliance) | `specs/standards/SDD-DOCUMENTATION-STANDARD.md` |
| Approved requirements, design, plan, progress, approvals, evidence, deviations | Feature SDD `specs/features/TASK-NNN/design.md` |
| Code changes | Git (the Feature SDD lists commit IDs only) |
| Review, CI result, merge state | GitHub PR (linked from the Feature SDD) |
| Current architecture | `specs/architecture/SDD.md` |
| Decisions | `specs/architecture/adr/` |
| Findings, their status, roadmap | `specs/reviews/architecture-review.md` |
| How we work | `.claude/rules/sdd-workflow.md`, `coding-standards.md`, `testing-standards.md` |

## 4. Environment notes

- The `GITHUB_TOKEN` in the environment is the read-only token used by the MCP server. Run `gh` commands that write to GitHub as `env -u GITHUB_TOKEN gh …`, so they use the owner's logged-in account.
- Git uses the local installation and its configured credentials (Git Credential Manager over HTTPS). Never pass a token to a Git command. If remote authentication fails, stop and report it.
- Run Maven without the token: `env -u GITHUB_TOKEN ./mvnw test` (`GitHubApiClientIntegrationTest` is then skipped, as in CI).
- Merge with `gh pr merge <n> --merge --admin --match-head-commit <sha>`, only after CI `test` is green and the owner's approval is recorded (sdd-workflow §4).
- Never print the token.
