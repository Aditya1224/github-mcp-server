# Learning Guide: How to Read, Check and Write a Software Design Document (SDD)

This guide teaches the SDD method using a real example: our **GitHub MCP Server**, a Java 21, Spring Boot 4.1 and Spring AI 2.0 application. Every idea is shown on our own [`specs/architecture/SDD.md`](../specs/architecture/SDD.md) (the walkthrough follows version 3.0; Appendix A of the SDD maps it to 4.0), so you can open the real document next to this guide and follow along.

**How to use this guide**
- New to SDDs? Read parts 1 and 2, then skim part 3.
- Reviewing an SDD? Go straight to the checklist in part 4.
- Writing an SDD? Use part 3 as a template and part 4 as your final check.

This guide explains the SDD; it does not replace it. If the two ever differ, `specs/architecture/SDD.md` is correct.

---

## Part 1. What is an SDD, and why do enterprises use one?

### 1.1 The short answer

A **Software Design Document (SDD)** is a written description of *how a system is built and why it is built that way*. It sits between the requirements ("what should the system do?") and the code ("exactly how does it do it?").

Think of it like the plans for a house:

| House | Software |
|---|---|
| The owner's wish list | Requirements (our GitHub issues) |
| **The architect's plans** | **The SDD** |
| The bricks and wiring | The Java code |
| The building inspection | Tests, reviews and the Architecture Review Board (ARB) |

You would not let builders start without plans, and you would not approve plans without knowing what the owner wants. The SDD plays the same role.

### 1.2 Why enterprises insist on SDDs

| Reason | What it means in practice | In our project |
|---|---|---|
| **Decide before you build** | Mistakes are cheapest to fix on paper | No production code is written before its design is approved (project rule) |
| **Shared understanding** | Everyone, not only the author, can understand the system | §1.1 says the goal: "a senior developer can understand, run, change and extend it without a walkthrough" |
| **Reviewable risk** | Security, cost and failure risks are visible before release | §5 (threat model), §6.5 (failure modes), §9.1 (risk register) |
| **Traceability** | Every requirement can be followed to design, code and tests | Each task SDD links issue → requirements → tests → commits in its requirements table and logs (stories up to TASK-011: `traceability.md`) |
| **Long life** | People leave; the document stays | Decisions (AD-01, AD-02) keep their reasons, not only their outcome |
| **Governance** | A board can approve or reject a design in one meeting | §1.4 "ARB assessment" is written for exactly that meeting |

### 1.3 The big picture: where the SDD fits

```mermaid
flowchart LR
    Issue["GitHub issue<br/>(requirement, TASK-nnn)"] --> StorySDD["Story SDD<br/>(design of one change)"]
    StorySDD --> Approve{"Owner approves?"}
    Approve -->|yes| Code["Code + tests<br/>(one plan step at a time)"]
    Code --> Verify["CI, live checks,<br/>traceability"]
    Verify --> SystemSDD["System SDD updated<br/>(specs/architecture/SDD.md)"]
    SystemSDD --> Review["Architecture review<br/>(findings ARCH-nn)"]
    Review -->|new work| Issue
```

Two kinds of SDD exist in our project:

| Kind | File | Describes | Changes when |
|---|---|---|---|
| **System SDD** | `specs/architecture/SDD.md` | The whole server *as it is today* | After every story is verified |
| **Feature SDD** | `specs/features/TASK-NNN/design.md` | One planned change | Before that change is built; frozen after merge |

This guide is about the **system SDD**.

### 1.4 Three rules that keep an SDD useful

1. **It describes the system as it is.** Not plans, not history. Future work lives in the roadmap.
2. **Every fact lives in one place.** If something is written twice, one copy will become wrong. Link instead.
3. **It never copies state that changes on its own:** branch names, "PR is open", test counts. Git and CI already show those. (Project rule: `sdd-workflow.md` §9.)

---

## Part 2. The supporting files around an SDD

