# Traceability: TASK-008, `get_repository` to the `list_repositories` standard

| Item | Value |
|---|---|
| Task | TASK-008 |
| GitHub issue | [#12](https://github.com/Aditya1224/github-mcp-server/issues/12) |
| Branch | `feature/task008-get-repository` |
| Pull request | [#25](https://github.com/Aditya1224/github-mcp-server/pull/25) (description contains `Closes #12`) |
| Commits | `512221b`, `7050e0b` (step 0), `2118d98` (1), `d317cc2` (2), `5a69b2d` (3), documentation commit (step 5) |
| Related | [Feature SDD](design.md) · [Implementation plan](implementation-plan.md) |

## 1. Issue to requirements

| Issue item | Requirements | Status |
|---|---|---|
| Compact result DTO instead of raw GitHub JSON (ARCH-04) | FR-02, FR-03, FR-04 | Met |
| Read-only annotations (ARCH-02) | FR-05 | Met |
| Accurate description: public or private, untrusted fields (ARCH-05, ARCH-07) | FR-05 | Met |
| AC: returns only the documented fields | FR-02 | Met |
| AC: `readOnlyHint: true`, `destructiveHint: false` | FR-05 | Met |
| AC: description no longer says "public" only | FR-05 | Met |
| AC: baseline-test changes listed and approved | feature SDD §14.2 | Met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | §6 | `RepositoryTools.getRepository` | T-GR-01, T-GR-04, B-GR-01, T-LIVE-01 | | [Verified] |
| FR-02 | §5.2 | `RepositoryMapper.toDetail`, `toJson(RepositoryDetail)`, `RepositoryDetail` | T-DET-01, T-DET-04, T-GR-01, T-LIVE-01 | AC-01 | [Verified] |
| FR-03 | §5.2 | `RepositoryMapper` (`text`, `integer`, `nestedText`, `bool`) | T-DET-02, T-DET-04 | AC-01 | [Implemented] |
| FR-04 | §5.3 | `RepositoryMapper.toDetail` | T-DET-03, T-GR-02 | | [Implemented] |
| FR-05 | §5.1 | `RepositoryTools` `@McpTool` title, annotations, description | T-CON-03, T-SNAP-03, JAR probe | AC-02, AC-03 | [Verified] |
| FR-06 | §8 | unchanged checks | B-GR-02 – 08, T-GR-03 | | [Implemented] |
| NFR-01 | §4 | `RepositoryMapper.toJson(RepositoryDetail)` | T-DET-04 (worst case) | | [Implemented] |
| NFR-02 | §4 | `RepositoryTools.getRepository` | T-GR-01 | | [Implemented] |
| NFR-03 | §10 | allow-listed fields; description | T-GR-04, T-DET-04, T-CON-03, T-LIVE-01 | AC-03 | [Verified] |
| NFR-04 | §11 | package-private `RepositoryDetail` | `PackageDependencyTest` | | [Implemented] |
| NFR-05 | §12 | existing `RepositoryMapper` methods unchanged | `RepositoryMapperTest`, `RepositoryToolsTest`, snapshot, JAR probe | AC-05 | [Verified] |
| NFR-06 | §4 | no change to shared code or build files | T-REG-01, diff review | | [Implemented] |

## 3. Tests

| Test ID | Class |
|---|---|
| T-DET-01 – 04 | `repository/RepositoryDetailMapperTest` |
| T-GR-01 – 04 | `repository/RepositoryDetailToolsTest` |
| T-CON-03 | `ToolContractTest.getRepositoryContract` |
| T-SNAP-03 | `ToolSnapshotTest` with `src/test/resources/contract/tools-list.json` |
| B-GR | `repository/RepositoryToolsBaselineTest`, changed per feature SDD §14.2 |
| T-REG-01 | Full suite: 391 testcases, 0 failures, 1 skipped; CI on PR #25 |
| T-LIVE-01 | Manual, feature SDD §17.3 |

## 4. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Met | T-DET-01, T-DET-04, T-GR-01, T-LIVE-01 |
| AC-02 | Met | T-CON-03, snapshot, JAR probe |
| AC-03 | Met | T-CON-03 |
| AC-04 | Met | Feature SDD §14.2, OQ-04 |
| AC-05 | Met | Snapshot diff, JAR probe, other tools' tests unchanged |

## 5. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| AD-01 | Implemented for `get_repository`; now implemented for all four tools |
| ARCH-02, 04, 07 | Resolved |
| ARCH-05 | Resolved; residual risk recorded as SDD limitation L14 |

## 6. Deviations

| ID | Summary | Approved |
|---|---|---|
| None | | |

## 7. Gaps and follow-ups

| Gap | Action |
|---|---|
| ARCH-10, L8, L21 shared validator, dot-only names | Later story (OQ-03) |
| ARCH-14, L10 redirects for renamed repositories | Later story |
| L20 replies lost with overlapping calls (seen again in step 4) | Open limitation |
| `StdioProtocolChannelTest` temporary-folder cleanup on Windows (seen once in step 2) | Watch; separate fix if it recurs |
