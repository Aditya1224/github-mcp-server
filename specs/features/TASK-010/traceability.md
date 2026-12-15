# Traceability: TASK-010, Enterprise SDD review

| Item | Value |
|---|---|
| Task | TASK-010 |
| GitHub issue | [#29](https://github.com/Aditya1224/github-mcp-server/issues/29) |
| Branch | `feature/task010-enterprise-sdd` |
| Pull request | [#31](https://github.com/Aditya1224/github-mcp-server/pull/31) to `develop`; finding numbers reserved in [#30](https://github.com/Aditya1224/github-mcp-server/pull/30) |
| Commits | `680ae15` step 0 · `96a08bd` step 1 enterprise sections · `9a38413` step 2 reserve ARCH-26 to ARCH-29 · `43744d8` step 3 findings and roadmap, D-010-01 · `4ec71e5` step 3b ARB layout and snapshot, D-010-02, D-010-03 · `c2972e6` step 3c section references · `9cc254b` step 3d learning guide, D-010-04 · step 4 traceability (this file) |
| Related | [Story SDD](design.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements |
|---|---|
| MCP tool contracts | FR-01 |
| Authentication, token and secret handling | FR-02 |
| Rate limits and retries | FR-03 |
| Observability | FR-04 |
| Failure modes, trade-offs | FR-05 |
| [ASSUMPTION] and [TBD] flags | FR-06 |

## 2. Requirements to documents and checks

| Requirement | Document | Check |
|---|---|---|
| FR-01 to FR-06 | `sdd/SDD.md` | T-DOC-03 |
| FR-07 | `sdd/architecture-review.md` | Diff review |
| NFR-01, NFR-02 | all | T-DOC-01, T-DOC-02, T-DOC-04, T-DOC-05 |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Met | T-DOC-03: every issue #29 area has its section in `SDD.md` v3.0: contracts §4.7, token and threats §5.4–§5.6, quota and retries §6.1, failure modes §6.5, observability and SLOs §7.2–§7.3, trade-offs §8.4; the label table defines `[ASSUMPTION]` and `[TBD]` |
| AC-02 | Met | Owner review of steps 1, 3 and 3b; external behaviour marked `[ASSUMPTION]`, undecided items `[TBD]` |
| AC-03 | Met | T-DOC-01: no stale state (the only hits are the learning guide explaining the rule). T-DOC-02: no finding status outside the review. T-DOC-04: links resolve |

## 4. Verification evidence

Checks run on 2026-12-15, after the branch was updated from `develop`.

| Check | Result |
|---|---|
| Changed paths | Only `sdd/`, `.claude/arch-snapshot.md` and `docs/SDD-Learning-Guide.md` (D-010-03, D-010-04); no Java source, `pom.xml` or `application.yml` |
| Restructure | Script move of every v2.1 block; a line-by-line comparison found no lost content (the differences are the version row, the replaced context diagram and renumbered references) |
| T-DOC-04 | 92 relative links resolve; every reference to a system-SDD section resolves (the 3 unmatched point to story SDDs) |
| Review | 29 finding IDs, each once; 15 open with one status line each |
| T-DOC-05 | `SDD.md` 1,132 lines (limit 1,150, D-010-02); review 466 lines (limit 500, D-010-01) |
| T-REG-01 | `./mvnw test` passed locally after every step; CI result on the PR |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|
| D-010-01 | NFR-01: the `architecture-review.md` limit is raised from 450 to 500 lines. The four new findings ARCH-26 to ARCH-29, written as compact paragraphs, bring the review to 466 lines. | Owner, 2026-12-15 |
| D-010-02 | NFR-01: the `SDD.md` limit is raised from 1,000 to 1,150 lines. The owner asked for an ARB-structured SDD (executive summary, diagrams, ADR index, SLOs, risk register); v3.0 has 1,132 lines, including a section map for references written against v2.1. | Owner, 2026-12-15 |
| D-010-03 | R-1 (only `sdd/` changes): `.claude/arch-snapshot.md` is added at the owner's request, as a digest of structural facts derived from `SDD.md` v3.0; `SDD.md` stays the source of truth. | Owner, 2026-12-15 |
| D-010-04 | R-1 (only `sdd/` changes): `docs/SDD-Learning-Guide.md` is added at the owner's request, a beginner guide that explains `SDD.md` v3.0 section by section; `SDD.md` stays the source of truth. | Owner, 2026-12-15 |

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| [ASSUMPTION] statements about GitHub, the JDK, Spring AI and MCP clients (OQ-04) | Check each before relying on it |
| [TBD] decisions listed in SDD §1.4 (versioning, data classification, token runbook, SLOs, ADRs for trade-offs) | Owner or board decision; work items are in the review roadmap |
