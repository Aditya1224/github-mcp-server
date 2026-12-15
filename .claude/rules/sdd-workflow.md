# SDD Workflow

Every change to the server follows Software Design Document (SDD) driven development. No production code is written before its design is approved.

## 1. Document layout

| Path | Purpose |
|---|---|
| `sdd/SDD.md` | System-level design. Describes the current implementation. |
| `sdd/architecture-review.md` | Review findings (`ARCH-nn`) and roadmap |
| `sdd/architecture/architecture-decisions.md` | Register of accepted decisions (`AD-nn`) |
| `sdd/architecture/*.md` | System, component and sequence diagrams (Mermaid) |
| `sdd/features/<feature>/SDD.md` | Feature design: requirements, contracts, tests, acceptance criteria |
| `sdd/features/<feature>/implementation-plan.md` | Ordered, approvable implementation steps |
| `sdd/features/<feature>/traceability.md` | Links GitHub issue → requirements → code → tests → commits |
| `sdd/templates/` | Starting point for the three feature documents |

## 2. Lifecycle of a feature

1. **Issue.** A GitHub issue exists with a task ID (`TASK-nnn`) in its title.
2. **Branch.** `feature/task<nnn>-<short-name>` from the current base branch.
3. **Feature SDD.** Copy `sdd/templates/feature-sdd-template.md`. Status `Draft`. Mark statements `[Proposed]`.
4. **Open questions.** List them in the feature SDD. The project owner answers them. Record each decision with its date.
5. **Implementation plan.** Copy `implementation-plan-template.md`. One step per reviewable change.
6. **Approval.** The owner approves the SDD and plan. Status `Approved`.
7. **Implementation.** One plan step at a time. After every step, report the change and run `./mvnw test` (see `testing-standards.md`).
8. **Verification.** Automated tests, then manual live checks. Record the evidence in the feature SDD's implementation record.
9. **Traceability.** Fill in `traceability.md`: every requirement maps to code, tests and acceptance criteria.
10. **Documentation.** Update `sdd/SDD.md`, diagrams and the decision register (separate approval). Change `[Proposed]` to `[Implemented]` or `[Verified]`.
11. **Pull request.** The PR description contains `Closes #<issue>` so GitHub links and closes the issue on merge.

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
- Deviations from the approved design are recorded in the feature SDD (`D-nn`) with the reason and the approval.
- A new architectural decision goes into `sdd/architecture/architecture-decisions.md` and `sdd/SDD.md` §2.3.
