# SDD Workflow

Every change to the server follows Software Design Document (SDD) driven development. No production code is written before its design is approved.

## 1. Document layout

| Path | Purpose |
|---|---|
| `sdd/SDD.md` | System-level design. Describes the current implementation. |
| `sdd/architecture-review.md` | Review findings (`ARCH-nn`) and roadmap. **The only place a finding's status is written.** |
| `sdd/architecture/architecture-decisions.md` | Register of accepted decisions (`AD-nn`) |
| `sdd/architecture/*.md` | System, component and sequence diagrams (Mermaid) |
| `sdd/features/<feature>/SDD.md` | Feature overview: tools, origin, feature-wide open items. Shared by all stories; changes rarely. |
| `sdd/features/<feature>/TASK-nnn/SDD.md` | Story design only: problem, scope, requirements, decisions, contracts, risks, test design, acceptance criteria, open questions. No implementation log. |
| `sdd/features/<feature>/TASK-nnn/implementation-plan.md` | Ordered, approvable implementation steps for the story |
| `sdd/features/<feature>/TASK-nnn/traceability.md` | Links the story's GitHub issue → requirements → code → tests → commits, and holds its verification evidence and deviations |
| `sdd/templates/` | Starting point for the three feature documents |

## 2. Lifecycle of a feature

1. **Issue.** A GitHub issue exists with a task ID (`TASK-nnn`) in its title.
2. **Branch.** Every task gets its own branch `feature/task<nnn>-<short-name>`, created from the latest `develop`. Never work on `develop` or `main` directly, or on another task's branch.
3. **Story folder and SDD.** Create `sdd/features/<feature>/TASK-nnn/` and copy the three templates into it (follow the note at the top of each template). Status `Draft`. Mark statements `[Proposed]`.
4. **Open questions.** List them in the feature SDD. The project owner answers them. Record each decision with its date.
5. **Implementation plan.** Copy `implementation-plan-template.md`. One step per reviewable change.
6. **Approval.** The owner approves the SDD and plan. Status `Approved`.
7. **Implementation.** One plan step at a time. After every step, report the change and run `./mvnw test` (see `testing-standards.md`).
8. **Verification.** Automated tests, then manual live checks. Record the runtime evidence (what was observed, live counts and sizes, date) in the story's `traceability.md`, section "Verification evidence". For the test suite, link the PR: its CI check shows the result.
9. **Traceability.** Fill in `traceability.md`: every requirement maps to code, tests and acceptance criteria. Record only facts that do not change: issue and PR **links**, IDs and commit hashes. Do **not** record GitHub state (open, merged, closed, merge commit); the links show it. `traceability.md` is complete when the story's PR is approved and is **not edited after the merge**. Housekeeping PRs are not recorded in it.
10. **Documentation.** Update `sdd/SDD.md`, diagrams and the decision register (separate approval) to describe the system as it now is. Change `[Proposed]` to `[Implemented]` or `[Verified]`. Update finding status in `sdd/architecture-review.md` only. Follow §7.
11. **Pull request to `develop`.** The PR description contains `Closes #<issue>` so GitHub links the issue. The CI check `test` (`.github/workflows/ci.yml`) must pass, and branch protection requires 1 approving review. Working alone, the owner merges with `gh pr merge --admin`, and only when `test` is green.
12. **Release to `main`.** After the task is merged into `develop`, open a PR from `develop` to `main` whose description lists `Closes #<issue>` for every task it brings. GitHub closes issues automatically only on a merge into the default branch (`main`); closing keywords in commits or in PRs to `develop` do not close them.

## 3. Status labels

| Label | Meaning |
|---|---|
| `[Implemented]` | Exists in source code or configuration |
| `[Verified]` | Observed by running the built JAR or live calls |
| `[Limitation]` | Known weakness |
| `[Proposed]` | Not implemented |

Never mark something `[Verified]` without runtime evidence.

## 4. Commits and issue links

- Commit messages start with the task ID and reference the issue number: `TASK-002 #2 feat: ...`.
- A task ID alone (`TASK-002`) is **not** a GitHub link. Always include `#<issue>`.

## 5. Change control

- Documentation-only tasks change files under `sdd/` only.
- Java source, `pom.xml` and `application.yml` change only within an approved plan step.
- Deviations from the approved design are recorded in the story's `traceability.md` (`D-<task>-nn`, see §6) with the reason and the approval; the story SDD names them by ID where the design changes.
- A new architectural decision goes into `sdd/architecture/architecture-decisions.md` and `sdd/SDD.md` §2.3.

## 6. Parallel stories (avoiding merge conflicts)

Several people may work on different stories at the same time, including stories of the same feature. These rules keep their branches from editing the same lines.

1. **A story edits only its own folder** `sdd/features/<feature>/TASK-nnn/` while it is in progress. Its `traceability.md` belongs to that story alone, so two stories never edit the same traceability file.
2. **Shared documents are edited only in the story's last step** (documentation), after updating the branch from `develop`: `sdd/SDD.md`, `sdd/architecture/*`, the feature overview `sdd/features/<feature>/SDD.md`. Keep those edits small.
3. **No hand-kept lists of stories.** The `TASK-*` folders are the list. Do not add a story index table that every story must edit.
4. **IDs that every story creates include the task number:** deviations `D-<task>-nn` (for example `D-003-01`). Requirement, test and acceptance IDs (`FR-01`, `T-TOOL-01`, `AC-01`) are already local to the story's own SDD.
5. **Project-wide IDs are reserved first.** A new `AD-nn`, `ARCH-nn` or limitation `Lnn` is claimed by merging a one-line "Proposed" entry to `develop` before writing the full text, so two stories cannot take the same number.
6. **Shared code changes go in first.** If two stories need the same change to `GitHubApiClient`, `pagination` or `pom.xml`, make it once in a small separate PR to `develop`; both stories then update from `develop`.
7. **Update from `develop` often**, at least daily and always before opening a PR, and run `./mvnw test` after every update.
8. **Resolve conflicts in the feature branch**, never in `develop`. Keep both sides of a code conflict unless you understand the other change; ask its author about a conflict in a shared document.

Existing IDs `D-01` and `D-02` (TASK-002) keep their names.

## 7. What `sdd/` records, and what it never records

Design documents describe the design. State that git, GitHub or CI already hold goes stale the moment it is copied, so it is never copied (TASK-009).

| Kind of fact | Where it lives |
|---|---|
| Design: problem, decisions, contracts, risks, test design | Story SDD, `sdd/SDD.md`, decision register |
| Finding status (`ARCH-nn`: open, partly resolved, resolved) | `sdd/architecture-review.md` only. Other documents name the ID without a status. |
| Open limitations (`Lnn`) | `sdd/SDD.md` §15, with their `ARCH-nn` reference. A resolved limitation is removed. |
| Runtime evidence behind **[Verified]** | The story's `traceability.md` (dated); `sdd/SDD.md` states the fact and links the story |
| A story's commits, issue and PR links | The story's `traceability.md` |
| Future work | The roadmap in `sdd/architecture-review.md` only |

**Never recorded in `sdd/`:**
- the current commit, branch or working-tree state ("not yet merged", "uncommitted", "branch analysed");
- PR or issue state (open, merged, closed);
- test-suite counts or pass/fail results (CI shows them on the PR);
- the same fact twice: link to where it lives instead.

A story folder is a dated record. After the story's merge it is not edited, so its contents do not count as current state.
