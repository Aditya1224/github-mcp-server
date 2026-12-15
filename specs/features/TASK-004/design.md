# Feature SDD: TASK-004, STDIO-safe logging and startup checks

> **Legacy Feature SDD, mapped (TASK-012).** Written before the [SDD documentation standard](../../standards/SDD-DOCUMENTATION-STANDARD.md). Everything below the line is the original record, unchanged except for link targets updated when the files moved. This block adds the standard metadata and maps the document to the 15-section Feature SDD template (standard §11.1); the document is not claimed to comply with that template.

| Field | Value |
|---|---|
| Document Title | Feature SDD: TASK-004, STDIO-safe logging and startup checks |
| Document Type | Feature SDD (legacy, mapped) |
| Document ID | SDD-TASK-004 |
| Version | 1.0 (as recorded below) |
| Status | Implemented — merged into `develop` ([PR #17](https://github.com/Aditya1224/github-mcp-server/pull/17)); the original status line below is kept as recorded: "Implemented and verified (approved by the project owner 2026-12-15)" |
| Created Date | 2026-12-15 (first commit of the file) |
| Last Updated | 2026-12-16 (TASK-012: this block and link targets) |
| Author/Owner | Aditya1224 |
| Related Issues | [#8](https://github.com/Aditya1224/github-mcp-server/issues/8) |
| Related ADRs | Not applicable — no ADR named in this document |
| Tier | Not documented (tiers were introduced by TASK-011) |
| Branch | `feature/task004-stdio-logging-startup-checks` |
| Pull Request | [#17](https://github.com/Aditya1224/github-mcp-server/pull/17) |

**Section map to the Feature SDD template**

| Standard section | Where in this record |
|---|---|
| 1. Document Control and Metadata | the header table below; §16 Open questions and assumptions |
| 2. Objective | §1 Objective and scope |
| 3. Requirements | §3 Functional requirements; §4 Non-functional requirements |
| 4. Acceptance Criteria | §15 Acceptance criteria |
| 5. Current State Analysis | §2 Current implementation and limitations |
| 6. Proposed Design | §5.–9 MCP contracts, GitHub API, pagination, validation of tool input |
| 7. Architecture Impact | §11 Technical component impact; §12 Dependencies and regression risks |
| 8. API / MCP Contract | §5.–9 MCP contracts, GitHub API, pagination, validation of tool input |
| 9. Security Impact | §10 Security considerations |
| 10. Failure Scenarios | §5.–9 MCP contracts, GitHub API, pagination, validation of tool input |
| 11. Testing Strategy | §13 Requirements traceability; §14 Test strategy |
| 12. Implementation Record | §17 Implementation record; [implementation-plan.md](implementation-plan.md) |
| 13. Verification Evidence | §17 Implementation record; [traceability.md](traceability.md) |
| 14. Deviations | §17 Implementation record; [traceability.md](traceability.md) |
| 15. References | the header table below |

---


| Item | Value |
|---|---|
| Task | TASK-004 |
| GitHub issue | [#8](https://github.com/Aditya1224/github-mcp-server/issues/8) |
| Branch | `feature/task004-stdio-logging-startup-checks` |
| Status | **Implemented and verified** (approved by the project owner 2026-12-15) |
| Document version | 1.0 |
| Document date | 2026-12-15 |
| Parent documents | [SDD.md](../../architecture/SDD.md) · [Architecture review](../../reviews/architecture-review.md) · [Architecture decisions](../../architecture/SDD.md#17-architecture-decisions) |
| Related | [Implementation plan](implementation-plan.md) · [Traceability](traceability.md) · [Feature overview](../overviews/server-runtime.md) |

### Change history
| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-15 | First draft |
| 0.2 | 2026-12-15 | Approved. OQ-01 to OQ-04 decided as proposed. |
| 0.3 | 2026-12-15 | Plan step 0: AS-01 to AS-04 confirmed; four refinements RF-1 to RF-4 from the regression-impact analysis (§17.1), approved by the owner 2026-12-15 |
| 1.0 | 2026-12-15 | Implemented and verified (§17). No deviations. |

### How to read this document
Status labels: **[Implemented]**, **[Verified]**, **[Limitation]**, **[Proposed]** (see `.claude/rules/sdd-workflow.md`). Since v1.0 everything in §1–§16 is implemented as designed, with refinements RF-1 to RF-4 (§17.1); evidence is in §17.3. Template sections that do not apply are marked *Not applicable*.

---

## 1. Objective and scope

### 1.1 Objective
Make standard output carry **only** MCP protocol messages, and stop the server at startup when its GitHub configuration is missing or unsafe, instead of failing on the first tool call.

### 1.2 In scope
| ID | Item |
|---|---|
| S1 | No log output on stdout: console logging goes to **stderr** (OQ-01). The file log is kept. (ARCH-01, L11) |
| S2 | The log file location no longer depends on the folder the client starts the server in (ARCH-23) |
| S3 | Automated test that starts the server as a separate process, exchanges `initialize` and `tools/list` over STDIO, and checks that every stdout line is a JSON-RPC message |
| S4 | Startup validation of `github.api.*`: token not blank, base URL present and `https` (OQ-03), timeouts positive (ARCH-06, ARCH-25) |
| S5 | A missing `GITHUB_TOKEN` is detected: the placeholder gets an empty default so validation sees it as blank |
| S6 | Validation failure messages never contain the token value |

### 1.3 Out of scope
- Application logging in project code (ARCH-22). No logger is added.
- Turning off unused MCP capabilities (ARCH-18).
- Lost replies with concurrent requests (L20). The new STDIO test sends requests one at a time.
- The 30-second test JVM wait on Windows (ARCH-13).
- Any change to tool behaviour, `pom.xml` or `GitHubApiClient`.

### 1.4 Relationship to existing decisions
- **ARCH-01, ARCH-23:** resolved by S1, S2, S3.
- **ARCH-06, ARCH-25:** resolved by S4, S5.
- **L12:** `spring-boot-starter-validation`, declared but unused, is used for S4. No new dependency.
- **coding-standards §6:** "never write to stdout" now also holds for framework logs, and is tested.

## 2. Current implementation and limitations

### 2.1 Behaviour before this feature
- `application.yml` sets only `logging.file.name: logs/github-mcp-server.log`. Spring Boot's default console appender writes to **stdout**, between JSON-RPC messages (**[Verified]** in the architecture review: 14 of 20 stdout lines were logs).
- The log file path is relative to the process's working directory.
- `GitHubProperties` has no validation. **[Verified]** the server starts without `GITHUB_TOKEN`; the first tool call fails at GitHub.
- `base-url` accepts any value, including `http://`, so the token could be sent in clear text to any host (ARCH-25).

### 2.2 Limitations this feature addresses
L6, L11, ARCH-23, ARCH-25.

### 2.3 Limitations this feature does not address
L9 (no observability), L16 (unused capabilities), L20 (concurrent requests).

## 3. Functional requirements
| ID | Requirement | Source |
|---|---|---|
| FR-01 | During startup, `initialize`, `tools/list` and tool calls, every line on stdout is a JSON-RPC 2.0 message | S1, S3 |
| FR-02 | Log output that was on the console goes to stderr | S1, OQ-01 |
| FR-03 | The file log is written to `${GITHUB_MCP_LOG_DIR}/github-mcp-server.log`, default `${user.home}/.github-mcp-server/logs` (OQ-02) | S2 |
| FR-04 | Startup fails when `github.api.token` is blank or missing, including when `GITHUB_TOKEN` is not defined | S4, S5 |
| FR-05 | Startup fails when `github.api.base-url` is missing or does not start with `https://` | S4, OQ-03 |
| FR-06 | Startup fails when `connect-timeout` or `read-timeout` is not positive | S4 |
| FR-07 | A validation failure message names the property and the rule, and never contains the token value | S6 |

## 4. Non-functional requirements
| ID | Category | Requirement | How it is measured |
|---|---|---|---|
| NFR-01 | Compatibility | The four tools' published contract and behaviour are unchanged | `ToolContractTest`, `RepositoryToolsBaselineTest`, existing tests unmodified |
| NFR-02 | Compatibility | No new dependency; `pom.xml` unchanged | Diff review |
| NFR-03 | Testability | Tests that start the Spring context still run without `GITHUB_TOKEN` (CI) | CI run |
| NFR-04 | Speed | The STDIO process test finishes within 60 seconds and makes no GitHub call | Test timeout; no `tools/call` |

## 5.–9. MCP contracts, GitHub API, pagination, validation of tool input
*Not applicable.* No tool, endpoint or tool input changes.

## 10. Security considerations
- **Credentials:** validation uses Bean Validation on `GitHubProperties`. `@NotBlank` rejects only empty values, so the rejected value Spring reports is empty; the token is never echoed (FR-07, T-CFG-05).
- **Transport security:** requiring `https://` stops the token from being sent in clear text (ARCH-25). Stub tests that use `http://localhost` build `GitHubProperties` directly and are not affected, because validation runs only when Spring binds the properties.
- **stderr content:** console log lines on stderr are visible to the MCP client's logs. They contain no token today (no project code logs, the client puts the token only in a request header).

## 11. Technical component impact

### 11.1 Changes
| Change | File | Detail |
|---|---|---|
| Changed | `src/main/resources/application.yml` | `token: ${GITHUB_TOKEN:}`; `logging.file.name: ${GITHUB_MCP_LOG_DIR:${user.home}/.github-mcp-server/logs}/github-mcp-server.log` |
| New | `src/main/resources/logback-spring.xml` | Spring Boot defaults; console appender with `<target>System.err</target>`; Spring Boot's file appender |
| Changed | `config/GitHubProperties.java` | `@Validated`; `@NotBlank` on `token` and `baseUrl`; `@Pattern("^https://.+")` on `baseUrl`; positive-duration check on both timeouts |
| New, test | `src/test/resources/config/application.yml` | `github.api.token: test-token`, loaded by Spring in addition to the main `application.yml` (Spring Boot reads `classpath:/config/` after `classpath:/`), so the existing context tests need no change |
| New, test | `StdioProtocolChannelTest` | Process test, S3 |
| New, test | `GitHubPropertiesValidationTest` | Binding and validation, FR-04 to FR-07 |

### 11.2 Proposed `logback-spring.xml`
```xml
<configuration>
    <include resource="org/springframework/boot/logging/logback/defaults.xml"/>
    <property name="LOG_FILE" value="${LOG_FILE}"/>
    <include resource="org/springframework/boot/logging/logback/file-appender.xml"/>

    <appender name="STDERR" class="ch.qos.logback.core.ConsoleAppender">
        <target>System.err</target>
        <encoder>
            <pattern>${CONSOLE_LOG_PATTERN}</pattern>
            <charset>${CONSOLE_LOG_CHARSET}</charset>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="STDERR"/>
        <appender-ref ref="FILE"/>
    </root>
</configuration>
```
The exact include names are checked against Spring Boot 4.1 in plan step 0.

### 11.3 Dependency direction
Unchanged. `config` gains imports from `jakarta.validation` and `org.springframework.validation.annotation`.

## 12. Dependencies and regression risks
| Risk | Mitigation |
|---|---|
| The context tests fail in CI once a token is required | `src/test/resources/config/application.yml` supplies a test token (NFR-03); verified in CI |
| A logback file that does not match Spring Boot 4.1 drops the file log or the console log | Step 0 checks the includes; T-LOG-02 checks the file is written |
| A library writes to `System.out` directly, which logback cannot redirect | T-STDIO-01 would catch it; record a limitation if it happens |
| Users who read `logs/` in the project folder no longer find the log there | README and SDD §11 updated; `GITHUB_MCP_LOG_DIR` restores any location |
| Startup failure is now visible only on stderr and in the log file | Intended; the client shows stderr in its MCP logs |

## 13. Requirements traceability
See [Traceability](traceability.md).

## 14. Test strategy
| ID | Test | Type |
|---|---|---|
| T-STDIO-01 | Start the packaged application as a child process (`java -cp <test classpath> com.aditya.github.mcp.GithubMcpServerApplication`, test token, temporary log folder), send `initialize`, `notifications/initialized` and `tools/list`, close stdin. Every stdout line parses as JSON with `"jsonrpc":"2.0"`; responses to ids 1 and 2 arrive; 4 tools listed | Process test, no network |
| T-STDIO-02 | Same run: stderr contains the Spring Boot startup line, proving logs moved rather than disappeared | Process test |
| T-LOG-01 | Same run: the log file is created in the temporary `GITHUB_MCP_LOG_DIR`, not in the working directory | Process test |
| T-CFG-01 | Binding with no token, empty token and blank token fails | Unit (`ApplicationContextRunner` or `Binder` + validator) |
| T-CFG-02 | Undefined `GITHUB_TOKEN` with the real placeholder `${GITHUB_TOKEN:}` fails | Unit |
| T-CFG-03 | `http://api.github.com`, missing and malformed base URL fail; `https://api.github.com` passes | Unit |
| T-CFG-04 | Zero and negative timeouts fail | Unit |
| T-CFG-05 | No failure message contains the configured token string | Unit |
| T-REG-01 | Existing 234 tests pass unmodified, locally and in CI | `./mvnw test`, CI |

## 15. Acceptance criteria
| ID | Criterion | Verified by |
|---|---|---|
| AC-01 | Starting the server and listing tools writes nothing but JSON-RPC to stdout | T-STDIO-01, manual check with the built JAR |
| AC-02 | Logs appear on stderr and in the log file | T-STDIO-02, T-LOG-01 |
| AC-03 | The server refuses to start without `GITHUB_TOKEN`, and the message contains no token | T-CFG-01, T-CFG-02, T-CFG-05, manual check |
| AC-04 | A non-HTTPS base URL is rejected at startup | T-CFG-03 |
| AC-05 | Existing tools behave as before | T-REG-01 |
| AC-06 | The log location does not depend on the working directory | T-LOG-01 |

## 16. Open questions and assumptions

### 16.1 Open questions
| ID | Question | Proposed answer | Decision (date) |
|---|---|---|---|
| OQ-01 | Console logs: send to stderr, or turn console logging off? | **stderr.** It is the MCP convention for STDIO servers, and clients show it in their logs, so a startup failure is visible. | As proposed (owner, 2026-12-15) |
| OQ-02 | Where should the log file go by default? | `${user.home}/.github-mcp-server/logs/`, overridable with `GITHUB_MCP_LOG_DIR`. Not the working directory (ARCH-23). | As proposed (owner, 2026-12-15) |
| OQ-03 | Allow `http://` for `localhost`, for local stubs or proxies? | **No.** Only `https://`. Stub tests build properties directly and do not go through validation. | As proposed (owner, 2026-12-15) |
| OQ-04 | This story changes `application.yml` and adds `logback-spring.xml` (coding-standards §1). Approved? | Yes, as specified in §11 | As proposed (owner, 2026-12-15) |

### 16.2 Assumptions
| ID | Assumption | Checked in |
|---|---|---|
| AS-01 | Without a default, an undefined `${GITHUB_TOKEN}` is bound as the literal text `${GITHUB_TOKEN}`, which `@NotBlank` would accept; hence S5 | Plan step 0 |
| AS-02 | Spring Boot 4.1 still ships `defaults.xml` and `file-appender.xml` under `org/springframework/boot/logging/logback/` | Plan step 0 |
| AS-03 | Spring Boot loads `classpath:/config/application.yml` in addition to `classpath:/application.yml` | Plan step 0 |
| AS-04 | `spring-boot-starter-validation` provides Hibernate Validator on the runtime classpath | Plan step 0 |

## 17. Implementation record

### 17.1 Plan step 0 findings (2026-12-15)
| Check | Result |
|---|---|
| AS-01 | **Confirmed** with a throw-away binder probe: an undefined `${VAR}` binds as the literal text `${VAR}`; `${VAR:}` binds as an empty string. S5 is needed. |
| AS-02 | **Confirmed:** `spring-boot-4.1.2.jar` contains `defaults.xml`, `console-appender.xml` and `file-appender.xml` under `org/springframework/boot/logging/logback/`. Its `CONSOLE` appender has no target setting, so a project appender with `<target>System.err</target>` is needed. `file-appender.xml` writes to `${LOG_FILE}`. |
| AS-03 | **Confirmed:** `ConfigDataEnvironment` default search locations are `optional:classpath:/;optional:classpath:/config/`; the second is loaded in addition and wins. |
| AS-04 | **Confirmed:** `hibernate-validator-9.1.5.Final` and `jakarta.validation-api-3.1.1` are on the runtime classpath through `spring-boot-starter-validation`. |
| Regression impact | Safe with four actions, adopted below. `GitHubApiClient` is the only production reader of `GitHubProperties`; four tests build it with `new` and bypass validation. |

**Refinements adopted from the regression-impact analysis** (within the approved scope):

| ID | Refinement | Reason |
|---|---|---|
| RF-1 | The test `config/application.yml` also sets `logging.file.name: target/test-logs/github-mcp-server.log` | Otherwise every test run, locally and in CI, writes log files into the user's home folder |
| RF-2 | `logback-spring.xml` defines `LOG_FILE` with a default (`${java.io.tmpdir}/github-mcp-server.log`) before including `file-appender.xml`, as Spring Boot's `base.xml` does | Avoids a file named `LOG_FILE_IS_UNDEFINED` if `logging.file.name` is ever empty |
| RF-3 | The T-STDIO / T-LOG process runs with `--spring.config.location=classpath:/application.yml`, `GITHUB_TOKEN=test-token` and `GITHUB_MCP_LOG_DIR=<temporary folder>` | The child process inherits the test classpath; without this it would test the test log path instead of the production default |
| RF-4 | Timeouts use Hibernate Validator `@DurationMin(nanos = 1)` with `@NotNull` | Jakarta Validation has no positive-duration constraint |

### 17.2 Deviations from the design
None. T-STDIO-01 also sends one `tools/call` that fails the framework's schema check, because the warning logged for exactly that call appeared on stdout between two replies before this story. No GitHub request is made.

### 17.3 Verification evidence (2026-12-15)

| Test | Result | Evidence |
|---|---|---|
| T-REG-01 | Pass | `./mvnw -B test` without `GITHUB_TOKEN` after each step: 234 → 238 → **255 tests, 0 failures, 1 skipped** (integration test). No existing test modified; no change to tools, `GitHubApiClient`, `pagination`, `repository` or `pom.xml`. |
| T-STDIO-01, T-STDIO-02, T-LOG-01 | Pass | `StdioProtocolChannelTest` (4 tests). **Negative check:** with `logback-spring.xml` removed, T-STDIO-01 failed on a log line in stdout and T-STDIO-02 failed on the missing startup line; the file was restored (not committed). |
| T-CFG-01 to T-CFG-05 | Pass | `GitHubPropertiesValidationTest` (17 tests) |
| AC-01, AC-02, AC-06 | Pass, **[Verified]** | Built JAR over STDIO (`initialize`, `tools/list`, `get_issue` with `issueNumber: "abc"`): **new JAR** stdout 3 lines, all JSON-RPC; 14 log lines on stderr and in `GITHUB_MCP_LOG_DIR`; nothing written to the working directory. **Previous JAR** (TASK-003 build), same input: stdout 17 lines, of which 14 log lines; stderr empty; `logs/` created in the working directory. |
| AC-03 | Pass, **[Verified]** | Built JAR started without `GITHUB_TOKEN`: exit code 1 after about 3 s, stdout empty, stderr `APPLICATION FAILED TO START … Property: github.api.token … Reason: must be set (GITHUB_TOKEN)`. Log written to the default `~/.github-mcp-server/logs/github-mcp-server.log`. |
| AC-05 | Pass, **[Verified]** | `tools/list` response of the new and the previous JAR byte-for-byte identical; `get_issue` schema error still returned as `isError: true`. |

The JAR for these checks was built in a separate clone, so the JAR used by the running MCP client was not replaced.