An SDD rarely stands alone. Here is what usually surrounds it, and where each file lives in *our* project. Many enterprises keep these under `docs/`; we keep design files under `specs/` and assistant settings under `.claude/`. How every design document is written is set by one standard, `specs/standards/SDD-DOCUMENTATION-STANDARD.md`.

| File (our location) | What it is | Its exact job | Who reads it |
|---|---|---|---|
| `specs/standards/SDD-DOCUMENTATION-STANDARD.md` | Documentation standard | The only templates (system SDD, feature SDD, ADR) and the rules for metadata, IDs, traceability and compliance | Anyone writing a design document |
| `specs/architecture/SDD.md` | The system design document | The single source of truth for how the server works | Everyone |
| `specs/reviews/architecture-review.md` | Architecture review | The list of findings (`ARCH-nn`), each with its **only** status (open, resolved…), and the roadmap of future work | Architects, the board |
| `specs/architecture/adr/ADR-NNN-*.md` | Architecture decision records | One file per decision, the only full record of it (`ADR-NNN`, formerly `AD-nn`): context, decision, alternatives, consequences | Anyone asking "why is it like this?" |
| `specs/architecture/diagrams/system-architecture.md`, `component-architecture.md`, `sequence-diagrams.md` | Mermaid diagrams | Pictures of context, components and message flows, kept as text so they can be reviewed like code | Developers, reviewers |
| `src/test/resources/contract/tools-list.json` | MCP schema snapshot | The exact tool list that clients see (names, parameters, annotations). A test fails if any of it changes by accident | Developers, client teams |
| `specs/features/TASK-NNN/design.md` | Feature SDD | The one document per task, in the 15 sections of the standard: design, plan, progress log, approvals log, scope changes, deviations and evidence. Tasks up to TASK-011 are legacy records with a section map, plus `implementation-plan.md` and `traceability.md` | The owner and reviewers of that task |
| `CLAUDE.md` | Session instructions for Claude Code | The session-start procedure, where each kind of information lives, and the approval gates. Holds no system facts; it points to `SDD.md` and the rules | Claude Code at the start of every session; the owner |
| `.claude/rules/*.md` | Working rules | How we code, test and write SDDs (`coding-standards.md`, `testing-standards.md`, `sdd-workflow.md`) | Everyone writing code or documents |
| `README.md` | Front door | How to build, configure and run; short tool list | First-time users |
| `docs/SDD-Learning-Guide.md` | This guide | Teaches how to read the SDD | Learners |

**A useful way to remember it:** the SDD says *how*, the ADRs say *why*, the review says *what is wrong and what is next*, the diagrams say it *in pictures*, the schema snapshot says it *in machine form*, and traceability says *how we know*.

---

## Part 3. Walkthrough of every section of our SDD

Each section below follows the same pattern:
- **(a) What it means**, in plain words.
- **(b) Why architects care.**
- **(c) Our server**: what our `SDD.md` actually says.

Section numbers in this part follow version 3.0 of the system SDD. Version 4.0 ([`specs/architecture/SDD.md`](../specs/architecture/SDD.md)) uses the 19-section template of the documentation standard; its Appendix A maps every 3.x section to its 4.0 place.

### 3.0 Document control (the top of the document)

| Field | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| Project | The name and build coordinates of the software | Makes sure everyone talks about the same thing | `com.aditya:github-mcp-server:0.0.1` |
| Description | One line on what it is for | Quick sense of purpose | "GitHub Requirements Engineering MCP Server" |
| Document version, date | Which edition of the document this is | Reviewers must know which edition they approved | Version 3.0, 2026-12-15 |
| Document type | What kind of document and for which audience | Sets expectations for depth and structure | "Structured for Architecture Review Board (ARB) review" |
| Related documents, Diagrams | Links to the review, story designs and diagram files | Avoids copying the same content twice | Links to the review, the decision register and three diagram files |
| Change history | A table of versions with one line per change | Shows how the design evolved and who changed what | Versions 1.0 to 3.0; rows before 3.0 use old section numbers (Appendix B maps them) |
| How to read: status labels | Tags that say how sure we are about a statement | Separates "the code does this" from "we hope this is true" | Six labels, below |

