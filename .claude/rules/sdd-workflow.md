# SDD Workflow

Every change to the server follows Software Design Document (SDD) driven development. No production code is written before its design is approved. The effort scales with the risk of the change (§3). **How** documents are written (templates, metadata, IDs, compliance) is defined only in `specs/standards/SDD-DOCUMENTATION-STANDARD.md`; §11 makes reading it mandatory.

## 1. Document layout

| Path | Purpose |
|---|---|
| `CLAUDE.md` | Session-start procedure, where things live, approval gates. Holds no system facts. |
| `specs/standards/SDD-DOCUMENTATION-STANDARD.md` | **The only definition of SDD templates and documentation rules** (Main System SDD, Feature SDD, ADR) |
| `specs/architecture/SDD.md` | Main System SDD. Describes the current implementation. |
| `specs/architecture/adr/ADR-NNN-<name>.md` | **The only full record of each decision** (`ADR-NNN`, formerly `AD-nn`); index in the Main System SDD §17.1 |
| `specs/architecture/diagrams/*.md` | System, component and sequence diagrams (Mermaid) |
| `specs/reviews/architecture-review.md` | Findings (`ARCH-nn`) and roadmap. **The only place a finding's status is written, and the only list of future work.** |
| `specs/features/overviews/<feature>.md` | Feature overview: purpose, tools, links. Shared by all tasks; changes rarely. |
| `specs/features/TASK-NNN/design.md` | **The one task document (Feature SDD)**: design, plan, progress, approvals, evidence, deviations |
| `docs/` | Learning material. Explains the SDD; never the source of a fact. |

Feature SDDs of TASK-002 to TASK-011 are legacy records with a section map (standard §11.1); their plans and evidence are in `implementation-plan.md` and `traceability.md` beside them.

## 2. Lifecycle of a task

1. **Issue.** A GitHub issue exists with a task ID (`TASK-nnn`) in its title, scope and acceptance criteria.
2. **Branch.** Every task gets its own branch `feature/task<nnn>-<short-name>`, created from the latest `develop`. Never work on `develop` or `main` directly, or on another task's branch.
3. **Feature SDD.** Create `specs/features/TASK-NNN/design.md` with the Feature SDD template of the standard (§11 of this file). Choose the tier (§3). Status `Draft`.
4. **Open questions.** List them in the Feature SDD §1.1. The owner answers them; record each decision with its date.
5. **Gate A: design approval** (§4). Present the Feature SDD with its compliance result (status `In Review`); after the owner approves, status `Approved`. The approval covers every step of the plan.
6. **Implementation.** One plan step at a time. After each step: run `./mvnw test`, append a progress-log row (§5), report the change. Continue to the next step unless a gate applies.
7. **Verification.** Automated tests, then manual live checks where the tier needs them. Record dated evidence in the Feature SDD §13. Status `Implemented`.
8. **System documentation.** Update `specs/architecture/SDD.md`, diagrams and ADRs to describe the system as it now is (standard §2.2). Change `[Proposed]` to `[Implemented]` or `[Verified]`. Update finding status in `specs/reviews/architecture-review.md` only.
9. **Gate B: pull request to `develop`.** The description contains `Closes #<issue>`. The CI check `test` must pass. Branch protection requires one approving review, which a sole maintainer cannot give, so the owner's approval is recorded as a PR comment (§4) and the owner merges with `gh pr merge --admin` only when `test` is green. Add the PR link to the Feature SDD.
10. **Gate C: release to `main`.** After the owner approves the release (and, usually in the same answer, the deletion of the released task branches):
    1. Create `release/<YYYY-MM-DD>` from the latest `develop`. On it, append to the Approvals log (§1.2) of each released Feature SDD a gate C row and, where approved, a branch-deletion row, with the date and the owner's words. This branch may only append those rows (standard §5.3); it is the one exception to step 2.
    2. Open its PR to `develop`; merge it with the admin override once CI `test` is green, under the same gate C approval.
    3. Open a PR from `develop` to `main` listing `Closes #<issue>` for every task it brings; merge when CI is green. GitHub closes issues only on a merge into `main`.
