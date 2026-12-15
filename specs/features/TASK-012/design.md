# TASK-012: SDD documentation standard, templates and Claude Code enforcement

| Field | Value |
|---|---|
| Document Title | TASK-012: SDD documentation standard, templates and Claude Code enforcement |
| Document Type | Feature SDD |
| Document ID | SDD-TASK-012 |
| Version | 1.1 |
| Status | Implemented |
| Created Date | 2026-12-16 |
| Last Updated | 2026-12-16 |
| Author/Owner | Aditya1224 |
| Related Issues | [#36](https://github.com/Aditya1224/github-mcp-server/issues/36) |
| Related ADRs | [ADR-001](../../architecture/adr/ADR-001-repository-access-scope.md), [ADR-002](../../architecture/adr/ADR-002-client-controlled-pagination.md) (moved, not changed) |
| Tier | 3 (process, all documentation) |
| Branch | `feature/task012-sdd-documentation-standard` |
| Pull Request | [#37](https://github.com/Aditya1224/github-mcp-server/pull/37) |

## 1. Document Control and Metadata

### 1.1 Open questions
All were answered by the owner's approval of the Phase 1 proposal on 2026-12-16 ("approved"), which accepted the recommendation of each.

| ID | Question | Proposed answer | Decision (owner, date) |
|---|---|---|---|
| C1 | Align merged task SDDs, which sdd-workflow §9 freezes? | Move them; add a metadata block and a section map only; bodies unchanged ("Legacy, mapped") | Accepted, Aditya1224, 2026-12-16 |
| C2 | Where do Plan, Open questions and the three logs go in a 15-section template? | Open questions and approvals in §1; plan and progress in §12; scope changes and deviations in §14 | Accepted, 2026-12-16 |
| C3 | All 15 sections mandatory, while tiers allowed deleting sections | Tiers set depth only; all headings stay; trivial changes need no Feature SDD | Accepted, 2026-12-16 |
| C4 | New ID formats against existing IDs used in tests | New format for new documents only; legacy IDs never renumbered; `AD-01`/`AD-02` become `ADR-001`/`ADR-002` with a "Formerly" row | Accepted, 2026-12-16 |
| C5 | `RepositoryTools.java:32` comment names `sdd/` | Change the comment path only (no behaviour change) | Accepted, 2026-12-16 |
| C6 | Flat `features/TASK-NNN/` leaves no place for feature overviews | `specs/features/overviews/<feature>.md`; legacy `implementation-plan.md` and `traceability.md` stay beside `design.md` | Accepted, 2026-12-16 |
| C7 | Move coding and testing standards to `specs/development/`? | No: they stay in `.claude/rules/`, which Claude Code loads automatically; no `specs/development/` | Accepted, 2026-12-16 |
| C8 | Automatic `git fetch` at session start; Git and Maven in the owner's terminal | Read-only `git fetch` stays allowed; Claude runs Git with the local installation and Git Credential Manager, and Maven without `GITHUB_TOKEN` | Accepted, 2026-12-16 |
| C9 | This work's own process | TASK-012 with issue, branch and this document; Tier 3 | Accepted, 2026-12-16 |
| C10 | Document owner | `Aditya1224` (repository owner and Git user) | Accepted, 2026-12-16 |

### 1.2 Approvals log
| Date | Gate | What was approved | By |
|---|---|---|---|
| 2026-12-16 | A: design | The Phase 1 proposal (inventory, target structure, standard contents, both templates, alignment matrix, enforcement changes, file lists, risks) with every recommendation C1–C9; Phase 2 implementation; creating issue #36 and this branch; local commits per step. Owner's words: "approved". Not approved: push, pull request, merge. | Aditya1224 |
| 2026-12-16 | Outward-facing | Push of this branch to `origin` and a pull request to `develop` ("Closes #36"). Owner's words: "yes" (to: push the branch and open a pull request to `develop`). Not approved: merge. | Aditya1224 |
| 2026-12-16 | B: merge to `develop` | Merge of [#37](https://github.com/Aditya1224/github-mcp-server/pull/37) into `develop` after CI `test` passes on its head commit. Owner's words: "yes" (to: merge PR #37 into `develop`). | Aditya1224 |
| 2026-12-16 | C: release to `main` | Release of `develop` to `main` in [#38](https://github.com/Aditya1224/github-mcp-server/pull/38) after CI `test` passed on `ad34f0b`. Owner's words (selected): "Update local develop, Release to main, Delete task branch". Also recorded in the [PR #38 comment](https://github.com/Aditya1224/github-mcp-server/pull/38#issuecomment-7748844165). Row appended after the merge by TASK-013 (standard §5.3). | Aditya1224 |
| 2026-12-16 | Always: deleting branches | Deletion of `feature/task012-sdd-documentation-standard`, locally and on GitHub, after the release. Owner's words: as in the row above. Row appended after the merge by TASK-013 (standard §5.3). | Aditya1224 |

## 2. Objective
The documentation had no single standard: the Main System SDD, ten task SDDs (four different layouts) and the architect agent each followed their own structure, and a new task SDD template existed beside them. Claude Code had no rule that made it read a template before writing an SDD.

Afterwards there is one standard, `specs/standards/SDD-DOCUMENTATION-STANDARD.md`, holding the only Main System SDD, Feature SDD and ADR templates; every SDD is aligned with it or mapped to it; and the project rules make Claude Code read and apply it for every SDD request without a reminder.

| ID | In scope |
|---|---|
| S1 | The standard: metadata, headings, writing, IDs, traceability, diagrams, statuses, templates, compliance checklist |
| S2 | Move `sdd/` to `specs/` (architecture, ADRs, diagrams, features, overviews, reviews) with history kept |
| S3 | Restructure the Main System SDD to the 19-section template without losing content |
| S4 | Split the decision register into ADR files |
| S5 | Metadata block and section map for the ten legacy task SDDs |
| S6 | Enforcement in `.claude/rules/sdd-workflow.md`, `CLAUDE.md`, the architect agent and the skills; remove template copies |
| S7 | Update every link and path reference, including one Java comment |

**Out of scope:** application behaviour, tests, `pom.xml`, `application.yml`, CI; rewriting the bodies of legacy task SDDs; a CI check of SDD headings (proposed for the roadmap).

## 3. Requirements
| ID | Requirement | Source | Priority |
|---|---|---|---|
| FR-001 | One standard defines metadata, headings, writing, identifiers, traceability, diagrams and tables, statuses and a compliance checklist | #36 Scope 1 | Must |
| FR-002 | The standard holds the only Main System SDD template (19 sections) and the only Feature SDD template (15 sections) | #36 Scope 1, AC 1 | Must |
| FR-003 | Documentation lives under `specs/` in the approved structure; file history is kept | #36 Scope 2 | Must |
| FR-004 | The Main System SDD has the 19 mandatory sections in order, and every earlier subsection has a place in it | #36 Scope 3, AC 2 | Must |
| FR-005 | Each decision has its own ADR file; the index is in the Main System SDD §17 | #36 Scope 4 | Must |
| FR-006 | Every legacy task SDD has the metadata block and a section map; its body is unchanged | #36 Scope 5, AC 4 | Must |
| FR-007 | The project rules make Claude Code read the standard and use the exact template for every SDD request, validate compliance, never fabricate, and wait for approval before implementing | #36 Scope 6, AC 3 | Must |
| FR-008 | No second copy of any template exists outside the standard | #36 Scope 6, AC 1 | Must |
| FR-009 | All relative links and anchors in Markdown files resolve | #36 AC 5 | Must |
| NFR-001 | No change to application behaviour, tests, `pom.xml`, `application.yml` or CI; `./mvnw test` passes | #36 Out of scope, AC 6 | Must |

## 4. Acceptance Criteria
| ID | Criterion (testable) | Requirements |
|---|---|---|
| AC-001 | `grep -rl` finds Main System SDD and Feature SDD section lists only in the standard | FR-002, FR-008 |
| AC-002 | `grep -nE '^## ' specs/architecture/SDD.md` lists sections 1–19 with the template's names, in order; Appendix A maps every 3.1 subsection | FR-004 |
| AC-003 | `specs/` matches the approved structure; `git log --follow` shows history for moved files; `sdd/` no longer exists | FR-003 |
| AC-004 | Every legacy `design.md` starts with the metadata block and a section map; `git diff` shows no other change except link targets | FR-006 |
| AC-005 | `.claude/rules/sdd-workflow.md` §11 states the triggers, the workflow, failure handling and the compliance step; `CLAUDE.md` points to it | FR-007 |
| AC-006 | A link check over every tracked `.md` file reports no broken relative link or anchor | FR-009 |
| AC-007 | `git diff develop --stat` shows no file under `src/` except the one comment line, and no change to `pom.xml`, `application.yml` or `.github/`; `./mvnw test` passes | NFR-001 |

## 5. Current State Analysis
Verified on 2026-12-16 from the repository (Phase 1):
- `sdd/SDD.md` v3.1: 9 numbered sections and two appendices (ARB layout of TASK-010).
- `sdd/architecture/architecture-decisions.md` holds AD-01 and AD-02 in one file.
- Ten task folders (TASK-002 to TASK-011), each with `SDD.md`, `implementation-plan.md` and `traceability.md`, in four layouts (17, 12–13, 9 and 8 sections). There is no TASK-001 folder.
- `sdd/templates/task-sdd-template.md` (18 sections) and the architect agent §6 (16-item SDD outline) are two further structure definitions.
- 133 references to `sdd/` in 38 files; one in `src/main` (`RepositoryTools.java:32`, a comment). CI and tests do not read `sdd/`.
- `.claude/rules/` is loaded automatically by Claude Code; agents and skills are loaded when used.

## 6. Proposed Design
- **Standard (FR-001, FR-002):** `specs/standards/SDD-DOCUMENTATION-STANDARD.md`, sections as approved in Phase 1 (§1–§14).
- **Structure (FR-003):** `git mv` keeps history. `specs/architecture/` (SDD, `diagrams/`, `adr/`), `specs/features/TASK-NNN/design.md` (legacy plan and traceability files beside it), `specs/features/overviews/`, `specs/reviews/`. No `TASK-001/` and no `development/` (C6, C7).
- **Links (FR-009):** a one-off script maps each moved file's old path to its new path and rewrites relative links in every Markdown file; anchors into the Main System SDD are remapped with the section map; a second script checks every link and anchor.
- **Main System SDD (FR-004):** content moved to the 19 sections without rewording; new text only where a mandatory subsection had no content (Audience, System Boundaries, Functional Requirements, External Systems, Integrations, Architectural Style and Principles, Pagination, Authorization, Related Feature Designs, References), built from facts already in the document. Internal `§` references renumbered; Appendix A maps 3.1 to 4.0; the earlier map stays as Appendix B.
- **ADRs (FR-005):** AD-01 and AD-02 copied word for word into ADR files with the §12 headings; "Alternatives considered" is `Not documented`.
- **Enforcement (FR-007, FR-008):** new §11 in `sdd-workflow.md`; its other sections point to the standard; `CLAUDE.md` §1 and §3 updated; agent §6 and the skills point to the standard; template file deleted.

## 7. Architecture Impact
No change to the application architecture. Documentation and process only. The Main System SDD content is unchanged in meaning; ADR-001 and ADR-002 are AD-01 and AD-02 renamed. No finding is resolved. Regression impact: none on code; the only `src/` change is a comment. Risk is to documentation links and to Claude Code sessions on other branches that still use `sdd/` (none in progress).

## 8. API / MCP Contract
Not applicable — no tool, parameter, result or error message changes.

## 9. Security Impact
No effect on the token, input handling or results. The standard and rules state that credentials never appear in documentation. `RISK-001`: a link rewrite could change text other than links; mitigated by reviewing the diff of every legacy file (AC-004).

## 10. Failure Scenarios
| Failure | Behaviour | Client sees | Test |
|---|---|---|---|
| A link or anchor breaks during the move | Found by the link check before commit | Not applicable (documentation) | AC-006 link check |
| Content lost in the Main System SDD restructure | Found by the section map and the line check | Not applicable | AC-002 |
| The standard is missing in a later session | sdd-workflow §11 stops SDD work and reports it | Not applicable | AC-005 (rule text) |

## 11. Testing Strategy
| ID | Test | Covers | Type | Test class |
|---|---|---|---|---|
| TC-001 | Heading listing of the Main System SDD against §10 of the standard | AC-002 | Manual check, scripted | Not applicable |
| TC-002 | Link and anchor check over all tracked Markdown files | AC-006 | Scripted check | Not applicable |
| TC-003 | Search for template copies outside the standard | AC-001 | `grep` | Not applicable |
| TC-004 | `git diff develop --stat` for `src/`, `pom.xml`, `application.yml`, `.github/` | AC-007 | `git` | Not applicable |
| TC-005 | Full suite `./mvnw test`, run without `GITHUB_TOKEN` | NFR-001 | Automated | All |

## 12. Implementation Record

### 12.1 Plan
| Step | Change | Files | Requirements |
|---|---|---|---|
| 0 | Issue #36, branch | — | — |
| 1 | Standard and this document | `specs/standards/`, `specs/features/TASK-012/` | FR-001, FR-002 |
| 2 | Move `sdd/` to `specs/`; split ADRs; delete the template and the register; rewrite links | `sdd/**` → `specs/**` | FR-003, FR-005, FR-008, FR-009 |
| 3 | Restructure the Main System SDD | `specs/architecture/SDD.md` | FR-004 |
| 4 | Legacy metadata blocks and section maps | `specs/features/TASK-002…011/design.md` | FR-006 |
| 5 | Enforcement and path updates | `.claude/**`, `CLAUDE.md`, `README.md`, `docs/`, `RepositoryTools.java` (comment) | FR-007, FR-008 |
| 6 | Validation and evidence | this document | AC-001 to AC-007 |

### 12.2 Progress log
| Date | Step | What changed | Commit | Tests run | Result |
|---|---|---|---|---|---|
| 2026-12-16 | 0 | Issue #36 created; branch created from `develop` at `478751c` | — | — | Done |
| 2026-12-16 | 1 | Standard and this document created | see step 2 row | `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0; the known Surefire fork-exit notice only) |
| 2026-12-16 | 1 | Commit of step 1 | `e4fe3a0` | — | — |
| 2026-12-16 | 2 | 45 files moved with `git mv` to `specs/` (register → ADR-001; ADR-002 new); template deleted; 145 relative links rewritten by script, none unresolved. Anchors into the System SDD are remapped in step 3. | see step 3 row | `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |
| 2026-12-16 | 2 | Commit of step 2 (43 renames detected by git; the register → ADR-001 is recorded as delete and create, because its text was restructured) | `dd7e975` | — | — |
| 2026-12-16 | 3 | System SDD rebuilt by script into the 19 sections; every v3.1 subsection placed (script fails on an unused section); content-line comparison: 14 old lines differ, all intended (metadata block, 3 introductions, glossary ADR entry, ADR index rows); Appendix A section map generated | — | Reference check | **Fail**: the reference-rewrite regex skipped a reference within 12 characters of another (`§5.4, §5.6`), leaving old numbers |
| 2026-12-16 | 3 | Fix: lookbehind instead of a consumed prefix; SDD rebuilt from the committed file; the two manual corrections re-applied (`Transport` → §9.1; map note for §2.1) | — | Reference check: 157 references in the body resolve to existing sections, 0 unresolved | Pass |
| 2026-12-16 | 3 | System SDD section references renumbered in the review, three diagrams and three overviews (task-SDD references left unchanged); 1 anchor link remapped | see step 4 row | Link check (59 files, 231 relative links, 0 broken); `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |
| 2026-12-16 | 3 | Commit of step 3 | `114dfd5` | — | — |
| 2026-12-16 | 4 | Note, metadata block and section map (generated from each document's own headings) added to the ten legacy `design.md`; status and PRs taken from GitHub and `git log` (all ten merged into `develop`); standard §11.1 wording aligned (legacy marker in Document Type, not Status) | see step 5 row | `git diff --numstat`: 41 lines added, 0 removed per file; link check (278 links, 0 broken); `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |
| 2026-12-16 | 4 | Commit of step 4 | `639bafe` | — | — |
| 2026-12-16 | 5 | Enforcement: `sdd-workflow.md` rewritten for `specs/` with new §11 (triggers, Feature SDD and Main System SDD workflows, rules, failure handling), §8 and §9 point to the standard; `CLAUDE.md` (standard pointer, new log locations, Git and Maven without tokens, no repository-changing Git outside a plan); `testing-standards.md` (test IDs `TASK-NNN TC-nnn`, evidence in §13); agent §6 template outline replaced by pointers; three skills read the standard first (a duplicated list number introduced while editing two skills was found and renumbered before the test run). Paths: README, learning guide (Part 3 keeps the v3.0 numbering, mapped by SDD Appendix A), eight overview introductions, SDD package tree, `RepositoryTools.java` comment (C5). Standard §3.1 and §13 aligned with the approved "move only" for overviews (no metadata block). ARCH-31 added to the review and roadmap. | see step 6 row | Search for `sdd/` (only a dated review-history row remains); link check (288 links, 0 broken); `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |
| 2026-12-16 | 5 | Commit of step 5 | `330dcd3` | — | — |
| 2026-12-16 | 6 | Verification evidence and compliance results (§13); status Implemented, version 1.1 | see the commit of this row (listed by `git log`) | Heading comparison, link check, legacy diff check, `git diff develop --stat`; `./mvnw test` without `GITHUB_TOKEN` | Pass (exit 0) |

## 13. Verification Evidence
All checks were run on 2026-12-16 on branch `feature/task012-sdd-documentation-standard` after step 5 (`330dcd3`).

| Date | AC / TC | Result | Evidence |
|---|---|---|---|
| 2026-12-16 | AC-001, TC-003 | Pass | Skeleton headings (`## 1. Document Control and Metadata`, `## 12. Implementation Record`, `### 9.4 Input and Output Contracts`) occur only in the standard and in the two documents written from it (System SDD, this document). `task-sdd-template` is named only in legacy records. The agent's 16-item outline is removed. |
| 2026-12-16 | AC-002, TC-001 | Pass | Scripted comparison with the standard's skeleton: System SDD has all 53 template headings in order, top-level sections 1–19 sequential; 157 `§` references in the body resolve; Appendix A maps every 3.1 subsection |
| 2026-12-16 | AC-003 | Pass | `specs/` holds `standards/`, `architecture/{adr,diagrams}/`, `features/{overviews,TASK-002…012}/`, `reviews/`; `sdd/` does not exist; 43 moves recorded as renames, `git log --follow` reaches pre-move history. Exception: the decision register is recorded as deleted and ADR-001 as created, because its text was restructured. |
| 2026-12-16 | AC-004 | Pass | `git diff develop` per legacy `design.md`: 41 lines added; the 2–3 removed lines per file differ from their replacements only in link targets |
| 2026-12-16 | AC-005 | Pass | `.claude/rules/sdd-workflow.md` §11.1–§11.5 (triggers, workflows, rules, failure handling); `CLAUDE.md` line 5 points to the standard and §11 |
| 2026-12-16 | AC-006, TC-002 | Pass | Link check of all tracked Markdown files: 59 files, 288 relative links and anchors, 0 broken |
| 2026-12-16 | AC-007, TC-004 | Pass | `git diff develop --stat` over `src`, `pom.xml`, `src/main/resources`, `.github`, Maven wrapper: one line in `RepositoryTools.java` (comment, C5) |
| 2026-12-16 | NFR-001, TC-005 | Pass | `./mvnw test` without `GITHUB_TOKEN` after every step (§12.2) |
| 2026-12-16 | NFR-001 | Pass | CI check `test` on [#37](https://github.com/Aditya1224/github-mcp-server/pull/37): [run 49638615580](https://github.com/Aditya1224/github-mcp-server/actions/runs/49638615580) |

Not verified: that a **new** Claude Code session applies `sdd-workflow` §11 without a reminder. The rule is loaded automatically, but its effect can only be observed in a later session; ARCH-31 proposes an automatic check.

**Compliance (standard §14)**

| Document | 1 Type | 2 Metadata | 3 Headings | 4 Order | 5 Formatting | 6 Terminology | 7 IDs | 8 Traceability | 9 Diagrams | 10 Evidence | 11 Preservation | 12 Consistency |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| System SDD | Pass | Pass | Pass | Pass | Partial: spot-checked | Partial: spot-checked | Not applicable (legacy `Lnn`, `Fnn`, `Ann` kept) | Pass (links) | Pass (titled by headings, unchanged) | Pass (no new claims) | Pass (line comparison) | Pass |
| This document | Pass | Pass | Pass | Pass | Pass | Pass | Pass | Pass | Not applicable | Pass | Not applicable | Pass |
| ADR-001, ADR-002 | Pass | Pass | Pass | Pass | Pass | Pass | Pass (formerly AD-nn) | Pass | Not applicable | Pass | Pass (text copied word for word) | Pass |
| Legacy TASK-002 to TASK-011 | Pass | Pass (header block) | **Fail** by design: legacy layouts, mapped | **Fail** by design | Pass | Pass | Legacy IDs | Pass (links) | Unchanged | Pass | Pass | Pass |

## 14. Deviations

### 14.1 Scope changes
| Date | Change | Requirements updated | Approved by |
|---|---|---|---|

### 14.2 Deviations
| ID | Deviation from the approved design | Reason | Approved (owner, date) |
|---|---|---|---|

## 15. References
- Issue [#36](https://github.com/Aditya1224/github-mcp-server/issues/36); pull request [#37](https://github.com/Aditya1224/github-mcp-server/pull/37)
- [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md)
- [Main System SDD](../../architecture/SDD.md)
- [TASK-011](../TASK-011/design.md) (the governance task this one builds on)
- Process: `.claude/rules/sdd-workflow.md`
- Follow-up: a CI check of SDD headings, links and anchors: ARCH-31 in the [architecture review](../../reviews/architecture-review.md)