**The six status labels** are the most important reading tool in the document:

| Label | Plain meaning | Example from our SDD |
|---|---|---|
| **[Implemented]** | It exists in the code or configuration | Bounded retry of 502–504 (§3.5.3) |
| **[Verified]** | Someone ran it and watched it happen | stdout carries only protocol messages (§7.1) |
| **[Limitation]** | A known weakness | `state` is a free string in the `list_issues` schema (§4.2) |
| **[Proposed]** | An idea, not built | Target logging design (§7.2) |
| **[ASSUMPTION]** | Believed true, not checked by us | GitHub's 5,000 requests per hour limit (§6.1) |
| **[TBD]** | Not decided yet; someone must decide | SLO targets (§7.3) |

> Tip: a statement with **no** label describes the current implementation. A good SDD never marks something [Verified] without evidence.

### 3.1 Section 1: Executive summary

The part a busy manager or board member reads. It must make sense on its own.

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 1.1 Purpose and scope | Why the document exists and what it covers | Stops arguments about what is in or out | Covers `src/main`, `src/test`, `pom.xml`, `application.yml`, `.mcp.json` and the observed MCP behaviour |
| 1.2 System summary | The system in one paragraph | The "elevator pitch" for the design | A Spring Boot process with no web server; four read-only GitHub tools over STDIO; compact JSON results |
| 1.3 Architecture at a glance | A one-table overview of the key choices | Lets a reviewer spot a problem in one minute | Deployment, transport, execution model, tools, integration, identity, data, resilience, observability, quality gates, each with a link |
| 1.4 ARB assessment | The architect's verdict: fit, strengths, risks, limits, decisions needed | The board's meeting agenda | "Fit for a local, single-user, read-only tool server"; not ready for shared deployment; five decisions requested |
| 1.5 Objectives | Business goals (why build it) and technical goals (how it should behave) | Every design choice should serve a goal | Business: let an AI assistant read GitHub data for requirements work. Technical: headless, token kept out of code, clear errors, input checked first |
| 1.6 Glossary | Short definitions of special words | New readers are not blocked by jargon | MCP, STDIO, tool annotations, PAT, ADR, ARB, SLO, STRIDE |

### 3.2 Section 2: System context and diagrams

Answers: *what talks to what, where does it run, and how does one request flow?*

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 2.1 System context | The system as a box, with every person and system around it | Shows trust boundaries: where data leaves your control | Developer → MCP client ↔ our server ↔ GitHub; tool results go on to the AI model provider. Client and server run as the same OS user |
| 2.2 Deployment view | Where the software physically runs | Decides security, scaling and operations | One JVM started by the MCP client from `.mcp.json`; no network port opened |
| 2.3 Logical layers | The software sliced into layers with one-way dependencies | Layers that only point downwards keep code easy to change | Transport (Spring AI) → tool layer → mapping and paging → GitHub client → GitHub |
| 2.4 Tool-call sequence | One request, step by step, as a sequence diagram | Shows where validation, retries and errors happen | Schema check → input check → `GitHubApiClient` (with bounded retries) → map to a compact result |
| 2.5 Application execution flow | Startup and runtime in numbered steps | Shows when things can fail (startup or per call) | A missing token stops startup *before* the protocol starts; then `initialize`, `tools/list`, `tools/call` |
| 2.6 Technology stack | Languages, frameworks, versions | Versions drive support, security patches and upgrades | Java 21, Spring Boot 4.1.2, Spring AI 2.0.0, JDK `HttpClient`, Jackson 3, Logback to stderr |

**Reading tip for Mermaid diagrams:** boxes are things, arrows are calls or data, dotted arrows are "weaker" links such as logs or configuration, and a `subgraph` box is a boundary such as a machine or a trust zone.

### 3.3 Section 3: Component design

