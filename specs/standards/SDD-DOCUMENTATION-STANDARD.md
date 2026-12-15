# SDD Documentation Standard

| Field | Value |
|---|---|
| Document Title | SDD Documentation Standard |
| Document Type | Standard |
| Document ID | STD-SDD |
| Version | 1.1 |
| Status | Approved |
| Created Date | 2026-12-16 |
| Last Updated | 2026-12-16 |
| Author/Owner | Aditya1224 |
| Related Issues | [#36](https://github.com/Aditya1224/github-mcp-server/issues/36) (TASK-012), [#39](https://github.com/Aditya1224/github-mcp-server/issues/39) (TASK-013: §5.3, §11) |
| Related ADRs | Not applicable |

This standard is the **only** definition of how Software Design Documents (SDDs) are written in this project. It holds the only copy of the Main System SDD template (§10), the Feature SDD template (§11) and the ADR template (§12). A template found anywhere else is invalid. The process around the documents (gates, branches, approvals) is in `.claude/rules/sdd-workflow.md`.

---

## 1. Purpose and authority

- Every SDD, ADR and feature overview under `specs/` follows this standard; the architecture review follows its own layout (§2.1).
- Claude Code reads this file before it creates or updates any SDD (`.claude/rules/sdd-workflow.md` §11). If the file is missing or unreadable, SDD work stops; no other template is used.
- A change to this standard is itself a task (Tier 3) with an issue, a branch and owner approval.

## 2. Document types

### 2.1 Types and locations

| Type | Location | Template | One per |
|---|---|---|---|
| Main System SDD | `specs/architecture/SDD.md` | §10 | Project |
| Feature SDD | `specs/features/TASK-NNN/design.md` | §11 | Task (GitHub issue) |
| ADR | `specs/architecture/adr/ADR-NNN-<decision-name>.md` | §12 | Decision |
| Feature overview | `specs/features/overviews/<feature>.md` | §13 | Feature area (several tasks) |
| Diagrams | `specs/architecture/diagrams/*.md` | §9 | View |
| Architecture review | `specs/reviews/architecture-review.md` | Not an SDD: findings `ARCH-nn`, their status and the roadmap | Project |

### 2.2 Main System SDD and Feature SDD

| Area | Main System SDD | Feature SDD |
|---|---|---|
| Purpose | Complete system architecture | One feature or task |
| Requirements | System-level | Feature-specific |
| Architecture | Overall architecture | Feature architecture impact |
| API/MCP | Overall contracts | New or changed contracts |
| Security | System-wide security | Feature-specific security impact |
| Testing | Overall testing strategy | Feature-specific test cases |
| Implementation history | Not maintained | Maintained |
| Verification evidence | System-level references | Actual feature evidence |
| ADR references | Architecture decisions | Relevant decisions |
| GitHub Issue | General project references | Primary task reference |

When a feature changes the system baseline, in the task's documentation step:
1. Complete the Feature SDD with the actual implementation (§12) and evidence (§13).
2. Update the Main System SDD to describe the new architecture, and link the Feature SDD from it.
3. Create or update an ADR when a significant architectural decision was made.
4. Keep the links in both directions.

The Main System SDD never contradicts the latest verified architecture, and never copies a whole feature specification: it links to it.

### 2.3 When a Feature SDD is required

| Change | Feature SDD |
|---|---|
| Trivial: typo, broken link, wording with no change of meaning | Not required. An issue, a branch and the commit message are enough. |
| Tier 1: bug fix, small documentation fix | Required; all 15 sections, most of them short |
| Tier 2: feature, tool change | Required |
| Tier 3: architecture, security, shared code, dependency, `pom.xml`, `application.yml`, CI, process | Required, with threat analysis and an ADR where a decision is made |

Tiers are defined in `.claude/rules/sdd-workflow.md` §3. A tier sets the **depth** of each section, never which headings exist.

## 3. Metadata

### 3.1 Metadata block
Every SDD, ADR and standard begins with its title (`# …`) and this table, fields in this order (feature overviews: §13):

| Field | Content |
|---|---|
| Document Title | The document's name |
| Document Type | `System SDD`, `Feature SDD`, `ADR` or `Standard` |
| Document ID | `SDD-SYSTEM`, `SDD-TASK-NNN`, `ADR-NNN`, `STD-<name>` |
| Version | §3.3 |
| Status | §5.1 |
| Created Date | Date of the first version (`YYYY-MM-DD`) |
| Last Updated | Date of the latest actual change to the content |
| Author/Owner | Person or team responsible |
| Related Issues | GitHub issue links (`[#n](https://github.com/<owner>/<repo>/issues/n)`) |
| Related ADRs | ADR links |

A Feature SDD adds, after these: **Tier**, **Branch** and **Pull Request** (link only, added when opened). Extra rows are allowed after the mandatory ones; the mandatory rows are never removed or reordered.

### 3.2 Unknown and non-applicable values
- `Not documented`: the value exists but is not known from any source. Never guess it.
- `Not applicable`: the field genuinely does not apply. Add the reason when it is not obvious.
- Never invent a date, owner, approval, issue, commit or link.
- A date taken from history (for example `git log --diff-filter=A --format=%ad --date=short -- <file>`) is evidence and may be used.
- An update keeps the original **Created Date**.

### 3.3 Versions
- `0.x` while Draft or In Review; `1.0` when Approved.
- Increase the minor version (`1.1`, `1.2`) for each change to content after approval; the major version for a restructure.
- A Main System SDD keeps a change-history table (version, date, change) in §1. A Feature SDD's history is its logs (§11); it needs no separate history table.

## 4. Headings, numbering and formatting

### 4.1 Headings
- One `#` title per document.
- Top-level sections are `## n. Name`, numbered from 1, in the template's order, with the template's exact names.
- Subsections are `### n.m Name`. Use `#### n.m.k` only where it helps; never deeper.
- Mandatory headings are never removed, renamed or reordered. Extra subsections may follow a section's mandatory subsections.
- A section that does not apply keeps its heading and says `Not applicable — <reason>`.
- Appendices come after the last numbered section, as `## Appendix A: Name`.
- List a document's headings with: `grep -nE '^#{2,4} ' <file>`.

### 4.2 Formatting
- Tables for structured information; each table has a header row.
- Mermaid for diagrams (§9). Code blocks with a language tag for code, configuration, JSON and commands.
- Relative links between repository files. Link to a section with its GitHub anchor (lower case, punctuation removed, spaces as `-`).
- File, class, method, tool and property names in `code` font.
- Dates as `YYYY-MM-DD`.

## 5. Status and change management

### 5.1 Document status

| Status | Meaning |
|---|---|
| Draft | Being written. Not a basis for implementation. |
| In Review | Complete for its tier and presented to the owner for approval |
| Approved | The owner approved it (gate A); the approval is recorded in the document. Implementation may start. |
| Implemented | The plan is carried out and the verification evidence is recorded. For the Main System SDD: describes the system as built. |
| Superseded | Replaced by another document, named in its first lines. Kept unchanged as a record. |

Merge and PR state are never written as a status; GitHub shows them (§8.3).

### 5.2 Statement labels
Inside a document, a statement whose status matters carries a label:

| Label | Meaning |
|---|---|
| `[Implemented]` | Exists in source code or configuration |
| `[Verified]` | Observed by running the built JAR or with live calls; dated evidence in a Feature SDD |
| `[Limitation]` | Known weakness |
| `[Proposed]` | Not implemented |
| `[ASSUMPTION]` | Believed true but not verified in this project |
| `[TBD]` | Not yet decided |

- Never describe proposed behaviour as implemented, or implemented behaviour as verified. What is learned only by reading code is at most `[Implemented]`.
- Superseded content is removed from the Main System SDD (its history stays in git and in the Feature SDDs), or marked `Superseded by <link>` where a reader needs to see it.

### 5.3 Records
- A Feature SDD's logs are append-only: rows are added, never edited or removed (§11).
- After the task's merge, its Feature SDD is a dated record and is not edited, with two exceptions: link fixes when files move, and appending gate C (release) and branch-deletion approval rows to its Approvals log (§11, §1.2), by the route in `.claude/rules/sdd-workflow.md` §2 step 10.

## 6. Writing standards
- Clear, professional technical English; short sentences; one idea per paragraph.
- Separate facts, assumptions, decisions and recommendations. Use the labels of §5.2.
- Explain a technical term at first use, or add it to the glossary (Main System SDD §2.4).
- Prefer a table to a long list of similar items.
- State each fact once and link to it elsewhere. Do not copy text between documents.
- Mark unknown or unverified information (§3.2, §5.2); never fill a gap by guessing.

## 7. Identifiers

### 7.1 Identifiers for new documents

| ID | Meaning | Scope |
|---|---|---|
| `FR-001` | Functional requirement | Local to its Feature SDD |
| `NFR-001` | Non-functional requirement | Local to its Feature SDD |
| `AC-001` | Acceptance criterion | Local to its Feature SDD |
| `TC-001` | Test case | Local to its Feature SDD; in test code written as `TASK-NNN TC-001` |
| `RISK-001` | Risk | Local to its Feature SDD |
| `ADR-001` | Architecture decision | Project-wide |
| `D-<task>-01` | Deviation from an approved design (for example `D-012-01`) | Project-wide |

### 7.2 Identifiers kept from earlier documents

| ID | Meaning | Where it lives |
|---|---|---|
| `ARCH-nn` | Architecture finding | `specs/reviews/architecture-review.md` (the only place its status is written) |
| `Lnn` | Accepted, by-design limitation | Main System SDD §16.2 |
| `Fnn` | Failure mode | Main System SDD §12.2 |
| `Ann` | Assumption or open question | Main System SDD §4.3 |
| `AD-nn` | Earlier name of an ADR: `AD-01` is `ADR-001`, `AD-02` is `ADR-002` | ADR file, "Formerly" row |
| `FR-nn`, `AC-nn`, `T-<AREA>-nn`, `D-01`, `D-02` | Requirement, acceptance and test IDs of TASK-002 to TASK-011 | Their Feature SDDs; test display names in `src/test` |

### 7.3 Rules
- An ID never changes once published, and is never reused for something else, even after it is removed.
- Do not renumber legacy IDs to the new format.
- Project-wide IDs are reserved before use when another task is in progress (`.claude/rules/sdd-workflow.md` §7).

## 8. Traceability

### 8.1 Chain
GitHub Issue → Feature SDD → Requirements → Acceptance Criteria → Design → Implementation → Tests → Pull Request.

| Link | Written in |
|---|---|
| Issue → Feature SDD | Feature SDD §1 (Related Issues); the issue is the source of every requirement |
| Requirement → source | Feature SDD §3, column *Source* (issue section, or scope change in §14) |
| Requirement → acceptance criteria | Feature SDD §4, column *Requirements* |
| Requirement → design | Feature SDD §6, naming the FRs each part satisfies |
| Plan step → commit | Feature SDD §12 (commit IDs only) |
| Requirement → test | Feature SDD §11 (TC → FR/AC → test class); the test carries the TC ID |
| Acceptance criterion → evidence | Feature SDD §13 |
| Task → pull request | Feature SDD §1 (Pull Request) and §15 (link only) |

Every FR has at least one automated test, or a stated reason why it is checked manually.

### 8.2 Grounding
- Write a link only when the target exists. Never claim a verification, test result, commit, PR or approval that has not happened.
- Test results come from runs made during the task; they are recorded as dated rows, never as suite counts.

### 8.3 Never recorded in `specs/`
State that git, GitHub or CI already hold is never copied, because it goes stale:
- the current branch or working-tree state ("not yet merged", "uncommitted");
- PR or issue state (open, merged, closed);
- test-suite counts;
- the same fact twice: link to where it lives instead.

Finding status (`ARCH-nn`) is written only in the architecture review. Future work is listed only in its roadmap.

## 9. Diagrams and tables

### 9.1 Diagrams
- Mermaid only, so that diagrams are reviewed as text.
- Every diagram has a descriptive title: the heading directly above it, or a bold caption line `**Figure: <title>**`.
- A diagram shows the current implementation unless its title or caption says `[Proposed]`. Never mix current and proposed elements in one diagram without marking them.

| Diagram | Mermaid type | Shows | Where |
|---|---|---|---|
| System context | `flowchart` | The system, its users and external systems, trust boundaries | Main System SDD §5.3 |
| Architecture (high level) | `flowchart` | Layers or major parts and their dependencies | Main System SDD §6.3 |
| Component | `flowchart` or `classDiagram` | Components or classes and their dependencies | Main System SDD §8.3, `diagrams/component-architecture.md` |
| Sequence | `sequenceDiagram` | One interaction, start to end, with error branches | Main System SDD §6.4, `diagrams/sequence-diagrams.md`, Feature SDD §6 |
| Data flow | `flowchart` | Where data enters, is transformed and leaves | Feature SDD §6 or §9 when data handling changes |

### 9.2 Standard tables

**API / MCP contract** (one table per tool, plus its declaration):

| Parameter | Type | Required | Default | Allowed values | Description (as published) |
|---|---|---|---|---|---|

followed by the result fields in order, and an error table:

| Condition | Raised by | Message (fixed text) |
|---|---|---|

**Requirements:**

| ID | Requirement | Source | Priority |
|---|---|---|---|

**Acceptance criteria:**

| ID | Criterion (testable) | Requirements |
|---|---|---|

**Test cases:**

| ID | Test | Covers | Type | Test class |
|---|---|---|---|---|

**Verification evidence:**

| Date | AC / TC | Result | Evidence |
|---|---|---|---|

## 10. Main System SDD template

Location `specs/architecture/SDD.md`. These 19 sections, with these names, in this order. Subsections listed here are mandatory and come first in their section; others may follow.

| § | Section | Mandatory subsections | Required content |
|---|---|---|---|
| 1 | Document Control and Metadata | Metadata (§3.1), change history, how to read (status labels) | Change history lists document versions only, not task progress |
| 2 | Introduction | Purpose; Scope; Audience; Definitions and Acronyms | What the document covers and for whom; glossary |
| 3 | System Overview | Business Context; System Objectives; System Boundaries | Why the system exists; what is inside and outside it |
| 4 | Requirements Overview | Functional Requirements; Non-Functional Requirements; Constraints and Assumptions | System-level capabilities with their source issues; quality attributes and service levels; constraints; open assumptions (`Ann`) |
| 5 | System Context | External Systems; Integrations; Context Diagram | Every external party and how the system connects to it |
| 6 | Architecture Overview | Architectural Style; Architectural Principles; High-Level Architecture Diagram | The style and the principles every change must keep |
| 7 | Technology Stack | — | Table: concern, technology, version, source |
| 8 | Component Architecture | Component Responsibilities; Component Dependencies; Component Diagram | Every component and the allowed dependencies between them |
| 9 | MCP Architecture | Transport; Tool Registration; Tool Execution Lifecycle; Input and Output Contracts | How tools are published and called; each tool's contract (§9.2 tables) |
| 10 | GitHub API Integration | API Communication; Authentication; Pagination; Rate Limits; Error Handling | Endpoints, headers, paging, quota, status mapping |
| 11 | Security Architecture | Credential Management; Authorization; Data Protection; Security Boundaries | Token lifecycle, access control, data handling, threat model |
| 12 | Error Handling and Reliability | — | How errors reach clients; failure modes (`Fnn`) |
| 13 | Logging and Observability | — | Current state and target design |
| 14 | Testing Strategy | — | Test types, inventory, coverage gaps, CI |
| 15 | Deployment and Runtime Configuration | — | Deployment view; every configuration key and its effect |
| 16 | Constraints and Known Limitations | — | Risk register; accepted limitations (`Lnn`); link to the roadmap |
| 17 | Architecture Decisions | Links to relevant ADRs | ADR index; trade-offs not registered as ADRs |
| 18 | Related Feature Designs | — | Links to feature overviews and Feature SDDs |
| 19 | References | — | Internal documents and external specifications |

Rules:
- Keep all 19 sections in order; a section that does not apply says `Not applicable — <reason>`.
- Describe the current system. Mark proposals `[Proposed]` and keep them apart from the description of the current system.
- No task-specific implementation history: link the Feature SDD instead.
- Link Feature SDDs and ADRs; never copy their contents.
- Update it in a task's documentation step whenever that task changes the architecture baseline.

Skeleton:

```markdown
# Software Design Document: <system>

| Field | Value |
|---|---|
| Document Title | |
| Document Type | System SDD |
| Document ID | SDD-SYSTEM |
| Version | |
| Status | |
| Created Date | |
| Last Updated | |
| Author/Owner | |
| Related Issues | |
| Related ADRs | |

## 1. Document Control and Metadata
### 1.1 Change history
### 1.2 How to read this document
## 2. Introduction
### 2.1 Purpose
### 2.2 Scope
### 2.3 Audience
### 2.4 Definitions and Acronyms
## 3. System Overview
### 3.1 Business Context
### 3.2 System Objectives
### 3.3 System Boundaries
## 4. Requirements Overview
### 4.1 Functional Requirements
### 4.2 Non-Functional Requirements
### 4.3 Constraints and Assumptions
## 5. System Context
### 5.1 External Systems
### 5.2 Integrations
### 5.3 Context Diagram
## 6. Architecture Overview
### 6.1 Architectural Style
### 6.2 Architectural Principles
### 6.3 High-Level Architecture Diagram
## 7. Technology Stack
## 8. Component Architecture
### 8.1 Component Responsibilities
### 8.2 Component Dependencies
### 8.3 Component Diagram
## 9. MCP Architecture
### 9.1 Transport
### 9.2 Tool Registration
### 9.3 Tool Execution Lifecycle
### 9.4 Input and Output Contracts
## 10. GitHub API Integration
### 10.1 API Communication
### 10.2 Authentication
### 10.3 Pagination
### 10.4 Rate Limits
### 10.5 Error Handling
## 11. Security Architecture
### 11.1 Credential Management
### 11.2 Authorization
### 11.3 Data Protection
### 11.4 Security Boundaries
## 12. Error Handling and Reliability
## 13. Logging and Observability
## 14. Testing Strategy
## 15. Deployment and Runtime Configuration
## 16. Constraints and Known Limitations
## 17. Architecture Decisions
## 18. Related Feature Designs
## 19. References
```

## 11. Feature SDD template

Location `specs/features/TASK-NNN/design.md`. These 15 sections, with these names, in this order, in every Feature SDD.

| § | Section | Required content | Before gate A | After gate A |
|---|---|---|---|---|
| 1 | Document Control and Metadata | Metadata (§3.1) with Tier, Branch, Pull Request; **1.1 Open questions** (question, proposed answer, owner decision with date); **1.2 Approvals log** (append-only: date, gate, what was approved, by, the owner's words) | Complete | Approvals appended; gate C and branch-deletion rows after the merge (§5.3) |
| 2 | Objective | Problem; what is true afterwards; in scope (numbered `S1`, `S2`…); out of scope | Complete | — |
| 3 | Requirements | FR and NFR tables (§9.2) with the source of each | Complete | Changed only through §14 |
| 4 | Acceptance Criteria | Testable criteria, each linked to its requirements | Complete | Changed only through §14 |
| 5 | Current State Analysis | Behaviour today that must keep working, with file references and the tests that pin it | Complete | — |
| 6 | Proposed Design | Only what changes: components, sequence, data flow, decisions and alternatives; which FRs each part satisfies | Complete | Deviations go to §14 |
| 7 | Architecture Impact | Changed components and packages; regression impact (`regression-impact-analysis` skill for Tier 2–3); ADRs applied or created; findings (`ARCH-nn`) addressed | Complete | — |
| 8 | API / MCP Contract | New or changed tools: declaration, parameters, result fields, errors (§9.2 tables), GitHub endpoint; or `Not applicable — <reason>` | Complete | — |
| 9 | Security Impact | Effect on the token, input handling, untrusted text, results and error messages; risks `RISK-nnn` with mitigation; threat analysis for Tier 3 | Complete | — |
| 10 | Failure Scenarios | Each failure: trigger, behaviour, message the client sees, test | Complete | — |
| 11 | Testing Strategy | Test cases `TC-nnn` (§9.2): new tests, changed tests and why (owner approval), baseline tests before shared-code changes, manual live checks | Complete | — |
| 12 | Implementation Record | **12.1 Plan** (step, change, files, requirements); **12.2 Progress log** (append-only: date, step, what changed, commit, tests run, result; failed runs stay, followed by the fix and the retest) | Plan complete | Log appended per step |
| 13 | Verification Evidence | Dated evidence per AC and TC: automated runs, the PR's CI check, live checks with counts only; the compliance result of §14 | `Not documented` yet | Completed with evidence |
| 14 | Deviations | **14.1 Scope changes** (append-only: date, change, requirements updated, approved by); **14.2 Deviations** (`D-<task>-nn`: deviation, reason, approval) | Empty tables | Appended when they occur |
| 15 | References | Issue, PR link, ADRs, Main System SDD sections, related Feature SDDs; follow-ups with where they are tracked | Complete | PR added |

Rules:
- All 15 sections are mandatory. Never remove, rename or reorder a heading.
- A section that does not apply says `Not applicable — <reason>`.
- Complete the design sections (1–11, and the plan in 12) before asking for approval. Status `In Review` when presented, `Approved` when the owner approves.
- **Implementation starts only after the owner's explicit approval**, recorded in §1.2. Creating a Feature SDD is never approval to implement.
- Complete §12–§14 with actual evidence only. Never fabricate test results, commits, PRs, approvals or implementation details.
- Work outside the approved requirements is a scope change (§14.1, with approval), never a deviation.
- Keep every log row: a failed test run stays visible.

Skeleton:

```markdown
# TASK-NNN: <title>

| Field | Value |
|---|---|
| Document Title | TASK-NNN: <title> |
| Document Type | Feature SDD |
| Document ID | SDD-TASK-NNN |
| Version | 0.1 |
| Status | Draft |
| Created Date | YYYY-MM-DD |
| Last Updated | YYYY-MM-DD |
| Author/Owner | |
| Related Issues | [#n](https://github.com/<owner>/<repo>/issues/n) |
| Related ADRs | |
| Tier | 1 · 2 · 3 |
| Branch | `feature/taskNNN-<short-name>` |
| Pull Request | Not applicable — not yet opened |

## 1. Document Control and Metadata
### 1.1 Open questions
| ID | Question | Proposed answer | Decision (owner, date) |
|---|---|---|---|
### 1.2 Approvals log
| Date | Gate | What was approved | By |
|---|---|---|---|
## 2. Objective
## 3. Requirements
| ID | Requirement | Source | Priority |
|---|---|---|---|
## 4. Acceptance Criteria
| ID | Criterion (testable) | Requirements |
|---|---|---|
## 5. Current State Analysis
## 6. Proposed Design
## 7. Architecture Impact
## 8. API / MCP Contract
## 9. Security Impact
## 10. Failure Scenarios
| Failure | Behaviour | Client sees | Test |
|---|---|---|---|
## 11. Testing Strategy
| ID | Test | Covers | Type | Test class |
|---|---|---|---|---|
## 12. Implementation Record
### 12.1 Plan
| Step | Change | Files | Requirements |
|---|---|---|---|
### 12.2 Progress log
| Date | Step | What changed | Commit | Tests run | Result |
|---|---|---|---|---|---|
## 13. Verification Evidence
| Date | AC / TC | Result | Evidence |
|---|---|---|---|
## 14. Deviations
### 14.1 Scope changes
| Date | Change | Requirements updated | Approved by |
|---|---|---|---|
### 14.2 Deviations
| ID | Deviation from the approved design | Reason | Approved (owner, date) |
|---|---|---|---|
## 15. References
```

### 11.1 Legacy Feature SDDs
TASK-002 to TASK-011 were written before this standard. Their bodies are unchanged dated records. Each `design.md` begins with a note, the metadata block (§3.1, Document Type `Feature SDD (legacy, mapped)`) and a **section map** to the 15 sections above; the original header and body follow unchanged. Their plans and evidence remain in `implementation-plan.md` and `traceability.md` beside them. They are not claimed to comply with §11.

## 12. ADR template

Location `specs/architecture/adr/ADR-NNN-<decision-name>.md`, where `<decision-name>` is the title in lower case with `-` between words.

```markdown
# ADR-NNN: <title>

| Field | Value |
|---|---|
| Document Title | ADR-NNN: <title> |
| Document Type | ADR |
| Document ID | ADR-NNN |
| Version | 1.0 |
| Status | Proposed · Accepted · Superseded by ADR-nnn |
| Created Date | |
| Last Updated | |
| Author/Owner | |
| Related Issues | |
| Related ADRs | |

## 1. Context
## 2. Decision
## 3. Alternatives considered
## 4. Consequences
## 5. Implementation
```

Adding a decision:
1. Take the next free `ADR-NNN` (reserve it first when another task is in progress: `.claude/rules/sdd-workflow.md` §7).
2. Write the ADR file in full; this is the only full record of the decision.
3. Add one row to the ADR index in the Main System SDD §17.1.
4. Name the ADR in every Feature SDD that implements it (§1 Related ADRs).

An ADR's decision is never edited after acceptance; a changed decision is a new ADR that supersedes it. Implementation notes (§5) may be added as tasks apply the decision.

## 13. Feature overview

Location `specs/features/overviews/<feature>.md`. A short page per feature area, not an SDD: an item/value table (purpose, MCP tools, origin, related documents), then origin requirements and open items shared by the feature's tasks. It needs no metadata block, because it holds no design and no approvals. It does not list the tasks by hand; Feature SDDs name their feature in §15.

## 14. Compliance validation

Run this check on every SDD that is created or updated, before presenting it. Report every check that fails or is incomplete; never claim full compliance when a mandatory section is missing.

| # | Validation | Requirement | How to check |
|---|---|---|---|
| 1 | Document type | Correct template for the document type (§2.1) | Location and Document Type row |
| 2 | Metadata | All fields of §3.1 present, in order; no invented values | Read the metadata table |
| 3 | Headings | All mandatory sections present with exact names | `grep -nE '^#{2,4} ' <file>` against §10 or §11 |
| 4 | Section order | Matches the template | Same listing |
| 5 | Formatting | §4.2 conventions | Read |
| 6 | Terminology | Same terms as the Main System SDD glossary | Read |
| 7 | Requirements | IDs follow §7; none reused | Read §3, §4, §11 |
| 8 | Traceability | Every link of §8.1 present and grounded | Read |
| 9 | Diagrams | Titled; current or `[Proposed]` stated | Read |
| 10 | Evidence | No fabricated implementation, test or approval claims | Compare with git log and the task's runs |
| 11 | Preservation | Existing valid content retained | `git diff` of the document |
| 12 | Consistency | No conflict with the Main System SDD or ADRs | Read |

Result block, given when the document is presented and recorded for a Feature SDD in its §13:

```markdown
| # | Check | Result | Note |
|---|---|---|---|
| 1 | Document type | Pass · Fail · Not applicable | |
```