11. **Branch cleanup.** After the release, delete the task branches and the release-record branch, locally and on GitHub, **only as the owner approved**.

## 3. Tiers

A tier sets the **depth** of each Feature SDD section. All 15 headings are always present; a section that does not apply says `Not applicable — <reason>` (standard §11).

| Tier | Typical change | Feature SDD depth | Extra |
|---|---|---|---|
| — | Trivial: typo, broken link, wording with no change of meaning | No Feature SDD (standard §2.3) | Issue, branch and commit message |
| 1 | Bug fix, small documentation fix | Short sections; design and contract often `Not applicable` | — |
| 2 | Feature, tool change | Full design, impact analysis (`regression-impact-analysis` skill), plan | Baseline tests before shared code changes (`testing-standards.md` §4) |
| 3 | Architecture, security, shared code (`github`, `pagination`), new dependency, `pom.xml`, `application.yml`, CI, process | Full, with threat analysis and an ADR for each decision | Security checks; decision accepted before implementation |

When in doubt, choose the higher tier.

## 4. Approval gates

| Gate | When | Evidence |
|---|---|---|
| A: design | Before any implementation | Approvals log in the Feature SDD |
| Requirement change | Any work outside the approved requirements (§6) | Scope-change log and approvals log |
| Deviation | The approved design cannot be followed | Deviation table and approvals log |
| B: merge to `develop` | CI green | PR comment quoting the owner's approval with its date, posted only after the owner approves in the session; approvals log |
| C: release to `main` | CI green | Approvals log of each released Feature SDD, written on the release-record branch (§2 step 10) |
| Always | Deleting branches or files; changing `pom.xml`, `application.yml` or CI; anything outward-facing | Approvals log (task branches deleted after a release: see §2 step 10) |

No approval is needed for each plan step or each commit inside an approved plan.

## 5. Logs in the Feature SDD

The Feature SDD has three append-only logs. Rows are added, never edited or removed.

| Log | Section | One row per | Columns |
|---|---|---|---|
| Approvals | §1.2 | Approval given | Date, gate, what was approved, by |
| Progress | §12.2 | Plan step, commit or test run, **including failures** | Date, step, what changed, commit, tests run, result |
| Scope changes | §14.1 | Requirement added, changed or removed after gate A | Date, change, requirements updated, approved by |

- A failed test run stays as its own row, followed by a row for the fix and a row for the retest.
- Commits are listed by ID only; the PR is listed by link only. Their state (merged, open) is never written: GitHub shows it.
- Never write that tests passed without having run them in this task.

## 6. Change control

- Documentation-only tasks change files under `specs/` and `docs/` (and `CLAUDE.md` or `.claude/` when the task is about the process).
- Java source, `pom.xml` and `application.yml` change only within an approved plan step.
- **Scope changes are requirement changes.** Work outside the approved requirements stops and is asked for. If approved, the requirements and acceptance criteria are updated and a scope-change row is added. A deviation is never used to add scope.
- **Deviations** (`D-<task>-nn`) record where the approved design cannot be followed, with the reason and the approval.
- A new architectural decision is written in full as an ADR file (standard §12); the Main System SDD §17.1 lists it with a link.

## 7. Parallel tasks

These rules keep branches from editing the same lines when several tasks are in progress at once.

1. **A task edits only its own folder** `specs/features/TASK-NNN/` while it is in progress.
2. **Shared documents are edited in the task's documentation step**, after updating the branch from `develop`: `specs/architecture/SDD.md`, `specs/architecture/diagrams/*`, ADRs, the feature overview. Keep those edits small.
3. **No hand-kept lists of tasks.** The `TASK-*` folders are the list.
4. **IDs that every task creates include the task number:** deviations `D-<task>-nn`. Requirement, test and acceptance IDs (`FR-001`, `TC-001`, `AC-001`) are local to the Feature SDD.
5. **Project-wide IDs** (`ADR-NNN`, `ARCH-nn`, `Lnn`): when another task is in progress, reserve the number first by merging a one-line "Proposed" entry to `develop`. When no other task is in progress, take the next free number directly.
6. **Shared code changes go in first.** If two tasks need the same change to `GitHubApiClient`, `pagination` or `pom.xml`, make it once in a small separate PR to `develop`.
7. **Update from `develop` often**, always before opening a PR, and run `./mvnw test` after every update.
8. **Resolve conflicts in the feature branch**, never in `develop`.

