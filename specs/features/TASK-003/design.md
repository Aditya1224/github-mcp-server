# Feature SDD: TASK-003, CI and repository hygiene

> **Legacy Feature SDD, mapped (TASK-012).** Written before the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md). Everything below the line is the original record, unchanged except for link targets updated when the files moved. This block adds the standard metadata and maps the document to the 15-section Feature SDD template (standard §11.1); the document is not claimed to comply with that template.

| Field | Value |
|---|---|
| Document Title | Feature SDD: TASK-003, CI and repository hygiene |
| Document Type | Feature SDD (legacy, mapped) |
| Document ID | SDD-TASK-003 |
| Version | 1.0 (as recorded below) |
| Status | Implemented — merged into `develop` ([PR #14](https://github.com/Aditya1224/github-mcp-server/pull/14)); the original status line below is kept as recorded: "Implemented and verified (approved by the project owner 2026-12-15)" |
| Created Date | 2026-12-15 (first commit of the file) |
| Last Updated | 2026-12-16 (TASK-012: this block and link targets) |
| Author/Owner | Aditya1224 |
| Related Issues | [#7](https://github.com/Aditya1224/github-mcp-server/issues/7) |
| Related ADRs | Not applicable — no ADR named in this document |
| Tier | Not documented (tiers were introduced by TASK-011) |
| Branch | `feature/task003-ci-and-hygiene` |
| Pull Request | [#14](https://github.com/Aditya1224/github-mcp-server/pull/14) |

**Section map to the Feature SDD template**

| Standard section | Where in this record |
|---|---|
| 1. Document Control and Metadata | the header table below; §16 Open questions and assumptions |
| 2. Objective | §1 Objective and scope |
| 3. Requirements | §3 Functional requirements; §4 Non-functional requirements |
| 4. Acceptance Criteria | §15 Acceptance criteria |
| 5. Current State Analysis | §2 Current implementation and limitations |
| 6. Proposed Design | §5.–9 MCP contracts, GitHub API, pagination, validation |
| 7. Architecture Impact | §11 Technical component impact; §12 Dependencies and regression risks |
| 8. API / MCP Contract | §5.–9 MCP contracts, GitHub API, pagination, validation |
| 9. Security Impact | §10 Security considerations |
| 10. Failure Scenarios | §5.–9 MCP contracts, GitHub API, pagination, validation |
| 11. Testing Strategy | §13 Requirements traceability; §14 Test strategy |
| 12. Implementation Record | §17 Implementation record; [implementation-plan.md](implementation-plan.md) |
| 13. Verification Evidence | §17 Implementation record; [traceability.md](traceability.md) |
| 14. Deviations | §17 Implementation record; [traceability.md](traceability.md) |
| 15. References | the header table below |

---


| Item | Value |
|---|---|
| Task | TASK-003 |
| GitHub issue | [#7](https://github.com/Aditya1224/github-mcp-server/issues/7) |
| Branch | `feature/task003-ci-and-hygiene` |
| Status | **Implemented and verified** (approved by the project owner 2026-12-15) |
| Document version | 1.0 |
| Document date | 2026-12-15 |
| Parent documents | [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) · [Architecture decisions](../../architecture/SDD.md#17-architecture-decisions) |
| Related | [Implementation plan](implementation-plan.md) · [Traceability](traceability.md) · [Feature overview](../overviews/build-and-ci.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved. OQ-01 to OQ-04 decided as proposed. |
| 1.0 | 2026-12-15 | Implemented and verified (§17). No deviations. |

### How to read this document
Status labels: **[Implemented]**, **[Verified]**, **[Limitation]**, **[Proposed]** (see `.claude/rules/sdd-workflow.md`). Since v1.0 everything in §1–§16 is implemented as designed; runtime evidence is in §17.3. Sections of the template that do not apply to a change without MCP tools are marked *Not applicable*.

---

## 1. Objective and scope

### 1.1 Objective
Run the full test suite automatically on every pull request, block merges that fail it or have not been reviewed, and remove the remaining repository-hygiene problems of ARCH-19.

### 1.2 In scope
| ID | Item |
|---|---|
| S1 | GitHub Actions workflow `.github/workflows/ci.yml` that runs `./mvnw -B test` on Java 21 for pull requests to `develop` and `main`, and for pushes to those branches |
| S2 | Store `mvnw` with the executable bit, so the wrapper runs on Linux runners and for other developers |
| S3 | Branch protection on `develop` and `main`: the CI check must pass and 1 approving review is required (owner's choice, 2026-12-15) |
| S4 | Delete `HELP.md` (Spring Initializr boilerplate, not project documentation) |
| S5 | Stop tracking `.vscode/` (`launch.json`, `settings.json`); the files stay on disk and are already ignored |
| S6 | Make the `.mcp.json` registration work from a fresh clone without editing an absolute path (OQ-01) |

### 1.3 Out of scope
- Any change to `src/`, `pom.xml` or `application.yml`.
- Code coverage, static analysis, dependency scanning and release automation (possible later stories).
- ARCH-13 (test JVM waits about 30 s to exit). CI runs take longer because of it; fixing it changes test configuration and belongs to another story.

### 1.4 Relationship to existing decisions
- **ARCH-19** (repository hygiene): S4, S5 and S6 close the remaining parts.
- **ARCH-12**: `GitHubApiClientIntegrationTest` is the only test that calls GitHub. It skips itself when `GITHUB_TOKEN` is not set (`Assumptions.assumeTrue`), so CI gets **no** token and makes no GitHub API call.
- **sdd-workflow §2 step 7**: "run `./mvnw test` after every step" stays a local rule; CI adds an independent check on every pull request.

## 2. Current implementation and limitations

### 2.1 Behaviour before this feature
- No CI. Pull requests #5 and #6 showed no checks and were merged without review.
- `mvnw` is stored as mode `100644` (not executable).
- `HELP.md`, `.vscode/launch.json` and `.vscode/settings.json` are tracked.
- `.mcp.json` points to the JAR with an absolute Windows path; `README.md` tells users to edit it.

### 2.2 Limitations this feature addresses
A failing change can reach `develop`; evidence of a green build exists only on the author's machine; the registration does not work after cloning.

### 2.3 Limitations this feature does not address
ARCH-01 (logs on stdout) and every other code finding: TASK-004 to TASK-008.

## 3. Functional requirements
| ID | Requirement | Source |
|---|---|---|
| FR-01 | A workflow runs `./mvnw -B test` with Temurin JDK 21 on `ubuntu-latest` for every pull request whose base is `develop` or `main`, and for every push to those branches | S1 |
| FR-02 | The workflow fails when any test fails, and uploads the Surefire reports as an artifact when it fails | S1 |
| FR-03 | The workflow runs with read-only repository permissions and no secrets | S1 |
| FR-04 | `mvnw` is executable in the Git index | S2 |
| FR-05 | `develop` and `main` require the CI check to pass and 1 approving review before merge | S3 |
| FR-06 | `HELP.md` is removed; `.vscode/` is no longer tracked | S4, S5 |
| FR-07 | A fresh clone can register the server with Claude Code without editing a path (after `./mvnw package`) | S6 |

## 4. Non-functional requirements
| ID | Category | Requirement | How it is measured |
|---|---|---|---|
| NFR-01 | Security | `permissions: contents: read`; no `secrets.*`; no `pull_request_target` | Workflow file review |
| NFR-02 | Speed | Maven dependencies cached between runs; a newer push to the same pull request cancels the older run | `setup-java` cache, `concurrency` group |
| NFR-03 | Reliability | Job time limit 15 minutes | `timeout-minutes` |
| NFR-04 | Compatibility | No change to production code or the published MCP contract | `git diff --stat` shows no file under `src/`, `pom.xml` or `application.yml` |

## 5.–9. MCP contracts, GitHub API, pagination, validation
*Not applicable.* No tool, endpoint or input changes.

## 10. Security considerations
- **Credentials:** the workflow uses no secret. The integration test is skipped without `GITHUB_TOKEN`. Pull requests from forks run with read-only permissions, which is GitHub's default for `pull_request`.
- **Supply chain:** actions are referenced by major version (`actions/checkout@v4`, `actions/setup-java@v4`, `actions/upload-artifact@v4`), all published by GitHub. Pinning to commit SHAs is stricter; see OQ-04.
- **Branch protection** is a repository setting, not a file. It is applied with `gh api` in plan step 4 and recorded in §17.

## 11. Technical component impact

### 11.1 Files affected
| Change | File |
|---|---|
| New | `.github/workflows/ci.yml` |
| Mode change | `mvnw` (`100644` → `100755`) |
| Deleted | `HELP.md` |
| Untracked (kept on disk) | `.vscode/launch.json`, `.vscode/settings.json` |
| Changed | `.mcp.json`, `README.md` (registration section) |
| Repository setting | Branch protection on `develop` and `main` |

### 11.2 Proposed workflow
```yaml
name: CI

on:
  pull_request:
    branches: [develop, main]
  push:
    branches: [develop, main]

permissions:
  contents: read

concurrency:
  group: ci-${{ github.ref }}
  cancel-in-progress: true

jobs:
  test:
    name: test
    runs-on: ubuntu-latest
    timeout-minutes: 15
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - name: Run tests
        run: ./mvnw -B test
      - name: Upload test reports
        if: failure()
        uses: actions/upload-artifact@v4
        with:
          name: surefire-reports
          path: target/surefire-reports/
```
The required status check is the job `test`.

## 12. Dependencies and regression risks
| Risk | Mitigation |
|---|---|
| A test depends on Windows or on the author's environment and fails on Linux | First run on the pull request shows it; fix in this story only if it is a test-environment issue, otherwise record a deviation |
| `GITHUB_TOKEN` is set in CI by mistake, so the integration test calls GitHub | NFR-01: no secret passed; the Actions-provided token is not exported as an environment variable |
| Branch protection blocks the owner (one account cannot approve its own pull request) | OQ-02 |
| Untracking `.vscode/` deletes it for others on their next pull | Only the author uses this repository; the files stay on the author's disk (`git rm --cached`) |

## 13. Requirements traceability
See [Traceability](traceability.md).

## 14. Test strategy
| ID | Check | How |
|---|---|---|
| T-CI-01 | The workflow runs on the TASK-003 pull request and passes | Actions run on the pull request |
| T-CI-02 | A deliberately failing test makes the check fail and uploads `surefire-reports` | Temporary commit on a throw-away branch, never merged; deleted after the check |
| T-CI-03 | The integration test is reported as skipped in CI | Surefire report of T-CI-01 |
| T-PROT-01 | With protection on, a pull request without approval or with a failing check cannot be merged | `gh pr merge` refused; protection settings read back with `gh api` |
| T-REG-01 | Full local suite still passes; no file under `src/`, `pom.xml` or `application.yml` changed | `./mvnw test`; `git diff --stat develop` |
| T-MCP-01 | A fresh clone registers and starts the server with the new `.mcp.json` | Manual check after `./mvnw package` |

## 15. Acceptance criteria
| ID | Criterion | Verified by |
|---|---|---|
| AC-01 | The pull request for TASK-003 shows the `test` check and it passes | T-CI-01 |
| AC-02 | A failing test fails the check | T-CI-02 |
| AC-03 | `GitHubApiClientIntegrationTest` is skipped in CI; all other tests run | T-CI-03 |
| AC-04 | Merging into `develop` or `main` is blocked while the check fails or before 1 approval | T-PROT-01 |
| AC-05 | `HELP.md` is gone and `.vscode/` is untracked | `git ls-files` |
| AC-06 | A fresh clone can register the server without editing a path | T-MCP-01 |
| AC-07 | No production code or configuration changed | T-REG-01 |

## 16. Open questions and assumptions

### 16.1 Open questions
| ID | Question | Proposed answer | Decision (date) |
|---|---|---|---|
| OQ-01 | How should `.mcp.json` find the JAR? | Use the relative path `target/github-mcp-server-0.0.1.jar` **if** plan step 0 confirms that Claude Code starts project servers in the project folder. Otherwise stop tracking `.mcp.json`, ignore it, and commit `.mcp.json.example` with a placeholder path. | As proposed (owner, 2026-12-15) |
| OQ-02 | One account cannot approve its own pull request. With "1 approving review required", how does the owner merge? | Apply the review rule **without** "include administrators", so the owner can merge with an explicit admin override (`gh pr merge --admin`) while the check and the review request stay visible. The override also bypasses the CI check, so the owner merges with `--admin` only when the check is green. The alternative is a second GitHub account as reviewer, with "include administrators" on. | As proposed (owner, 2026-12-15) |
| OQ-03 | Also require branches to be up to date with the base before merging? | No. It forces extra rebases with little benefit for one developer. | As proposed (owner, 2026-12-15) |
| OQ-04 | Pin actions to commit SHAs instead of `@v4`? | No for now. All three are GitHub's own actions; revisit if third-party actions are added. | As proposed (owner, 2026-12-15) |

### 16.2 Assumptions
| ID | Assumption |
|---|---|
| AS-01 | The repository is public or the account has GitHub Actions minutes, so the workflow can run. |
| AS-02 | The owner's `gh` login has admin rights on the repository, needed to set branch protection. |
| AS-03 | The test suite needs no network access except to Maven Central. |

## 17. Implementation record

### 17.1 Plan step 0 findings (2026-12-15)
| Check | Result |
|---|---|
| OQ-01: working directory of a project-scoped MCP server | **Confirmed:** the server started by Claude Code from `.mcp.json` logged "started … in `<project folder>`" (Spring Boot startup line), and its relative log path `logs/github-mcp-server.log` was written in the project folder. A relative JAR path works. **Decision:** `.mcp.json` uses `target/github-mcp-server-0.0.1.jar`. **[Limitation]** Checked only with Claude Code started in the project root. |
| AS-01: Actions enabled | **Confirmed:** enabled, all actions allowed; the repository is public |
| AS-02: admin rights | **Confirmed** for the owner's `gh` login |
| Branch protection today | None on `develop` or `main` |
| Remote CI | No `.github/workflows/` in the repository; `.github/` holds only an ignored local tool folder, which a new `workflows/` folder does not touch |

### 17.2 Deviations from the design
| ID | Design | Implemented | Reason and approval |
|---|---|---|---|

### 17.3 Verification evidence

| Test | Result | Evidence |
|---|---|---|
| T-REG-01 | Pass | `./mvnw -B test` locally after steps 1 and 2: 234 tests, 0 failures. No change under `src/` or in `pom.xml` compared with `develop`. |
| T-MCP-01 | Pass | Fresh clone of the branch, `./mvnw package`, then `java -jar target/github-mcp-server-0.0.1.jar` (the `.mcp.json` arguments) from the clone's folder: `initialize` answered, `tools/list` returned the 4 tools. |
| T-CI-01 | Pass, **[Verified]** | Pull request #14: the `test` job passed in about 22 s, `Tests run: 234, Failures: 0, Errors: 0, Skipped: 1`, `BUILD SUCCESS`. |
| T-CI-02 | Pass, **[Verified]** | Throw-away draft pull request #15 with a deliberately failing test: the `test` job failed (`Tests run: 235, Failures: 1`), and the `surefire-reports` artifact (about 47 KB) was uploaded. The pull request was closed and its branch deleted without merging. |
| T-CI-03 | Pass, **[Verified]** | Same run as T-CI-01: `GitHubApiClientIntegrationTest` reported `Skipped: 1`; no token in CI. |
| T-PROT-01 | Pass, **[Verified]** | Protection read back from the API for `develop` and `main`: required check `test`, `strict: false` (OQ-03), 1 approving review, `enforce_admins: false` (OQ-02). Pull request #14 then reported `mergeStateStatus: BLOCKED`, `reviewDecision: REVIEW_REQUIRED`. A real merge attempt was not made, so that a failed protection could not merge #14 by accident. |

**Branch protection applied (plan step 4, 2026-12-15)**, identical on `develop` and `main`:

| Setting | Value |
|---|---|
| Required status check | `test` (job of `.github/workflows/ci.yml`) |
| Require branches to be up to date | No (OQ-03) |
| Required approving reviews | 1 |
| Include administrators | No (OQ-02): the owner merges with `gh pr merge --admin`, only when `test` is green |

### 17.4 Other observations
- The whole CI job took about 22 s, so the 30-second test JVM wait of ARCH-13 did not occur on the Linux runner. ARCH-13 may be specific to Windows; recheck it in the story that addresses it.
