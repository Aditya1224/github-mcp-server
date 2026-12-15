# Feature SDD: TASK-nnn, <Feature title>

<!-- TEMPLATE. Copy to sdd/features/<feature>/TASK-nnn/ and rename (feature-sdd-template.md -> SDD.md, implementation-plan-template.md -> implementation-plan.md, traceability-template.md -> traceability.md). Then fix the links: change "../" to "../../../" and drop "-template" from the three sibling file names (feature-sdd-template.md -> SDD.md). Delete this comment. -->

| Item | Value |
|---|---|
| Task | TASK-nnn |
| GitHub issue | #<n> |
| Branch | `feature/task<nnn>-<short-name>` |
| Status | Draft / Approved / Implemented |
| Document version | 0.1 |
| Document date | YYYY-MM-DD |
| Parent documents | [SDD.md](../SDD.md) · [Architecture review](../architecture-review.md) · [Architecture decisions](../architecture/architecture-decisions.md) |
| Related | [Implementation plan](implementation-plan-template.md) · [Traceability](traceability-template.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | YYYY-MM-DD | First draft |

### How to read this document
Status labels: **[Implemented]**, **[Verified]**, **[Limitation]**, **[Proposed]** (see `.claude/rules/sdd-workflow.md`).

<!-- This document holds design only: problem, scope, requirements, decisions, contracts, risks, test design, acceptance criteria and open questions. Verification evidence, commits and deviations go in traceability.md. Never record current git, PR or issue state, or test-suite counts (sdd-workflow §7). -->

---

## 1. Objective and scope
### 1.1 Objective
### 1.2 In scope
<!-- Number the scope items S1, S2, ... so requirements can cite them. -->
### 1.3 Out of scope
### 1.4 Relationship to existing decisions
<!-- Which AD-nn and ARCH-nn this feature implements or affects. -->

## 2. Current implementation and limitations
### 2.1 Behaviour before this feature
### 2.2 Limitations this feature addresses
### 2.3 Limitations this feature does not address

## 3. Functional requirements
| ID | Requirement | Source |
|---|---|---|
| FR-01 | | S1 |

## 4. Non-functional requirements
| ID | Category | Requirement | How it is measured |
|---|---|---|---|
| NFR-01 | | | |

## 5. MCP input contract
### 5.1 Tool declaration
<!-- name, title, description, annotations (readOnlyHint, destructiveHint, idempotentHint, openWorldHint) -->
### 5.2 Parameters
| Name | Type | Required | Default | Rules |
|---|---|---|---|---|
### 5.3 Expected schema in `tools/list`
### 5.4 Call examples

## 6. MCP response contract
### 6.1 Envelope
### 6.2 Item DTO
### 6.3 Examples
### 6.4 Error results

## 7. GitHub REST API integration design
### 7.1 Endpoint
### 7.2 Token requirements
### 7.3 Changes to `GitHubApiClient`
### 7.4 Sequence
<!-- Mermaid sequenceDiagram -->

## 8. Pagination design
<!-- Reuse the `pagination` package (AD-02). State default and maximum page size. -->

## 9. Validation and error handling
### 9.1 Input validation (fixed messages, before any network call)
### 9.2 GitHub and transport errors
### 9.3 Response-parsing errors

## 10. Security considerations
### 10.1 Credentials
### 10.2 Private data exposure (AD-01)
### 10.3 Untrusted content (ARCH-05)
### 10.4 Input handling

## 11. Technical component impact
### 11.1 New and changed types
### 11.2 Class diagram
### 11.3 Dependency direction
### 11.4 Files affected

## 12. Dependencies and regression risks
<!-- Output of the regression-impact-analysis skill. -->
### 12.1 Shared changes and their effect on other tools
### 12.2 Regression risks
### 12.3 Prerequisites and follow-ups

## 13. Requirements traceability
See [Traceability](traceability-template.md).

## 14. Test strategy
### 14.1 Unit tests
### 14.2 Client tests (stub HTTP server)
### 14.3 Tool tests (Mockito)
### 14.4 Contract test
### 14.5 Security tests
### 14.6 Manual live verification
### 14.7 Regression gate

## 15. Acceptance criteria
| ID | Criterion | Verified by |
|---|---|---|
| AC-01 | | |

## 16. Open questions and assumptions
### 16.1 Open questions
| ID | Question | Proposed answer | Decision (date) |
|---|---|---|---|
### 16.2 Assumptions

## 17. Implementation
See [Traceability](traceability-template.md): verification evidence, commits and deviations. This document is not changed after approval except to record decisions, approved deviations (by ID) and `[Proposed]` → `[Implemented]` / `[Verified]`.
