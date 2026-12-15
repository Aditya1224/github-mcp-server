# Architecture Decisions

Register of accepted architectural decisions for the GitHub MCP Server. Each entry is a summary. The full decision record (context, rationale, consequences and remaining gaps) is in [SDD.md §2.3](../SDD.md#23-architectural-decisions).

| Item | Value |
|---|---|
| Related documents | [SDD.md](../SDD.md) · [Architecture review](../architecture-review.md) · [System architecture](system-architecture.md) · [Component architecture](component-architecture.md) · [Sequence diagrams](sequence-diagrams.md) |
| Last updated | 2026-12-15 |

## Decision index

| ID | Title | Status | Date | Implemented by | Findings addressed |
|---|---|---|---|---|---|
| AD-01 | Repository access scope | Accepted | 2026-12-13 | TASK-002 (`list_repositories`), TASK-007 (`list_issues`, `get_issue`), TASK-008 (`get_repository`) | ARCH-07 |
| AD-02 | Client-controlled pagination with a server-enforced maximum | Accepted | 2026-12-13 | TASK-002 (`list_repositories`), TASK-007 (`list_issues`) | ARCH-03, ARCH-04 |

## AD-01: Repository access scope

- **Decision:** Tools may access public and private repositories available to the configured token. Tool descriptions must state this accurately.
- **Implemented:** `list_repositories` uses `GET /user/repos?affiliation=owner`: the token owner's own repositories only, which is narrower than AD-01 allows. Each result includes `visibility`.
- **Implemented (TASK-007):** `list_issues` and `get_issue` say "that the configured token can read, public or private".
- **Implemented (TASK-008):** `get_repository` says "that the configured token can read, public or private"; its result includes `visibility`. All four tools now follow AD-01.

## AD-02: Pagination

- **Decision:** Optional `page` and `perPage`. The server enforces a maximum page size and **rejects** larger requests. Each result reports `hasNextPage` from GitHub's `Link: rel="next"` header.
- **Implemented:** `list_repositories` with default 30 and maximum **35** (`PageRequest.MAX_PER_PAGE`). The maximum was lowered from 100 by TASK-002 deviation D-01, so that a full page stays within 100 KB.
- **Implemented (TASK-007):** `list_issues` with the same `PageRequest`, `PageInfo` and `LinkHeader`. Pull requests are removed after paging, so a page can hold fewer than `perPage` issues, or none, while `hasNextPage` is true; `excludedPullRequests` says how many were removed.

## Feature-level design deviations

Approved deviations from a feature design. They are recorded in the feature SDD and listed here so they are not lost.

| ID | Feature | Summary | Record |
|---|---|---|---|
| D-01 | TASK-002 | Maximum `perPage` 35 instead of 100 | [Feature SDD §17.1](../features/repository-listing/TASK-002/SDD.md#171-deviations-from-the-v01-design) |
| D-02 | TASK-002 | `RepositoryMapper` created inside `RepositoryTools`; constructor unchanged | [Feature SDD §17.1](../features/repository-listing/TASK-002/SDD.md#171-deviations-from-the-v01-design) |

## Adding a decision

1. Use the next free `AD-nn` ID.
2. Add the full record to `SDD.md` §2.3: status, decision, context, rationale, consequences, gaps.
3. Add a row to the index above and a short summary section.
4. Link the decision from every feature SDD that implements it.