Answers: *what are the parts inside, and what does each one do?*

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 3.1 Component catalogue | A table of every main part: kind, job, what it depends on | One place to see responsibilities and coupling | `RepositoryTools`, `IssueTools`, `GitHubApiClient`, `GitHubProperties`, mappers, DTO records, `pagination` |
| 3.2 Design patterns | Well-known solutions the code uses | Shared vocabulary; tells you what to expect in code | Constructor injection, DTOs with allow-list mapping, gateway (API client), guard clauses |
| 3.3 SOLID assessment | An honest check against five design principles | Finds where change will hurt later | Dependency inversion "not followed": tools depend on the concrete `GitHubApiClient` |
| 3.4 Package structure | The folder and package tree, and the rules between packages | Structure decides how easy it is to add a feature | Package by feature: `repository`, `issue`; shared `github`, `pagination`; rules enforced by `PackageDependencyTest` |
| 3.5 Class responsibilities | What each important class does | Lets a developer find the right place to change | 3.5.1 entry point; 3.5.2 settings and their validation; 3.5.3 HTTP client, retry and rate-limit logic; 3.5.4 tool classes; 3.5.5 paging and repository types |
| 3.6 Configuration | Every setting, its value and its effect | Wrong configuration causes many outages | `github.api.*` (base URL, token, timeouts, retries) and the log file location |

**Field tip:** in the `GitHubProperties` table (§3.5.2), each row has *Field, Type, Default, Value in `application.yml`, Constraint*. The **Constraint** column is the one reviewers check most: it tells you what bad values are rejected at startup, such as a base URL that does not start with `https://`.

### 3.4 Section 4: MCP tool and API contracts

The **contract** is the promise the server makes to its clients. Breaking it breaks other people's work, so this is the section client teams read most closely.

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 4.1 Common behaviour | Rules shared by all tools: output format, two-stage checks, common errors | Write once, not four times | JSON string output; the framework checks types first, then the tool checks values; one shared error table |
| 4.2 Tool specifications | A full spec per tool (fields below) | Clients build against this | `list_repositories`, `get_repository`, `list_issues`, `get_issue` |
| 4.3 Validation consistency | Whether all tools check inputs the same way | Inconsistent rules confuse users and hide bugs | Same owner and repository regex in three tools; the repository regex accepts `.` and `..` (ARCH-10) |
| 4.4 Tool schemas | The JSON Schema clients receive | The machine-readable contract | Generated from method signatures; pinned by the snapshot test |
| 4.5 Tool annotations | Safety hints sent with each tool | Clients use them to decide whether to ask the user for confirmation | All four: `readOnlyHint: true`, `destructiveHint: false` |
| 4.6 Server capabilities | What the server says it can do at handshake | Advertising features you do not have misleads clients | Advertises tools, resources, prompts, completions, logging; only tools are real (ARCH-18) |
| 4.7 Contract and compatibility policy | Result rules, size limits, error format, what counts as a breaking change | Lets clients upgrade safely | Size limits per tool; errors are text with no codes; versioning rule is [TBD] (ARCH-29) |
| 4.8 GitHub REST API integration | How we call the outside API | External APIs are a major source of failures and cost | `GET` only, API version `2022-11-28`, only HTTP 200 is success, redirects not followed |

**The fields of one tool specification (§4.2)**, using `list_repositories`:

