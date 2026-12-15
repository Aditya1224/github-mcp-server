# CLAUDE.md

Instructions for Claude Code in this repository. This file holds procedure and pointers only. Facts about the system live in `sdd/SDD.md`; rules live in `.claude/rules/` (loaded automatically) and are not repeated here.

## 1. Start of every session

Do this before any other work, even when the request seems unrelated. Never discard, stash, reset or overwrite uncommitted work.

1. **Local state.** Run `git fetch`, `git branch --show-current`, `git status`, `git stash list` and `git log --oneline -10`. Note any staged, unstaged or untracked changes, and whether the branch exists on `origin` and is ahead of or behind it.
2. **Active task.** Take the task number from the branch name (`feature/task<nnn>-…`) and open `sdd/features/*/TASK-<nnn>/SDD.md`. Read its Status, Plan, Open questions, and the last rows of the Progress, Approvals and Scope-change logs. Tasks up to TASK-011 have no logs: their plan is in `implementation-plan.md`; commits, dated evidence and deviations are in `traceability.md`; approvals are the dated decisions in the open-questions table and the deviation table.
3. **GitHub.** `gh issue view <n>` for the task's issue, and `gh pr list --head <branch> --state all` for its PR and CI state.
4. **Compare.** Every commit in `git log origin/develop..HEAD` must appear in the progress log (old format: the commits list in `traceability.md`), and every logged commit must exist in `git log`. Report any difference, and any uncommitted change, before starting.
5. **Report, then wait.** In one short paragraph, state where the task stands: the last completed step, failing tests if any, open questions, and the next step. Then wait for the owner's instruction.

On `develop` or `main` with no task branch: report the local state and ask which task to work on.

## 2. During a task

- After each plan step: run `./mvnw test`, append a Progress-log row (including a failure, which is never removed), commit, report. Continue unless a gate applies.
- Stop and ask at every gate in `.claude/rules/sdd-workflow.md` §4. In particular: work outside the approved requirements is a **scope change**, never a deviation.
- Record every approval in the task SDD's Approvals log, with the date and the owner's words.

## 3. Where things live

| Information | Place |
|---|---|
| Requirement as asked | GitHub issue |
| Approved requirements, design, plan, progress, approvals, evidence, deviations | Task `SDD.md` |
| Code changes | Git (the task SDD lists commit IDs only) |
| Review, CI result, merge state | GitHub PR (linked from the task SDD) |
| Current architecture | `sdd/SDD.md` |
| Decisions | `sdd/architecture/architecture-decisions.md` |
| Findings, their status, roadmap | `sdd/architecture-review.md` |
| How we work | `.claude/rules/sdd-workflow.md`, `coding-standards.md`, `testing-standards.md` |

## 4. Environment notes

- The `GITHUB_TOKEN` in the environment is the read-only token used by the MCP server. Run `gh` commands that write to GitHub as `env -u GITHUB_TOKEN gh …`, so they use the owner's logged-in account.
- Merge with `gh pr merge <n> --merge --admin --match-head-commit <sha>`, only after CI `test` is green and the owner's approval is recorded (sdd-workflow §4).
- Never print the token.
