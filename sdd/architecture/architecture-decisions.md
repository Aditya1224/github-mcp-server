# Architecture Decisions

The only full record of each architectural decision for the GitHub MCP Server. [SDD.md §8](../SDD.md#8-architecture-decision-records) lists the decisions with one line each and links here.

| Item | Value |
|---|---|
| Related documents | [SDD.md](../SDD.md) · [Architecture review](../architecture-review.md) · [System architecture](system-architecture.md) · [Component architecture](component-architecture.md) · [Sequence diagrams](sequence-diagrams.md) |

## Decision index

| ID | Title | Status | Date | Implemented by | Findings addressed |
|---|---|---|---|---|---|
| AD-01 | Repository access scope | Accepted | 2026-12-13 | TASK-002 (`list_repositories`), TASK-007 (`list_issues`, `get_issue`), TASK-008 (`get_repository`) | ARCH-07 |
| AD-02 | Client-controlled pagination with a server-enforced maximum | Accepted | 2026-12-13 | TASK-002 (`list_repositories`), TASK-007 (`list_issues`) | ARCH-03, ARCH-04 |

## AD-01: Repository access scope

| Field | Value |
|---|---|
| Status | **Accepted** (2026-12-13). **[Implemented]** for all four tools (TASK-002, TASK-007, TASK-008); `list_repositories` in a narrower form: only repositories the token owner **owns**. |
| Decision | Tools may access **public and private** repositories available to the configured GitHub token. Tool descriptions must state this accurately. |
| Context | The original descriptions said "public", while three of the four tools returned private data the token can see (ARCH-07). |
| Rationale | Requirements work often happens in private repositories. Limiting the server to public data would remove the main use case. Wrong descriptions mislead both the model and the user about what data can be exposed. |

How each tool applies AD-01:

| Tool | Behaviour |
|---|---|
| `list_repositories` | `GET /user/repos?…&affiliation=owner`: the token owner's own public and private repositories. Repositories of other users, of organisations, and those where the user is only a collaborator are not listed (decision of TASK-002). Each result includes `visibility`. |
| `get_repository`, `list_issues`, `get_issue` | Any repository the token can read; the descriptions say "that the configured token can read, public or private". `get_repository` results include `visibility`. |

Consequences:
- Because private data may be returned, the prompt-injection and data-exposure risks in [SDD.md §5](../SDD.md#5-security-and-threat-model) apply to private content as well.
- Repository results include `visibility`, so users can see when private data is involved.
- The token's scopes become the only access control. Least-privilege token setup is documented in SDD.md §5.1.

## AD-02: Client-controlled pagination with a server-enforced maximum

| Field | Value |
|---|---|
| Status | **Accepted** (2026-12-13). **[Implemented]** for `list_repositories` (TASK-002) and `list_issues` (TASK-007). |
| Decision | **Client-controlled pagination with a server-enforced maximum page size.** |
| Context | The list tools originally fetched one page of up to 100 items and silently dropped the rest (ARCH-03). |
| Rationale | The client, and through it the model, decides how much data it needs and can fetch more when it does. The server's limit stops any single response from growing without bound, which also limits payload size. |

Behaviour as implemented (decisions of 2026-12-15, TASK-002):
- Optional `page` (default 1) and `perPage` (default 30) parameters.
- The server maximum `perPage` is **35**, a constant (`PageRequest.MAX_PER_PAGE`). A larger request is **rejected**, not reduced. 35 was chosen instead of GitHub's limit of 100 so that a full page stays within 100 KB even with escaped or multi-byte descriptions (TASK-002, deviation D-01).
- Each result tells the client whether **more pages are available** (`hasNextPage`), based on GitHub's `Link: rel="next"` header, so a list is never silently incomplete. **[Verified]** live (TASK-002).
- `list_issues` (TASK-007) uses the same `PageRequest`, `PageInfo` and `LinkHeader`. Because GitHub counts pull requests in its issue pages and the tool removes them, a page can hold fewer than `perPage` issues, or none, while `hasNextPage` is true; `excludedPullRequests` reports how many were removed.

Consequences:
- **[Implemented]** `GitHubApiClient.getResponse` returns status, body and response headers (`GitHubResponse`); `get` delegates to it and is unchanged for its callers.
- **[Implemented]** List tools return a structure (items, pagination, filter), not the raw GitHub array (ARCH-04).
- The generic `pagination` package is shared by both list tools.

## Feature-level design deviations

Approved deviations from a task design are recorded once, in that task: in its task `SDD.md` (`D-<task>-nn`; up to TASK-011 in its `traceability.md`), or for TASK-002 in its [SDD §17.1](../features/repository-listing/TASK-002/SDD.md#171-deviations-from-the-v01-design) (D-01, D-02). A deviation that changes a decision above is also stated in the decision's record, as D-01 is for AD-02.

## Adding a decision

1. Use the next free `AD-nn` ID (reserve it first when another task is in progress: `.claude/rules/sdd-workflow.md` §7.5).
2. Write the full record here: status, decision, context, rationale, consequences.
3. Add a row to the index above and a one-line row to the index in `SDD.md` §8.1.
4. Name the decision in every task SDD that implements it.