| Field | (a) What it means | (b) Why it matters | (c) In `list_repositories` |
|---|---|---|---|
| Status line | Implemented or verified, and in which story | Tells you how much to trust the spec | "[Implemented] [Verified] since TASK-002" |
| Purpose | What the tool is for, in one sentence | Prevents misuse | Lists repositories owned by the token's user |
| Declaration | Name, title, annotations, description | Exactly what the AI client and model see | Title "List my repositories", read-only annotations, a description that names untrusted fields |
| Input | Parameter table: type, required, default, allowed values | Clients must send valid input | `visibility` (default `all`), `page` (default 1), `perPage` (default 30, max 35) |
| Processing flow | Numbered steps from call to result | Shows the order of checks and calls | Checks visibility, then paging, then one `GET /user/repos?...` |
| Output | The result shape, with an example | Clients parse this | `items` (8 fields each), `pagination`, `filter` |
| Error scenarios | Each failure and its exact message | Clients and users must be able to act on errors | `perPage must be between 1 and 35`, and so on |
| [Verified] observed behaviour | What was seen in live tests | Proof, not promises | An unknown argument is ignored |
| [Limitation] | Known weaknesses | Honest expectations | Only owned repositories; `openIssuesCount` includes pull requests |

### 3.5 Section 5: Security and threat model

Answers: *what are we protecting, from whom, and how?*

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 5.1 Token management | Where the secret comes from and how it is sent | Secrets are the most attacked asset | `GITHUB_TOKEN` from the environment; sent as `Authorization: Bearer`; its scopes are the only access control |
| 5.2 Sensitive information handling | A control list: where the secret must never appear | Leaks usually happen through logs and error messages | Never in code, results, errors or project logs; checked by tests |
| 5.3 Security observations | Notable security facts, good and bad | Gives the reviewer the full picture | Fails fast without a token; third-party text reaches the AI; error text shows Java method names |
| 5.4 Token lifecycle | The secret's whole life: supply, memory, transport, output, rotation, leak response | Enterprises need a plan for expiry and leaks | Rotation runbook and leak response are [TBD] |
| 5.5 Permissions per tool | The minimum token rights each tool needs | Least privilege limits damage | Metadata (read) for repositories; Issues and Metadata (read) for issues; marked [ASSUMPTION] |
| 5.6 Threat model (STRIDE) | Threats by category, with mitigation and remaining risk | A structured way not to forget a threat type | Prompt injection through issue text is the main residual risk (Medium) |

**STRIDE in one line each:** **S**poofing (pretending to be someone), **T**ampering (changing data or instructions), **R**epudiation (denying an action), **I**nformation disclosure (leaks), **D**enial of service (blocking use), **E**levation of privilege (gaining more rights).

### 3.6 Section 6: Resiliency, rate limiting and error handling

Answers: *what happens when things go wrong, and how long can a call take?*

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 6.1 Quota, retry budget, latency | How much of the external API we use, what we retry, the worst case time | Prevents surprise outages and runaway costs | 1 request per call (+ up to 2 retries); rate limits never retried; worst case about 31.5 s to 91.5 s |
| 6.2 Error-handling approach | How errors are represented and reach the client | Consistent errors are easier to handle | JDK unchecked exceptions; the framework turns them into `isError: true` results |
| 6.3 Status mapping | Each HTTP status and its exception and message | Every failure gets a clear, safe message | 401 → "GitHub authentication failed. Check your token." and so on |
| 6.4 Observations | Weak spots in the error design | Honest list for future work | GitHub's own error detail is dropped (ARCH-09) |
| 6.5 Failure-mode analysis | A table of failures (F1–F18): detection, behaviour, what the client sees, recovery | The core of resilience review | F1 missing token, F4 rate limit, F12 very large response, F13 lost replies with overlapping calls |

**Why "rate limits are never retried" is a design choice:** retrying when GitHub says "slow down" makes the problem worse. The server reports the wait time and lets the client decide.

### 3.7 Section 7: Observability and service levels

Answers: *can we see what the system is doing, and how good must it be?*

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 7.1 Logging and the STDIO channel | Where log lines go | For an STDIO server, a log line on stdout corrupts the protocol | Logs go to stderr and a file, never stdout; a test checks this on every build |
| 7.2 Observability | Logs, metrics, traces, request IDs: what exists and what is planned | You cannot fix what you cannot see | Today framework logs only; a target design is [Proposed] (ARCH-22) |
| 7.3 Non-functional requirements and SLOs | Quality targets: platform, startup, latency, size, security; service level objectives | Turns "fast and reliable" into numbers you can test | Latency and success-rate targets are [TBD]; none defined for a local tool |

