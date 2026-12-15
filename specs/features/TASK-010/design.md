# Feature SDD: TASK-010, Enterprise SDD review

> **Legacy Feature SDD, mapped (TASK-012).** Written before the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md). Everything below the line is the original record, unchanged except for link targets updated when the files moved. This block adds the standard metadata and maps the document to the 15-section Feature SDD template (standard §11.1); the document is not claimed to comply with that template.

| Field | Value |
|---|---|
| Document Title | Feature SDD: TASK-010, Enterprise SDD review |
| Document Type | Feature SDD (legacy, mapped) |
| Document ID | SDD-TASK-010 |
| Version | 0.2 (as recorded below) |
| Status | Implemented — merged into `develop` ([PR #30, ##31](https://github.com/Aditya1224/github-mcp-server/pull/31)); the original status line below is kept as recorded: "Approved" |
| Created Date | 2026-12-15 (first commit of the file) |
| Last Updated | 2026-12-16 (TASK-012: this block and link targets) |
| Author/Owner | Aditya1224 |
| Related Issues | [#29](https://github.com/Aditya1224/github-mcp-server/issues/29) |
| Related ADRs | [ADR-001](../../architecture/adr/ADR-001-repository-access-scope.md) (AD-01) · [ADR-002](../../architecture/adr/ADR-002-client-controlled-pagination.md) (AD-02) |
| Tier | Not documented (tiers were introduced by TASK-011) |
| Branch | `feature/task010-enterprise-sdd` |
| Pull Request | [#30](https://github.com/Aditya1224/github-mcp-server/pull/30), [#31](https://github.com/Aditya1224/github-mcp-server/pull/31) |

**Section map to the Feature SDD template**

| Standard section | Where in this record |
|---|---|
| 1. Document Control and Metadata | the header table below; §8 Open questions |
| 2. Objective | §1 Objective and scope |
| 3. Requirements | §3 Requirements |
| 4. Acceptance Criteria | §7 Acceptance criteria |
| 5. Current State Analysis | §2 Current state |
| 6. Proposed Design | §4 Design |
| 7. Architecture Impact | Not present in this document |
| 8. API / MCP Contract | Not present in this document |
| 9. Security Impact | §5 Risks |
| 10. Failure Scenarios | Not present in this document |
| 11. Testing Strategy | §6 Checks |
| 12. Implementation Record | [implementation-plan.md](implementation-plan.md) |
| 13. Verification Evidence | [traceability.md](traceability.md) |
| 14. Deviations | [traceability.md](traceability.md) |
| 15. References | the header table below |

---


| Item | Value |
|---|---|
| Task | TASK-010 |
| GitHub issue | [#29](https://github.com/Aditya1224/github-mcp-server/issues/29) |
| Feature | [Documentation](../overviews/documentation.md) |
| Status | Approved |
| Version | 0.2 |
| Date | 2026-12-15 |
| Related | [Implementation plan](implementation-plan.md) · [Traceability](traceability.md) · [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft, from the owner's request for a Principal-Architect review of the SDD |
| 0.2 | 2026-12-15 | Approved by the owner; OQ-01 to OQ-04 as proposed |

This document holds design only. Evidence, commits and deviations go in [traceability.md](traceability.md) (sdd-workflow §7).

## 1. Objective and scope

### 1.1 Objective
Bring `sdd/SDD.md` to the standard an enterprise architecture board expects for a Java Spring Boot + Spring AI MCP server. Review the SDD and apply the improvements in the SDD itself. No code changes.

### 1.2 In scope
- **S1:** MCP tool contracts: how results are sent, size limits, the error contract, and a compatibility and versioning policy.
- **S2:** Authentication and secrets: the token lifecycle, the permissions each tool needs, and a threat model.
- **S3:** Rate limits and retries: quota per call, the retry budget, and worst-case latency.
- **S4:** Observability: the current state and a target design.
- **S5:** Failure modes, design trade-offs, and non-functional requirements.
- **S6:** Every unverified statement marked [ASSUMPTION]; every undecided detail marked [TBD].
- **S7:** New design gaps proposed as architecture-review findings, with roadmap rows.

### 1.3 Out of scope
- Java source, tests, `pom.xml` and `application.yml`.
- Fixing any gap. This story only records gaps.
- Merged story folders.

### 1.4 Relationship to existing decisions
- Applies TASK-009's rules (sdd-workflow §7).
- Raises the `SDD.md` size limit set by D-009-01 (OQ-01).
- References AD-01, AD-02, and ARCH-09, -10, -14, -20 and -22.

## 2. Current state
`SDD.md` v2.0 (787 lines) describes the implementation accurately but lacks:
- an output and error contract, and a compatibility policy;
- a token lifecycle, permissions per tool, and a threat model;
- a quota and latency budget;
- an observability design;
- a failure-mode analysis;
- trade-offs and non-functional requirements.

## 3. Requirements

| ID | Requirement | Scope |
|---|---|---|
| FR-01 | `SDD.md` has a tool contract and compatibility section | S1 |
| FR-02 | `SDD.md` covers the token lifecycle, the permissions per tool, and a STRIDE threat model | S2 |
| FR-03 | `SDD.md` states quota per call, the retry budget, and worst-case latency per call | S3 |
| FR-04 | `SDD.md` states current observability and a target design that needs approval before any logger is added | S4 |
| FR-05 | `SDD.md` has a failure-mode table, a trade-off table, and non-functional requirements | S5 |
| FR-06 | `[ASSUMPTION]` and `[TBD]` are defined in the label table and used for every unverified or undecided item | S6 |
| FR-07 | New gaps become proposed findings in the architecture review, with roadmap rows (OQ-02) | S7 |
| NFR-01 | `SDD.md` is at most 1,150 lines (1,000 per OQ-01; raised by D-010-02); the review is at most 500 lines (450 in v0.2; raised by D-010-01) | |
| NFR-02 | No stale state (sdd-workflow §7); every link resolves; only files under `sdd/` change | |

## 4. Design

| Requirement | Where it goes in `SDD.md` |
|---|---|
| FR-01 | §8.5 Tool contract and compatibility policy |
| FR-02 | §10.4 Token lifecycle and secret handling · §10.5 Token permissions per tool · §10.6 Threat model |
| FR-03 | §9.1 Quota, retry budget and latency |
| FR-04 | §11.2 Observability |
| FR-05 | §13.4 Failure-mode analysis (F1–F18) · §17 Design trade-offs · §18 Non-functional requirements |
| FR-06 | "How to read this document" label table |

Rules:
- Every fact was checked in the code and configuration.
- External behaviour (GitHub, JDK, Spring AI, MCP clients) is `[ASSUMPTION]`.
- Proposed future work is not listed in `SDD.md`. It goes to the review roadmap (sdd-workflow §7); `SDD.md` marks the open point `[TBD]`.

**Gaps that become findings (FR-07).** Numbers are reserved first (sdd-workflow §6.5):

| Gap | `SDD.md` |
|---|---|
| No output schema and no error codes, so clients cannot validate results | §8.5 |
| `get_issue` body not bounded; response bodies read whole with no size cap | §8.5, §13.4 F12 |
| A call the client cancels is not cancelled on the server | §9.1, §13.4 F14 |
| No versioning or deprecation rule for tool changes | §8.5 |

## 5. Risks

| Risk | Mitigation |
|---|---|
| Wrong statements about external systems | Marked `[ASSUMPTION]`; the owner checks the list |
| The SDD grows back into a logbook | Only design content; the §7 checks (T-DOC-01, T-DOC-02) are re-run |
| `[TBD]` items are forgotten | Each needs-work item has a roadmap row (FR-07) |

## 6. Checks

| ID | Check |
|---|---|
| T-DOC-01 | No commit hash, PR or issue state, or test count in the changed documents |
| T-DOC-02 | No finding status outside the review |
| T-DOC-03 | Each new section exists (FR-01 to FR-05); the label table defines `[ASSUMPTION]` and `[TBD]` |
| T-DOC-04 | Every relative link resolves |
| T-DOC-05 | Line counts (NFR-01); `git diff --stat` shows only `sdd/` |
| T-REG-01 | `./mvnw test` and CI pass |

## 7. Acceptance criteria

| AC | Criterion | Check |
|---|---|---|
| AC-01 | Every issue #29 area has a section in `SDD.md` | T-DOC-03 |
| AC-02 | Unverified statements are `[ASSUMPTION]`; undecided details are `[TBD]` | Owner review |
| AC-03 | No stale state; links resolve | T-DOC-01, T-DOC-02, T-DOC-04 |

## 8. Open questions

| ID | Question | Proposed answer | Decision |
|---|---|---|---|
| OQ-01 | `SDD.md` size limit, now 800 (D-009-01). The enterprise sections bring it to about 985 lines. | Raise the limit to 1,000 | As proposed (owner, 2026-12-15) |
| OQ-02 | New findings (four gaps, §4) | Reserve ARCH-26 to ARCH-29 with a one-line "Proposed" PR to `develop`, then write them in full in the review, with roadmap rows | As proposed (owner, 2026-12-15) |
| OQ-03 | Place the sections inside `SDD.md`, or in a separate document? | Inside `SDD.md`, as requested | As proposed (owner, 2026-12-15) |
| OQ-04 | Owner check of the `[ASSUMPTION]` list | Accept them as assumptions now; check each before relying on it | As proposed (owner, 2026-12-15) |
