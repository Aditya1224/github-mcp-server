# ADR-001: Repository access scope

| Field | Value |
|---|---|
| Document Title | ADR-001: Repository access scope |
| Document Type | ADR |
| Document ID | ADR-001 (formerly AD-01) |
| Version | 1.0 |
| Status | Accepted (2026-12-13) |
| Created Date | 2026-12-13 |
| Last Updated | 2026-12-16 |
| Author/Owner | Aditya1224 |
| Related Issues | [#2](https://github.com/Aditya1224/github-mcp-server/issues/2) (TASK-002), [#11](https://github.com/Aditya1224/github-mcp-server/issues/11) (TASK-007), [#12](https://github.com/Aditya1224/github-mcp-server/issues/12) (TASK-008) |
| Related ADRs | [ADR-002](ADR-002-client-controlled-pagination.md) |
| Findings addressed | ARCH-07 |

The text below is the record of AD-01 from the former decision register, unchanged except for its headings and links (TASK-012). Index: [Main System SDD §17.1](../SDD.md#171-adr-index).

## 1. Context
The original descriptions said "public", while three of the four tools returned private data the token can see (ARCH-07).

Rationale: Requirements work often happens in private repositories. Limiting the server to public data would remove the main use case. Wrong descriptions mislead both the model and the user about what data can be exposed.

## 2. Decision
Tools may access **public and private** repositories available to the configured GitHub token. Tool descriptions must state this accurately.

## 3. Alternatives considered
Not documented. The record states the rejected option only through its rationale: limiting the server to public data.

## 4. Consequences
- Because private data may be returned, the prompt-injection and data-exposure risks in [SDD.md §11](../SDD.md#11-security-architecture) apply to private content as well.
- Repository results include `visibility`, so users can see when private data is involved.
- The token's scopes become the only access control. Least-privilege token setup is documented in SDD.md §11.1.

## 5. Implementation
**[Implemented]** for all four tools (TASK-002, TASK-007, TASK-008); `list_repositories` in a narrower form: only repositories the token owner **owns**.

How each tool applies AD-01:

| Tool | Behaviour |
|---|---|
| `list_repositories` | `GET /user/repos?…&affiliation=owner`: the token owner's own public and private repositories. Repositories of other users, of organisations, and those where the user is only a collaborator are not listed (decision of TASK-002). Each result includes `visibility`. |
| `get_repository`, `list_issues`, `get_issue` | Any repository the token can read; the descriptions say "that the configured token can read, public or private". `get_repository` results include `visibility`. |
