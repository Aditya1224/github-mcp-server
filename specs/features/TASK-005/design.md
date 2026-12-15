# Feature SDD: TASK-005, Package by feature

> **Legacy Feature SDD, mapped (TASK-012).** Written before the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md). Everything below the line is the original record, unchanged except for link targets updated when the files moved. This block adds the standard metadata and maps the document to the 15-section Feature SDD template (standard §11.1); the document is not claimed to comply with that template.

| Field | Value |
|---|---|
| Document Title | Feature SDD: TASK-005, Package by feature |
| Document Type | Feature SDD (legacy, mapped) |
| Document ID | SDD-TASK-005 |
| Version | 1.0 (as recorded below) |
| Status | Implemented — merged into `develop` ([PR #19](https://github.com/Aditya1224/github-mcp-server/pull/19)); the original status line below is kept as recorded: "Implemented and verified (approved by the project owner 2026-12-15)" |
| Created Date | 2026-12-15 (first commit of the file) |
| Last Updated | 2026-12-16 (TASK-012: this block and link targets) |
| Author/Owner | Aditya1224 |
| Related Issues | [#9](https://github.com/Aditya1224/github-mcp-server/issues/9) |
| Related ADRs | Not applicable — no ADR named in this document |
| Tier | Not documented (tiers were introduced by TASK-011) |
| Branch | `feature/task005-package-by-feature` |
| Pull Request | [#19](https://github.com/Aditya1224/github-mcp-server/pull/19) |

**Section map to the Feature SDD template**

| Standard section | Where in this record |
|---|---|
| 1. Document Control and Metadata | the header table below; §16 Open questions and assumptions |
| 2. Objective | §1 Objective and scope |
| 3. Requirements | §3 Functional requirements; §4 Non-functional requirements |
| 4. Acceptance Criteria | §15 Acceptance criteria |
| 5. Current State Analysis | §2 Current implementation and limitations |
| 6. Proposed Design | §5.–10 MCP contracts, GitHub API, pagination, validation, security |
| 7. Architecture Impact | §11 Technical component impact; §12 Dependencies and regression risks |
| 8. API / MCP Contract | §5.–10 MCP contracts, GitHub API, pagination, validation, security |
| 9. Security Impact | §5.–10 MCP contracts, GitHub API, pagination, validation, security |
| 10. Failure Scenarios | §5.–10 MCP contracts, GitHub API, pagination, validation, security |
| 11. Testing Strategy | §13 Requirements traceability; §14 Test strategy |
| 12. Implementation Record | §17 Implementation record; [implementation-plan.md](implementation-plan.md) |
| 13. Verification Evidence | §17 Implementation record; [traceability.md](traceability.md) |
| 14. Deviations | §17 Implementation record; [traceability.md](traceability.md) |
| 15. References | the header table below |

---


| Item | Value |
|---|---|
| Task | TASK-005 |
| GitHub issue | [#9](https://github.com/Aditya1224/github-mcp-server/issues/9) |
| Branch | `feature/task005-package-by-feature` |
| Status | **Implemented and verified** (approved by the project owner 2026-12-15) |
| Document version | 1.0 |
| Document date | 2026-12-15 |
| Parent documents | [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) · [Architecture decisions](../../architecture/SDD.md#17-architecture-decisions) |
| Related | [Implementation plan](implementation-plan.md) · [Traceability](traceability.md) · [Feature overview](../overviews/code-structure.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved. OQ-01 to OQ-04 decided as proposed. |
| 1.0 | 2026-12-15 | Implemented and verified (§17). No deviations. |

### How to read this document
Status labels: **[Implemented]**, **[Verified]**, **[Limitation]**, **[Proposed]** (see `.claude/rules/sdd-workflow.md`). Since v1.0 everything in §1–§16 is implemented as designed; evidence is in §17.3. Template sections that do not apply to a refactoring without behaviour change are marked *Not applicable*.

---

## 1. Objective and scope

### 1.1 Objective
Organise the code **by feature** so that everything about one GitHub area (its tools, DTOs, mapping and validation) lives in one package, shared infrastructure lives in clearly named shared packages, and the dependency rules between them are checked automatically. **No behaviour changes**: MCP clients see exactly the same tools.

### 1.2 In scope
| ID | Item |
|---|---|
| S1 | Package `config` becomes `github`: `GitHubApiClient`, `GitHubProperties`, `GitHubResponse` (ARCH-15: a client is not configuration) |
| S2 | `RepositoryTools` is split: `list_repositories` and `get_repository` move to `repository.RepositoryTools`; `list_issues` and `get_issue` move to the new `issue.IssueTools`. The package `tools` is removed. |
| S3 | `GithubMcpServerApplication` becomes `GitHubMcpServerApplication` (consistent "GitHub" capitalisation); its test is renamed to match |
| S4 | Classes used only inside their feature package become package-private (OQ-02) |
| S5 | Automated checks of the package rules (§11.3): `PackageDependencyTest` (OQ-01) |
| S6 | A snapshot test of the full published `tools/list`, captured **before** any move, so any change to what clients see fails the build |
| S7 | Rules, SDD, diagrams and README updated to the new layout |

### 1.3 Out of scope
- Any change to a tool's name, description, parameters, annotations, endpoint, validation or result. The quirks pinned by the baseline tests stay (for example `toLowerCase()` without `Locale.ROOT` in `list_issues`, ARCH-17, and the duplicated owner/repository checks, ARCH-10). TASK-007 and TASK-008 change those tools.
- A shared input validator (ARCH-10) and a `GitHubClient` interface (L7). Both change code, not only its location.
- New dependencies (no ArchUnit; OQ-01).

### 1.4 Relationship to existing decisions
- **ARCH-15** ("client class in `config` package"): resolved by S1. The "no abstraction" part stays open (L7).
- **TASK-002 NFR-08** ("`pagination` must not import from feature packages"): now checked by a test instead of a code review (S5).
- **coding-standards §2** (package table) is rewritten (§11.3).

## 2. Current implementation and limitations

### 2.1 Behaviour before this feature
```text
com.aditya.github.mcp
├── GithubMcpServerApplication
├── config/       GitHubApiClient, GitHubProperties, GitHubResponse
├── pagination/   LinkHeader, PageInfo, PageRequest
├── repository/   RepositoryMapper, RepositoryPage, RepositorySummary, RepositoryVisibility
└── tools/        RepositoryTools  (all four @McpTool methods)
```
Packages are organised partly by layer (`config`, `tools`) and partly by feature (`repository`, `pagination`). The repository DTOs are `public` only because the tool class sits in another package. The `pagination` import rule is checked by reading the code.

### 2.2 Limitations this feature addresses
ARCH-15 (package part); mixed package styles; issue tools inside a class named `RepositoryTools`; unchecked dependency rules.

### 2.3 Limitations this feature does not address
L7 (no client interface), L8/ARCH-10 (duplicated validation), and every tool-behaviour finding.

## 3. Functional requirements
| ID | Requirement | Source |
|---|---|---|
| FR-01 | The published `tools/list` (names, titles, descriptions, input schemas, `required` lists, annotations) is identical before and after, compared per tool | S6 |
| FR-02 | Every tool returns the same result and the same error message for the same input as before | S2 |
| FR-03 | The packages and classes are as in §11.1 | S1–S4 |
| FR-04 | The package rules in §11.3 are checked on every build | S5 |

## 4. Non-functional requirements
| ID | Category | Requirement | How it is measured |
|---|---|---|---|
| NFR-01 | Change discipline | Production code is **moved, not changed**: apart from `package`, `import`, class names and access modifiers, the method bodies and annotations are identical | Rename-aware diff review (`git diff -M`), T-REG-02 |
| NFR-02 | Test discipline | Existing tests change **only** in `package`, `import` and type-name lines, and the one startup log assertion that names the renamed class (OQ-03). No assertion, input or expected value changes. | T-REG-02 |
| NFR-03 | History | Files are moved with `git mv` so `git log --follow` keeps their history | `git log --follow` on a moved file |
| NFR-04 | Dependencies | No new dependency; `pom.xml` unchanged | Diff review |

## 5.–10. MCP contracts, GitHub API, pagination, validation, security
*Not applicable.* Nothing changes. FR-01 and FR-02 guard this.

## 11. Technical component impact

### 11.1 Target layout
```text
com.aditya.github.mcp
├── GitHubMcpServerApplication          (renamed)
├── github/                             (was config/)  shared GitHub infrastructure
│   ├── GitHubApiClient                 public
│   ├── GitHubProperties                public
│   └── GitHubResponse                  public
├── pagination/                         shared, unchanged
│   ├── LinkHeader, PageInfo, PageRequest   public
├── repository/                         feature: repositories
│   ├── RepositoryTools                 public, @Component: list_repositories, get_repository
│   ├── RepositoryMapper                package-private (OQ-02)
│   ├── RepositoryVisibility            package-private (OQ-02)
│   ├── RepositoryPage                  package-private (OQ-02)
│   └── RepositorySummary               package-private (OQ-02)
└── issue/                              feature: issues (new)
    └── IssueTools                      public, @Component: list_issues, get_issue
```
Tests mirror the same packages. `RepositoryToolsBaselineTest` is split along the same line: its `list_issues` and `get_issue` groups move to `issue/IssueToolsBaselineTest`.

### 11.2 Why these names
- **`github`** says what the package is about (talking to GitHub), the same way `pagination` does. `client` was considered, but `GitHubProperties` and `GitHubResponse` belong with the client and are not clients.
- **`repository`** keeps its name, so the diff stays small. Its meaning in this project (a GitHub repository, not a Spring Data repository) is stated in the package Javadoc and in coding-standards §2.
- **Tool classes live in their feature package.** This is the main point of packaging by feature: adding a feature means adding one package.

### 11.3 Package rules (checked by `PackageDependencyTest`)
| Package | May import from the project | Must not import |
|---|---|---|
| root (`GitHubMcpServerApplication`) | nothing | — |
| `github` | nothing | `pagination`, any feature package |
| `pagination` | nothing | `github`, any feature package (TASK-002 NFR-08) |
| `repository`, `issue` (features) | `github`, `pagination` | another feature package |

The test reads the `import` lines of every file under `src/main/java` (plain JDK code, no new dependency) and fails on any import that breaks the table. It also fails if a file in a feature package uses `System.out`/`System.err` (coding-standards §6).

### 11.4 Class diagram (target)
```mermaid
classDiagram
    direction LR
    class RepositoryTools {
        +listRepositories(visibility, page, perPage) String
        +getRepository(owner, repo) String
    }
    class IssueTools {
        +listIssues(owner, repo, state) String
        +getIssue(owner, repo, issueNumber) String
    }
    class GitHubApiClient {
        +get(endpoint) String
        +getResponse(endpoint) GitHubResponse
    }
    RepositoryTools --> GitHubApiClient
    IssueTools --> GitHubApiClient
    RepositoryTools ..> RepositoryMapper
    RepositoryTools ..> PageRequest
    RepositoryTools ..> PageInfo
    RepositoryTools ..> LinkHeader
```

## 12. Dependencies and regression risks
| Risk | Mitigation |
|---|---|
| A tool changes when it moves (annotation lost, description edited, parameter renamed) | Snapshot test S6 written **first**, compared per tool; `ToolContractTest` and both baseline tests unchanged in substance |
| The order of tools in `tools/list` changes with two tool classes | Order is not part of the MCP contract; the snapshot compares per tool name. Recorded in §17. |
| Spring does not find `IssueTools` | It is `@Component` under the `@SpringBootApplication` package; the contract tests require 4 tools |
| A moved test is edited by mistake beyond package and imports | T-REG-02 diff check |
| Docs, skills and the agent still name `config`, `tools` or `GithubMcpServerApplication` | Step 0 lists every reference; the documentation step updates them; a final `grep` must find none outside history |
| Startup log line in `StdioProtocolChannelTest` names the old class | Changed with the rename (OQ-03) |

## 13. Requirements traceability
See [Traceability](traceability.md).

## 14. Test strategy
| ID | Test | Type |
|---|---|---|
| T-SNAP-01 | `ToolSnapshotTest`: the published `tools/list`, serialised per tool and sorted by name, equals `src/test/resources/contract/tools-list.json`, captured from the code **before** the move | Spring context |
| T-ARCH-01 | `PackageDependencyTest`: the rules of §11.3 hold for every file under `src/main/java` | Unit (file scan) |
| T-ARCH-02 | `PackageDependencyTest` fails on a deliberately added forbidden import (checked once, not committed) | Negative check |
| T-REG-01 | Full suite passes after every step, locally and in CI | `./mvnw test` |
| T-REG-02 | Rename-aware diff of moved tests and production classes shows only `package`, `import`, type-name and access-modifier lines (plus the one log string of OQ-03) | `git diff -M` review, recorded in §17 |
| T-REG-03 | Built JAR: `tools/list` per tool identical to the previous JAR; one call per tool with invalid input returns the same error text | Manual STDIO check, no GitHub call |

## 15. Acceptance criteria
| ID | Criterion | Verified by |
|---|---|---|
| AC-01 | Published tools unchanged | T-SNAP-01, T-REG-03 |
| AC-02 | Layout as in §11.1; no `config` or `tools` package; application class `GitHubMcpServerApplication` | `find src`, T-ARCH-01 |
| AC-03 | Package rules checked on every build | T-ARCH-01, T-ARCH-02 |
| AC-04 | All tests pass; existing tests changed only as allowed by NFR-02 | T-REG-01, T-REG-02 |
| AC-05 | Rules, SDD, diagrams, README, skills and agent use the new names | `grep` in step 7 |

## 16. Open questions and assumptions

### 16.1 Open questions
| ID | Question | Proposed answer | Decision (date) |
|---|---|---|---|
| OQ-01 | Check the package rules with ArchUnit (new test dependency, needs approval) or a plain JUnit test that reads `import` lines? | **Plain JUnit test.** No new dependency; the rules are simple enough. Revisit ArchUnit if they grow. | As proposed (owner, 2026-12-15) |
| OQ-02 | Make classes used only inside their feature package package-private? | **Yes**, for `RepositoryMapper`, `RepositoryVisibility`, `RepositoryPage`, `RepositorySummary`. It is the main encapsulation benefit of packaging by feature. Their tests are in the same package and keep working. | As proposed (owner, 2026-12-15) |
| OQ-03 | Existing tests must change for the move (package lines, imports, `RepositoryTools` → `IssueTools` for the issue groups, the test class rename, and the `"Started GithubMcpServerApplication"` string in `StdioProtocolChannelTest`). Approved under testing-standards §4? | **Yes**, limited to NFR-02 and checked by T-REG-02 | As proposed (owner, 2026-12-15) |
| OQ-04 | Rename the package `repository` to avoid confusion with Spring Data repositories? | **No.** Keep the name; state its meaning in Javadoc and coding-standards §2 | As proposed (owner, 2026-12-15) |

### 16.2 Assumptions
| ID | Assumption | Checked in |
|---|---|---|
| AS-01 | The Spring AI annotation scanner registers `@McpTool` methods from any `@Component` in the scanned packages, so two tool classes publish the same 4 tools | Plan step 0, then T-SNAP-01 |
| AS-02 | No production code outside `RepositoryTools` uses the repository DTOs, so they can become package-private | Plan step 0 (`grep`) |
| AS-03 | `McpSchema.Tool` can be serialised with Jackson 3 for the snapshot | Plan step 1 |

## 17. Implementation record

### 17.1 Plan step 0 findings (2026-12-15)
| Check | Result |
|---|---|
| References to update | **Code:** 9 production files and 9 test files. **Docs to update in step 7:** `coding-standards.md` §2 (package table), `testing-standards.md`, `README.md` (7), `sdd/SDD.md` (43), `component-architecture.md` (12), `sequence-diagrams.md` (10), `system-architecture.md` (1). **Kept as history:** TASK-002 documents and decision D-02 in `architecture-decisions.md`, which describe the code as it was. `.claude/skills/regression-impact-analysis` names `RepositoryToolsBaselineTest`, which keeps its name. The agent file names no package. `.mcp.json` names only the JAR. |
| Name clash | `src/test/resources/config/application.yml` (TASK-004) is a Spring Boot config location, not a Java package; it stays. |
| AS-02 | **Confirmed:** `RepositoryMapper`, `RepositoryVisibility`, `RepositoryPage` and `RepositorySummary` are used only by `tools/RepositoryTools` and by tests in `repository/`. `RepositoryToolsTest` parses the JSON result and does not name the DTO types. |
| AS-01 | To be confirmed by T-SNAP-01 in step 3 (two `@Component` tool classes must still publish 4 tools) |

**Regression impact** (`regression-impact-analysis`): **safe with the listed actions.**

| Element | Kind | Affected tools | Covered by |
|---|---|---|---|
| `config` → `github` (3 classes) | Shared, move only | All four, through `GitHubApiClient` | Full suite; client tests move with the classes |
| `RepositoryTools` split, `IssueTools` new | Tool classes, move only | All four (registration) | T-SNAP-01 (new, step 1), `ToolContractTest`, both baseline tests |
| Application class rename | Root | None at runtime; the startup log line changes | `StdioProtocolChannelTest` (string updated, OQ-03) |
| `public` removed from 4 repository classes | Feature-internal | `list_repositories` | Compile; `RepositoryMapperTest`, `RepositoryVisibilityTest` in the same package |

Risks: tool contract drift (T-SNAP-01), tool order in `tools/list` (not part of the contract; compared per tool), stale names in documents (step 7 `grep`).

### 17.2 Deviations
None. Notes within the approved scope:
- Step 3: the split baseline test drops three declarations it no longer uses (`import java.util.Locale`, `MSG_STATE`, `MSG_ISSUE_NUMBER` in `repository/RepositoryToolsBaselineTest`). No assertion, input or expected value changed. Git records the old baseline file as renamed to `issue/IssueToolsBaselineTest` (the larger part); `repository/RepositoryToolsBaselineTest` appears as a new file.
- Step 4: Windows file names ignore case, so `Github…` → `GitHub…` was moved in two `git mv` steps; git records a rename.
- Tool order in `tools/list` changed (risk listed in §12): `get_issue, get_repository, list_issues, list_repositories` before, `get_issue, list_issues, get_repository, list_repositories` after. Order is not part of the MCP contract; every tool is identical.

### 17.3 Verification evidence (2026-12-15)
| Test or check | Result |
|---|---|
| T-SNAP-01 | Pass after every step from step 1 on; snapshot generated in step 1 from the unmoved code (4 tools) |
| T-ARCH-01 | Pass: 5 known packages, no forbidden dependency, no console output |
| T-ARCH-02 | Pass, done once and not committed: `issue` importing `repository.RepositoryTools`, `pagination` importing `github.GitHubResponse`, and `System.out.println()` in `github` each failed the test with the file named; `System.out` in a comment was ignored |
| T-REG-01 | Full suite without `GITHUB_TOKEN` after every step: 256 (steps 1–4), **259** (step 5), 0 failures, 1 skipped. CI on the pull request: 259, 0 failures, 1 skipped |
| T-REG-02 | Rename-aware net diff against `develop` (moved lines cancelled out). `src/main`: only `package`, `import`, class-name and access-modifier lines, plus the new `IssueTools` header (`@Component`, class line, field, constructor). `src/test`: `package`/`import` lines, the type names of OQ-03, the 3 lines in `StdioProtocolChannelTest`, and the class header and shared fixture copied into the second baseline file. No assertion changed. Baseline 16 + 45 = 61 tests. |
| T-REG-03 | Built JAR of this branch against a JAR built from `develop` (`0f7c96b`), both in separate clones, same STDIO session, synthetic token: all 4 tools in `tools/list` **identical** (compared per tool, keys sorted); 6 invalid-input calls (`list_repositories` ×2, `get_repository` ×2, `list_issues`, `get_issue`) returned **identical** results with `isError: true`; 8 of 8 stdout lines JSON-RPC in both; stderr `Started GitHubMcpServerApplication`; `Start-Class: com.aditya.github.mcp.GitHubMcpServerApplication`; token absent from stdout, stderr and log. No GitHub request. |
| History | `git log --follow` works for every moved file (git records renames) |

**Regression impact on the full diff:** safe. Production changes are moves, the new `IssueTools` header, one class rename and four modifier narrowings. No change to `GitHubApiClient` code, `pagination`, `pom.xml` or `application.yml`. Every tool's contract and error output is unchanged (T-SNAP-01, T-REG-03).