**NFR vs SLO:** a *non-functional requirement* is any quality the system must have ("HTTPS only"). An *SLO* is a measurable target for running service ("95% of calls finish in under 2 s"). Our SDD is honest that SLOs are not yet defined.

### 3.8 Section 8: Architecture decision records (ADRs)

An **ADR** records one important decision with its reasons, so nobody has to guess later.

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 8.1 ADR index | One line per decision, with status, findings addressed and a link to its full record in the decision register | Quick overview of what is settled; the full record exists once | AD-01: tools may read public and private repositories the token can see. AD-02: client-controlled pages, max 35, larger requests rejected. Both Accepted on 2026-12-13 |
| 8.2 Design trade-offs | Choices not (yet) registered as ADRs, with alternatives and costs | Shows the options that were rejected | STDIO vs HTTP, `SYNC` vs async, JDK client vs SDK, no caching, and more |

**The fields of an ADR** (in the decision register):

| Field | Plain meaning | AD-02 example |
|---|---|---|
| Status | Proposed, Accepted, Superseded | Accepted, implemented for both list tools |
| Context | The problem that forced a decision | List tools silently dropped everything after 100 items |
| Decision | What we chose | Client-controlled pagination with a server maximum |
| Rationale | Why this option | The client decides how much data it needs; the limit bounds response size |
| Consequences | What follows, good and bad | `hasNextPage` from the `Link` header; a page of issues can be shorter than `perPage` |

### 3.9 Section 9: Risks, limitations and assumptions

Answers: *what could still go wrong, and what are we not sure about?*

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| 9.1 Risk register | Risks with a rating and the mitigation in place, each identified by its source (a finding, a limitation or a section) | The board decides which risks to accept; one ID per weakness avoids the same risk under three numbers | L14 prompt injection (Medium), §6.1 quota used up by a model loop ([TBD]), ARCH-30 lost replies |
| 9.2 Accepted limitations | Weaknesses accepted by design (`L`-numbers); anything to fix is a finding (`ARCH-nn`) instead | Users and reviewers see the real boundaries, without duplicate IDs | L4 no caching, L14 third-party text reaches the model, L22 owned repositories only |
| 9.3 Assumptions and open questions | Things believed but unproven, and unanswered questions | Hidden assumptions cause surprises | A6 token scopes unknown; A12 cause of lost replies |
| 9.4 Future enhancements | A pointer to the roadmap | Keeps future work in one place | Roadmap in `architecture-review.md` §6 |

**Risk vs limitation vs assumption:** a *limitation* is a weakness we know is there. A *risk* is something bad that *might* happen. An *assumption* is something we *believe* but have not proven.

### 3.10 Appendix A: Verification strategy

| Subsection | (a) What it means | (b) Why architects care | (c) Our server |
|---|---|---|---|
| A.1 Test inventory | Each test class, its type and what it covers | Shows how the design is protected | Tool, contract, snapshot, client, retry, process and package-rule tests |
| A.2 Test run notes | Where test results are shown | Results change every run, so they are not copied | Results are on each pull request's CI check |
| A.3 Runtime verification | Manual checks of the built JAR and live calls | Proof behind every [Verified] label | Evidence recorded, dated, in each task SDD (stories up to TASK-011: `traceability.md`) |
| A.4 Mocking strategy | How external systems are faked in tests | Realistic but fast and safe tests | JDK `HttpServer` stub for HTTP; Mockito for tool tests |
| A.5 Coverage gaps | What is not tested | Honest view of test risk | Concurrent requests over STDIO; no coverage tool |
| A.6 Continuous integration | The automatic build and test on every pull request | A green check is required to merge | `./mvnw -B test` on Java 21; branch protection with one review |

### 3.11 Appendix B: Section map

A table from old section numbers (v2.1) to new ones (v3.0). **Why it matters:** older documents still cite old numbers, and the map lets you find the right place without guessing.

