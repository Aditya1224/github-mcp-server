# Traceability: TASK-008, `get_repository` to the `list_repositories` standard

| Item | Value |
|---|---|
| Task | TASK-008 |
| GitHub issue | [#12](https://github.com/Aditya1224/github-mcp-server/issues/12) |
| Branch | `feature/task008-get-repository` |
| Pull request | To be opened in plan step 4 (description contains `Closes #12`) |
| Commits | To be added per plan step |
| Status | Not started |
| Related | [Feature SDD](SDD.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Compact result DTO instead of raw GitHub JSON (ARCH-04) | FR-02, FR-03, FR-04 | Not met |
| Read-only annotations (ARCH-02) | FR-05 | Not met |
| Accurate description: public or private, untrusted fields (ARCH-05, ARCH-07) | FR-05 | Not met |
| AC: returns only the documented fields | FR-02 | Not met |
| AC: `readOnlyHint: true`, `destructiveHint: false` | FR-05 | Not met |
| AC: description no longer says "public" only | FR-05 | Not met |
| AC: baseline-test changes listed and approved | feature SDD §14.2 | Not met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | §6 | `RepositoryTools.getRepository` | T-GR, B-GR-01 | | |
| FR-02, FR-03 | §5.2 | `RepositoryMapper.toDetail`, `RepositoryDetail` | T-DET, T-GR, T-LIVE-01 | AC-01 | |
| FR-04 | §5.3 | `RepositoryMapper.toDetail` | T-DET, T-GR | | |
| FR-05 | §5.1 | `RepositoryTools` `@McpTool` | T-CON-03, T-SNAP-03 | AC-02, AC-03 | |
| FR-06 | §8 | unchanged checks | B-GR-02 – 08 | | |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 – AC-05 | Not run | |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| AD-01 | To be implemented for `get_repository`, the last tool |
| ARCH-02, 04, 05, 07 | To be resolved for `get_repository` |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
| ARCH-10, L8, L21 shared validator, dot-only names | Later story |
| ARCH-14, L10 redirects for renamed repositories | Later story |
