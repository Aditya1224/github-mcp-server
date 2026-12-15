# SDD Workflow

Every change to the server follows Software Design Document (SDD) driven development. No production code is written before its design is approved. The effort scales with the risk of the change (§3).

## 1. Document layout

| Path | Purpose |
|---|---|
| `CLAUDE.md` | Session-start procedure, where things live, approval gates. Holds no system facts. |
| `sdd/SDD.md` | System-level design. Describes the current implementation. |
| `sdd/architecture-review.md` | Findings (`ARCH-nn`) and roadmap. **The only place a finding's status is written, and the only list of future work.** |
| `sdd/architecture/architecture-decisions.md` | **The only full record of each decision** (`AD-nn`) |
| `sdd/architecture/*.md` | System, component and sequence diagrams (Mermaid) |
| `sdd/features/<feature>/SDD.md` | Feature overview: purpose, tools, links. Shared by all tasks; changes rarely. |
| `sdd/features/<feature>/TASK-nnn/SDD.md` | **The one task document**: design, plan, progress, approvals, evidence, deviations (from TASK-012; template `sdd/templates/task-sdd-template.md`) |
| `docs/` | Learning material. Explains the SDD; never the source of a fact. |

Tasks up to TASK-011 used three files per task (`SDD.md`, `implementation-plan.md`, `traceability.md`). Those folders are dated records and stay as they are.

## 2. Lifecycle of a task

1. **Issue.** A GitHub issue exists with a task ID (`TASK-nnn`) in its title, scope and acceptance criteria.
2. **Branch.** Every task gets its own branch `feature/task<nnn>-<short-name>`, created from the latest `develop`. Never work on `develop` or `main` directly, or on another task's branch.
3. **Task SDD.** Create `sdd/features/<feature>/TASK-nnn/SDD.md` from the template. Choose the tier (§3) and keep only the sections it needs. Status `Draft`.
4. **Open questions.** List them in the task SDD. The owner answers them; record each decision with its date.
5. **Gate A: design approval** (§4). Status `Approved`. The approval covers every step of the plan.
6. **Implementation.** One plan step at a time. After each step: run `./mvnw test`, append a progress-log row (§5), report the change. Continue to the next step unless a gate applies.
7. **Verification.** Automated tests, then manual live checks where the tier needs them. Record dated evidence in the task SDD. Status `Verified`.
8. **System documentation.** Update `sdd/SDD.md`, diagrams and the decision register to describe the system as it now is. Change `[Proposed]` to `[Implemented]` or `[Verified]`. Update finding status in `sdd/architecture-review.md` only. Follow §9.
9. **Gate B: pull request to `develop`.** The description contains `Closes #<issue>`. The CI check `test` must pass. Branch protection requires one approving review, which a sole maintainer cannot give, so the owner's approval is recorded as a PR comment (§4) and the owner merges with `gh pr merge --admin` only when `test` is green. Status `Done`.
10. **Gate C: release to `main`.** Open a PR from `develop` to `main` listing `Closes #<issue>` for every task it brings; merge when CI is green. GitHub closes issues only on a merge into `main`.
11. **Branch cleanup.** After the release, delete the task branch, locally and on GitHub, **only after asking the owner**.

## 3. Tiers

| Tier | Typical change | Task SDD sections | Extra |
|---|---|---|---|
| 1 | Bug fix, small documentation fix | Problem, scope, baseline, requirements, tests, logs | — |
| 2 | Feature, tool change | Tier 1 plus design, impact analysis (`regression-impact-analysis` skill), plan | Baseline tests before shared code changes (`testing-standards.md` §4) |
| 3 | Architecture, security, shared code (`github`, `pagination`), new dependency, `pom.xml`, `application.yml`, CI | All sections, ADR, threat analysis | Security checks; decision accepted before implementation |

When in doubt, choose the higher tier. A section that does not apply is deleted, or marked N/A when its absence needs explaining.

## 4. Approval gates

| Gate | When | Evidence |
|---|---|---|
| A: design | Before any implementation | Approvals log in the task SDD |
| Requirement change | Any work outside the approved requirements (§6) | Scope-change log and approvals log |
| Deviation | The approved design cannot be followed | Deviation table and approvals log |
| B: merge to `develop` | CI green | PR comment quoting the owner's approval with its date, posted only after the owner approves in the session; approvals log |
| C: release to `main` | CI green | Approvals log |
| Always | Deleting branches or files; changing `pom.xml`, `application.yml` or CI; anything outward-facing | Approvals log |