---

## Part 4. Cheat-sheet and checklist

### 4.1 Reading an SDD in 15 minutes

1. **Document control:** check the version and date. Is it the edition you were asked to review?
2. **Executive summary (§1):** read the "at a glance" table and the assessment. Write down the risks and decisions requested.
3. **Context diagram (§2.1):** find every arrow that crosses a trust boundary. That is where data leaves your control.
4. **Contracts (§4):** for each tool or API, check input, output, errors and the compatibility rule.
5. **Security (§5):** where do secrets come from, where can they never appear, and what is the main residual threat?
6. **Failure modes (§6.5):** pick three failures and check that each has detection, behaviour and recovery.
7. **Risks (§9):** are the [TBD] and [ASSUMPTION] items acceptable for this release?

### 4.2 Checking an SDD: the reviewer's checklist

**Structure and honesty**
- [ ] Every claim of observed behaviour is labelled [Verified], and the evidence is recorded somewhere.
- [ ] Unchecked external behaviour is labelled [ASSUMPTION]; undecided items are labelled [TBD].
- [ ] No branch names, "PR is open", or test counts. Those go stale.
- [ ] Each fact appears once; other places link to it.
- [ ] Every link and section reference resolves.

**Architecture**
- [ ] A context diagram shows all external systems and trust boundaries.
- [ ] A deployment view shows where it runs and what network ports are open.
- [ ] Layers or packages depend in one direction only, and something enforces it.
- [ ] Every important decision has an ADR with context, decision, rationale and consequences.

**Contracts**
- [ ] Each operation has: purpose, inputs (type, required, default, allowed values), output shape, error list with exact messages.
- [ ] Output size is bounded, or the gap is flagged.
- [ ] There is a rule for breaking vs additive changes, and a versioning approach (or a [TBD]).
- [ ] Safety metadata (for MCP: annotations) matches what the operation really does.

**Security**
- [ ] Secrets: source, storage, transport, where they must never appear, rotation, leak response.
- [ ] Least-privilege permissions per operation.
- [ ] A threat model (STRIDE or similar) with residual risk per threat.
- [ ] Untrusted input and output are named (for AI tools: prompt-injection risk).

**Resilience and operations**
- [ ] What is retried, how many times, with what waits, and what is never retried.
- [ ] Worst-case time per call, compared with the client's timeout.
- [ ] External quota or cost per call.
- [ ] A failure-mode table: detection, behaviour, user impact, recovery.
- [ ] Logging rules (what is never logged), metrics, SLOs, or an explicit [TBD].

**Risks and verification**
- [ ] A risk register with ratings, mitigations and owners or sources.
- [ ] Limitations and assumptions listed and linked to findings.
- [ ] A verification strategy: which tests protect which part of the design.

### 4.3 Writing an SDD: a starter order

1. Start with the **context diagram** and the **system summary**. If you cannot draw it, you do not understand it yet.
2. Write the **contracts** next. They change least and matter most to others.
3. Add **components**, then **security**, then **resilience**.
4. Record each real choice as an **ADR** while you still remember why you made it.
5. Finish with **risks, limitations and assumptions**. Be honest; reviewers trust a document that admits its gaps.
6. Write the **executive summary last**, when you know what the document says.
7. Run the checklist in 4.2 on your own draft before asking anyone else.

### 4.4 Words you will meet

| Word | Meaning in one line |
|---|---|
| ADR | A short record of one decision and why it was made |
| ARB | Architecture Review Board: the group that approves designs |
| Contract | The promise an API makes: inputs, outputs, errors |
| Idempotent | Calling it twice has the same effect as calling it once |
| MCP | Model Context Protocol: how AI clients discover and call tools |
| NFR | Non-functional requirement: a quality, such as speed or security |
| Residual risk | The risk that remains after mitigations |
| SLO | A measurable target for a running service |
| STDIO | Communication through a process's standard input and output |
| Trust boundary | A line where data passes between parties that trust each other differently |
