# TASK-nnn: <title>

<!-- TEMPLATE. Copy to sdd/features/<feature>/TASK-nnn/SDD.md, change "../" in links to "../../../", and delete this comment.
     Keep only the sections the tier needs (.claude/rules/sdd-workflow.md §3); delete the rest, or write "N/A: <reason>" where the absence needs explaining.
     Never record branch or PR state, or test-suite counts (sdd-workflow §9). The logs in §12–§14 are append-only. -->

| Item | Value |
|---|---|
| Issue | [#n](https://github.com/<owner>/<repo>/issues/n) |
| Feature | [<feature>](../SDD.md) |
| Tier | 1 Bug fix · 2 Feature · 3 Architecture, security or shared code |
| Status | Draft · Approved · Verified · Done |
| Branch | `feature/tasknnn-<short-name>` |
| PR | Link, added when opened |
| Related | [SDD.md](../SDD.md) · [Architecture review](../architecture-review.md) · [Decisions](../architecture/architecture-decisions.md) |

## 1. Problem and objective
<!-- All tiers. What is wrong or missing, and what will be true afterwards. -->

## 2. Scope
<!-- All tiers. Number the items S1, S2 … so requirements can cite them. -->
| ID | In scope |
|---|---|

**Out of scope:**

## 3. Baseline: current behaviour
<!-- All tiers. What exists today and must keep working. Name the tests that pin it. -->

## 4. Requirements
<!-- All tiers. Every FR has at least one automated test. NFRs only where relevant. -->
| ID | Requirement | Tests | Acceptance |
|---|---|---|---|
| FR-01 | | | AC-01 |

## 5. Design
<!-- Tier 2–3. Only what changes. For a tool: declaration, parameters, result, errors (fixed messages), GitHub endpoint, sequence. Status labels: sdd-workflow §8. -->

## 6. Decisions
<!-- Tier 2–3. AD-nn applied; a new decision is written in full in architecture-decisions.md (Tier 3). Findings addressed (ARCH-nn). -->

## 7. Impact and regression analysis
<!-- Tier 2–3. Output of the regression-impact-analysis skill: changed elements, affected tools, risks, tests that cover them, baseline tests to add first. -->

## 8. Security and risks
<!-- Tier 3, or any change to the token, input handling, results or error messages. -->
| Risk | Mitigation |
|---|---|

## 9. Test strategy
<!-- All tiers. New tests with IDs; existing tests that change, and why (owner approval); manual live checks. -->

## 10. Plan
<!-- Tier 2–3. One step per reviewable change. Design approval (gate A) covers all steps. -->
| Step | Change | Files | Requirements |
|---|---|---|---|
| 0 | Issue, branch, this document | | |

## 11. Open questions
| ID | Question | Proposed answer | Decision (owner, date) |
|---|---|---|---|

## 12. Progress log
<!-- Append-only. One row per step, commit or test run, including failures. A failed run stays, followed by the fix and the retest. -->
| Date | Step | What changed | Commit | Tests run | Result |
|---|---|---|---|---|---|

## 13. Approvals log
<!-- Append-only. Gates: sdd-workflow §4. -->
| Date | Gate | What was approved | By |
|---|---|---|---|

## 14. Scope changes
<!-- Append-only. Any requirement added, changed or removed after gate A. Never use a deviation to add scope. -->
| Date | Change | Requirements updated | Approved by |
|---|---|---|---|

## 15. Deviations
| ID | Deviation from the approved design | Reason | Approved (owner, date) |
|---|---|---|---|

## 16. Acceptance and evidence
<!-- Dated. Test IDs, the PR's CI check, live checks with counts only. -->
| AC | Result | Evidence |
|---|---|---|

## 17. Follow-ups
| Gap | Where it is tracked (issue or ARCH-nn) |
|---|---|

## 18. Document history
| Version | Date | Change |
|---|---|---|
| 0.1 | YYYY-MM-DD | First draft |