No approval is needed for each plan step or each commit inside an approved plan.

## 5. Logs in the task SDD

The task SDD has three append-only logs. Rows are added, never edited or removed.

| Log | One row per | Columns |
|---|---|---|
| Progress | Plan step, commit or test run, **including failures** | Date, step, what changed, commit, tests run, result |
| Approvals | Approval given | Date, gate, what was approved, by |
| Scope changes | Requirement added, changed or removed after gate A | Date, change, requirements updated, approved by |

- A failed test run stays as its own row, followed by a row for the fix and a row for the retest.
- Commits are listed by ID only; the PR is listed by link only. Their state (merged, open) is never written: GitHub shows it.
- Never write that tests passed without having run them in this task.

## 6. Change control

- Documentation-only tasks change files under `sdd/` and `docs/` (and `CLAUDE.md` or `.claude/` when the task is about the process).
- Java source, `pom.xml` and `application.yml` change only within an approved plan step.
- **Scope changes are requirement changes.** Work outside the approved requirements stops and is asked for. If approved, the requirements and acceptance criteria are updated and a scope-change row is added. A deviation is never used to add scope.
- **Deviations** (`D-<task>-nn`) record where the approved design cannot be followed, with the reason and the approval.
- A new architectural decision is written in full in `sdd/architecture/architecture-decisions.md`; `sdd/SDD.md` §8 lists it with a link.

## 7. Parallel tasks

These rules keep branches from editing the same lines when several tasks are in progress at once.

1. **A task edits only its own folder** `sdd/features/<feature>/TASK-nnn/` while it is in progress.
2. **Shared documents are edited in the task's documentation step**, after updating the branch from `develop`: `sdd/SDD.md`, `sdd/architecture/*`, the feature overview. Keep those edits small.
3. **No hand-kept lists of tasks.** The `TASK-*` folders are the list.
4. **IDs that every task creates include the task number:** deviations `D-<task>-nn`. Requirement, test and acceptance IDs (`FR-01`, `T-TOOL-01`, `AC-01`) are local to the task SDD.
5. **Project-wide IDs** (`AD-nn`, `ARCH-nn`, `Lnn`): when another task is in progress, reserve the number first by merging a one-line "Proposed" entry to `develop`. When no other task is in progress, take the next free number directly.
6. **Shared code changes go in first.** If two tasks need the same change to `GitHubApiClient`, `pagination` or `pom.xml`, make it once in a small separate PR to `develop`.
7. **Update from `develop` often**, always before opening a PR, and run `./mvnw test` after every update.
8. **Resolve conflicts in the feature branch**, never in `develop`.

Existing IDs `D-01` and `D-02` (TASK-002) keep their names.

## 8. Status labels

| Label | Meaning |
|---|---|
| `[Implemented]` | Exists in source code or configuration |
| `[Verified]` | Observed by running the built JAR or live calls; dated evidence in a task SDD |
| `[Limitation]` | Known weakness |
| `[Proposed]` | Not implemented |
| `[ASSUMPTION]` | Believed true but not verified in this project |
| `[TBD]` | Not yet decided |

Never mark something `[Verified]` without runtime evidence. What is learned only by reading code is at most `[Implemented]`.

## 9. What `sdd/` records, and what it never records

Design documents describe the design. State that git, GitHub or CI already hold goes stale the moment it is copied, so it is never copied.

| Kind of fact | Where it lives |
|---|---|
| Design: problem, decisions, contracts, risks, test design | Task SDD, `sdd/SDD.md`, decision register |
| Finding status (`ARCH-nn`) | `sdd/architecture-review.md` only. Other documents name the ID without a status. |
| Weaknesses | One ID each: `ARCH-nn` for anything to fix; `Lnn` in `sdd/SDD.md` §9.2 only for accepted, by-design limitations |
| Runtime evidence behind **[Verified]**; progress, test runs, approvals | The task SDD (dated); `sdd/SDD.md` states the fact and links the task |
| A task's commits, issue and PR | The task SDD, as IDs and links |
| Future work | The roadmap in `sdd/architecture-review.md` only |

**Never recorded in `sdd/`:**
- the current branch or working-tree state ("not yet merged", "uncommitted");
- PR or issue state (open, merged, closed);
- test-suite counts;
- the same fact twice: link to where it lives instead.

A task folder is a dated record. After the task's merge it is not edited.

## 10. Commits and issue links

- Commit messages start with the task ID and reference the issue: `TASK-nnn #<issue> feat: ...`.
- A task ID alone is **not** a GitHub link. Always include `#<issue>`.