Existing IDs `D-01` and `D-02` (TASK-002) keep their names.

## 8. Status labels

Document statuses and statement labels (`[Implemented]`, `[Verified]`, `[Limitation]`, `[Proposed]`, `[ASSUMPTION]`, `[TBD]`) are defined in the standard §5. Never mark something `[Verified]` without runtime evidence; what is learned only by reading code is at most `[Implemented]`.

## 9. What `specs/` records, and what it never records

Defined in the standard §8.3 and §5.3: no branch, working-tree, PR or issue state, no test-suite counts, no fact written twice; finding status only in the architecture review; future work only in its roadmap; a Feature SDD is not edited after its task's merge, except to fix links when files move.

## 10. Commits and issue links

- Commit messages start with the task ID and reference the issue: `TASK-nnn #<issue> feat: ...`.
- A task ID alone is **not** a GitHub link. Always include `#<issue>`.

## 11. SDD documentation standard (mandatory)

The standard `specs/standards/SDD-DOCUMENTATION-STANDARD.md` is mandatory for every SDD. Follow this section without being reminded.

### 11.1 When it applies
Whenever the owner asks to create, prepare, generate or update an SDD, including requests worded as:
- create a feature SDD, feature specification, task design or implementation specification;
- generate an SDD from a GitHub issue;
- prepare a technical design, or document a new feature;
- update an existing feature specification;
- create or update the system architecture specification, or change the system architecture.

### 11.2 Feature SDD workflow
For a new or changed Feature SDD (`specs/features/TASK-NNN/design.md`):
1. Read the standard, in full, before writing anything. Re-read it for every SDD; do not work from memory.
2. Identify the GitHub issue number and task ID.
3. Read the issue (`gh issue view <n>` or the `get_issue` tool).
4. Read the relevant sections of the Main System SDD.
5. Inspect the relevant existing implementation.
6. Review the relevant ADRs.
7. Identify dependencies and regression risks (`regression-impact-analysis` skill for Tier 2–3).
8. Create or update `specs/features/TASK-NNN/design.md`.
9. Apply the **exact** 15-section Feature SDD template of the standard §11: every mandatory heading, with its name, in its order.
10. Validate the document against the compliance checklist of the standard §14.
11. Present it for review with the compliance result, and wait.

**Creating a Feature SDD is never approval to implement.** Application code changes only after the owner's explicit approval, recorded in the Feature SDD §1.2 (gate A).

### 11.3 Main System SDD workflow
For a system architecture specification or change (`specs/architecture/SDD.md`):
1. Read the standard.
2. Use the exact Main System SDD template of the standard §10.
3. Inspect the current implementation and the existing documentation.
4. Preserve existing valid content.
5. Change the document only for verified changes to the system, or approved corrections.
6. Validate against the standard §14 before presenting it.

### 11.4 Rules for every SDD
- Use only the templates in the standard. Never use a template from memory, from another file or from another project.
- Keep every mandatory heading; never remove, rename or reorder one. Write `Not applicable — <reason>` instead.
- Never fabricate information: unknown values are `Not documented`. Never invent dates, owners, approvals, issues, commits, PRs, test results or links.
- Report every failed or incomplete compliance check; never claim full compliance when a mandatory section is missing.
- Keep credentials out of every document.

### 11.5 Failure handling
- If the standard is missing or unreadable: **stop** the SDD work, tell the owner, and do not fall back to another template.
- If a required GitHub issue or project document cannot be accessed: report what is unavailable, do not invent its content, and ask only for the information or access needed.
