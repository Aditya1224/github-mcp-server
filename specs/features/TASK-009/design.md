# Feature SDD: TASK-009, Lean SDDs without state that goes stale

> **Legacy Feature SDD, mapped (TASK-012).** Written before the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md). Everything below the line is the original record, unchanged except for link targets updated when the files moved. This block adds the standard metadata and maps the document to the 15-section Feature SDD template (standard §11.1); the document is not claimed to comply with that template.

| Field | Value |
|---|---|
| Document Title | Feature SDD: TASK-009, Lean SDDs without state that goes stale |
| Document Type | Feature SDD (legacy, mapped) |
| Document ID | SDD-TASK-009 |
| Version | 0.2 (as recorded below) |
| Status | Implemented — merged into `develop` ([PR #27](https://github.com/Aditya1224/github-mcp-server/pull/27)); the original status line below is kept as recorded: "Approved (project owner, 2026-12-15)" |
| Created Date | 2026-12-15 (first commit of the file) |
| Last Updated | 2026-12-16 (TASK-012: this block and link targets) |
| Author/Owner | Aditya1224 |
| Related Issues | [#13](https://github.com/Aditya1224/github-mcp-server/issues/13) |
| Related ADRs | Not applicable — no ADR named in this document |
| Tier | Not documented (tiers were introduced by TASK-011) |
| Branch | `feature/task009-lean-sdds` |
| Pull Request | [#27](https://github.com/Aditya1224/github-mcp-server/pull/27) |

**Section map to the Feature SDD template**

| Standard section | Where in this record |
|---|---|
| 1. Document Control and Metadata | the header table below; §9 Open questions and assumptions |
| 2. Objective | §1 Objective and scope |
| 3. Requirements | §3 Functional requirements; §4 Non-functional requirements |
| 4. Acceptance Criteria | §8 Acceptance criteria |
| 5. Current State Analysis | §2 Current state and problem |
| 6. Proposed Design | §5 Design decisions |
| 7. Architecture Impact | Not present in this document |
| 8. API / MCP Contract | Not present in this document |
| 9. Security Impact | §6 Risks |
| 10. Failure Scenarios | Not present in this document |
| 11. Testing Strategy | §7 Test strategy |
| 12. Implementation Record | [implementation-plan.md](implementation-plan.md) |
| 13. Verification Evidence | [traceability.md](traceability.md) |
| 14. Deviations | [traceability.md](traceability.md) |
| 15. References | the header table below |

---


| Item | Value |
|---|---|
| Task | TASK-009 |
| GitHub issue | [#13](https://github.com/Aditya1224/github-mcp-server/issues/13) |
| Branch | `feature/task009-lean-sdds` |
| Status | **Approved** (project owner, 2026-12-15) |
| Document version | 0.2 |
| Document date | 2026-12-15 |
| Parent documents | [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) · `.claude/rules/sdd-workflow.md` |
| Related | [Implementation plan](implementation-plan.md) · [Traceability](traceability.md) · [Feature overview](../overviews/documentation.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved. OQ-01 to OQ-05 decided as proposed. |

### How to read this document
Status labels: **[Implemented]**, **[Verified]**, **[Limitation]**, **[Proposed]** (see `.claude/rules/sdd-workflow.md`). Everything in this document is **[Proposed]** until implemented. This story changes documentation only: no Java, test, build or configuration file.

---

## 1. Objective and scope

### 1.1 Objective
The documents under `sdd/` describe the design: problem, decisions, contracts, risks and tests. They do not copy state that GitHub, git or CI already hold and that goes stale the moment it is written (commit hashes called "current", PR and issue states, test counts). Each fact lives in one place.

### 1.2 In scope
| ID | Item |
|---|---|
| S1 | Rules and templates describe the lean content: what a story SDD holds, where verification evidence goes, what is never recorded (`sdd-workflow.md`, `testing-standards.md`, the three templates) |
| S2 | `sdd/architecture-review.md`: one current status per finding; resolved findings reduced to one row each; no git state, commit hashes, test counts or stale revision notes |
| S3 | `sdd/SDD.md`: describes the current system only; no git state (§1.4, "Branch analysed"), test counts (§14.1, §14.2) or finding statuses; limitations list only open items and points to the review for status; §16 future work replaced by a pointer to the review roadmap; tables that only compared old behaviour with decisions (§8.2, §8.3) folded into the tool sections |
| S4 | Diagrams, the decision register, feature overviews and `README.md`: same rules |

### 1.3 Out of scope
- Story folders of merged stories (`TASK-002` to `TASK-008`): frozen, dated records (OQ-01).
- Changing any decision, finding, requirement or design statement. Content is removed or moved, not changed in meaning.
- The `sdd/` layout and the existing workflow (branches, approvals, PR flow).
- Code, tests, `pom.xml`, `application.yml`, CI.

## 2. Current state and problem

### 2.1 Measured before this story (plan step 0, 2026-12-15)
| Measure | Value |
|---|---|
| Lines in `sdd/` and `.claude/rules/` | 6,698 (`SDD.md` 954, `architecture-review.md` 861, `TASK-002/SDD.md` 895) |
| Files with backticked commit hashes | 14; outside story folders: `SDD.md` (7), `architecture-review.md` (5) |
| Files with hand-copied test counts | 9; `SDD.md` alone 18 |
| Files with git or PR state wording ("not yet merged", "Branch analysed", "working tree" …) | 7; `SDD.md` 8, `architecture-review.md` 8 |
| Finding status stated outside the review | 7 files, including `SDD.md` §15 and §16 |
| Findings with several stacked status lines (rev. 3, TASK-007, TASK-008 …) in the review | Most of ARCH-02 to ARCH-17 |

### 2.2 Problems
- **Stale state.** `SDD.md` §1.4 still describes TASK-002 as "not yet merged"; "Branch analysed" names a branch from TASK-002.
- **Duplicated status.** A finding's status is written in the review, in `SDD.md` §15 and §16, and in feature overviews; each story must update all of them.
- **Hand-copied counts.** Test counts in `SDD.md` §14 are out of date after every story; CI already reports them.
- **Logs in design documents.** Story SDDs end with long implementation records (commits, suite counts, probe logs), and the template asks for them.

## 3. Functional requirements
| ID | Requirement |
|---|---|
| FR-01 | No document outside merged story folders states a commit hash, a branch or working-tree state, a PR or issue state, or a test-suite count |
| FR-02 | Each ARCH finding's status appears only in `architecture-review.md`; other documents reference findings by ID without a status |
| FR-03 | The review shows one current status per finding; resolved findings appear as one row each (ID, title, resolved by TASK-nnn) |
| FR-04 | `SDD.md` describes the current system; limitations §15 lists only open limitations; future work points to the review roadmap |
| FR-05 | `sdd-workflow.md` states what a story SDD holds (problem, decisions, contracts, risks, tests) and what is never recorded in `sdd/` (FR-01 list); story verification evidence goes in the story's `traceability.md` |
| FR-06 | The feature SDD template has no implementation-record section; the traceability template has a verification-evidence section; `testing-standards.md` §5 points live-check evidence there |
| FR-07 | No design statement, decision, requirement, contract or open finding is lost: everything removed is either stale state or a duplicate of a fact kept elsewhere |
| FR-08 | All relative links in `sdd/`, `README.md` and `.claude/rules/` resolve |

## 4. Non-functional requirements
| ID | Category | Requirement | Measured by |
|---|---|---|---|
| NFR-01 | Size | `SDD.md` at most 800 lines (700 in v0.2; raised by D-009-01); `architecture-review.md` at most 450 lines | `wc -l` |
| NFR-02 | Scope | Only files under `sdd/`, `.claude/rules/` and `README.md` change; merged story folders unchanged | `git diff --stat` |
| NFR-03 | Build | `./mvnw test` and CI still pass (sanity: no code changes) | Suite, CI |

## 5. Design decisions

### 5.1 What a document may and may not record
| Kind of fact | Where it lives | In `sdd/`? |
|---|---|---|
| Design: problem, decisions, contracts, risks, test design | Story SDD, `SDD.md`, decision register | Yes |
| Finding status (ARCH-nn) | `architecture-review.md` only | Only there |
| Limitation (Lnn) | `SDD.md` §15 while open | Open ones only, with the ARCH ID, no status |
| Runtime evidence for **[Verified]** (what was observed, counts and sizes from live checks, date) | Story `traceability.md`; `SDD.md` only the fact and "[Verified]" with a link to the story | Yes, dated |
| Commits, issue and PR **links** of a story | Story `traceability.md` | Yes (facts that do not change) |
| "Current" commit, branch, working-tree, PR or issue state | git and GitHub | **No** |
| Test-suite counts, pass/fail | CI | **No**; a story links its PR, whose checks show the result |
| Version history of a document | Its change history table, one line per version | Yes, short |

### 5.2 Architecture review layout after this story
1. Summary: counts of open findings by severity, and the strengths section, unchanged in meaning.
2. **Open findings**: full text (evidence, impact, recommendation), one status line.
3. **Resolved findings**: one table, one row each: ID, title, severity, resolved by (TASK-nnn link). The full text stays in git history.
4. Roadmap (the only list of future work), quality assessment, assumptions.
5. Change log: one line per revision; revision 4 = this restructure.
Removed: §7 "Differences from SDD.md" (all rows were incorporated into SDD v1.1; kept "as a record", which git already is) and stacked per-revision status lines.

### 5.3 `SDD.md` after this story
- Header: no "Branch analysed". §1.4 "State of the code" removed.
- §2.3 decisions: status "Accepted, implemented" with the decision text; the per-tool "gap" tables are reduced to the current behaviour.
- §8: one section per tool (unchanged contracts); §8.1–8.3 comparison tables removed where every row now says "met"; §8.4–8.6 kept (schemas, annotations, capabilities).
- §14: test inventory without counts; §14.2 "Automated test results" removed (CI); §14.3 runtime verification kept as dated facts without commit hashes.
- §15: open limitations only, each with its ARCH reference; resolved ones removed (their history is in the review's resolved table and in git).
- §16: replaced by one paragraph pointing to the review roadmap.
- Change history: one line per version, kept.

### 5.4 Merged story folders (OQ-01)
`sdd-workflow.md` §2 step 9 freezes a story's `traceability.md` after its merge, and the story folders are dated records of what was designed and verified at the time. They are not "current state", so their commit hashes and counts do not go stale in the sense of FR-01. They stay unchanged. The new template and rules apply from the next story on.

## 6. Risks
| Risk | Mitigation |
|---|---|
| A design fact is deleted together with stale state | Each step's change report lists every removed section with where its content now lives (or "stale state"); FR-07 check in step 5 |
| A finding is dropped from the review | The resolved table must list every ARCH ID not open; step 5 compares the set of IDs before and after |
| Broken links after sections move | Link check script in step 5 (FR-08) |
| Other open branches edit the same shared documents | None open; the story updates from `develop` before its PR |

## 7. Test strategy
Documentation only, so the checks are scripted text checks, run in plan step 5 and reported with their output.

| ID | Check |
|---|---|
| T-DOC-01 | FR-01: grep for backticked hashes, test-count patterns and state wording outside merged story folders returns nothing (allowed: story traceability links) |
| T-DOC-02 | FR-02: no `ARCH-nn … resolved/partly/unchanged` statement outside the review |
| T-DOC-03 | FR-03: the set of ARCH IDs in the review is the same before and after; each appears once with a status |
| T-DOC-04 | FR-08: every relative Markdown link resolves to an existing file (and heading anchor where given) |
| T-DOC-05 | NFR-01, NFR-02: line counts; `git diff --stat` touches only the allowed paths |
| T-REG-01 | `./mvnw test` and CI pass |

## 8. Acceptance criteria
| ID | Criterion (issue #13) | Verified by |
|---|---|---|
| AC-01 | No document states a commit hash as "current", a PR state or a test count | T-DOC-01 |
| AC-02 | Each ARCH finding status appears in one document | T-DOC-02, T-DOC-03 |
| AC-03 | Rules and templates describe the leaner content | FR-05, FR-06; review of the diff |

## 9. Open questions and assumptions

### 9.1 Open questions
| ID | Question | Proposed answer | Decision (date) |
|---|---|---|---|
| OQ-01 | Rewrite the merged story folders (TASK-002 to TASK-008) too? | **No.** They are frozen, dated records (§5.4), and the workflow forbids editing traceability after merge. The lean rules apply from the next story. Alternative: a one-time exception that moves each story's §17 into its traceability (about 600 lines, 7 stories). | As proposed (owner, 2026-12-15) |
| OQ-02 | Where does story verification evidence go from now on? | **The story's `traceability.md`**, new section "Verification evidence" (runtime observations, live counts, dates, PR link for CI). The story SDD keeps only design. | As proposed (owner, 2026-12-15) |
| OQ-03 | Keep resolved findings' full text in the review? | **No.** One row each with the resolving story; the full text is in git history and in the resolving story's SDD. | As proposed (owner, 2026-12-15) |
| OQ-04 | Size targets NFR-01 (`SDD.md` ≤ 700, review ≤ 450 lines)? | **Yes**, as a guide; the step report explains any overrun. | As proposed (owner, 2026-12-15) |
| OQ-05 | Keep the document change-history tables? | **Yes**, one line per version: they are dated history, not current state. | As proposed (owner, 2026-12-15) |

### 9.2 Assumptions
| ID | Assumption |
|---|---|
| AS-01 | No other branch is editing `SDD.md` or the review (true on 2026-12-15: all task branches merged) |
