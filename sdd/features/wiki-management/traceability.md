# Traceability: Wiki management

| Item | Value |
|---|---|
| Task | Not yet assigned (no TASK-nnn issue exists for this feature) |
| Origin | [Issue #1](https://github.com/Aditya1224/github-mcp-server/issues/1), TASK-001 §2 GitHub integration and §3 MCP tools: `list_wiki_pages`, `read_wiki_page` |
| Branch | None yet |
| Pull request | None |
| Status | **Not started.** [SDD.md](SDD.md) and [implementation-plan.md](implementation-plan.md) are empty. |
| Related | [SDD.md](../../SDD.md) · [Architecture decisions](../../architecture/architecture-decisions.md) |

## 1. Origin requirements to current state

| Origin item (issue #1) | Tool | Current state | Status |
|---|---|---|---|
| Read GitHub Wiki documentation | `read_wiki_page` | Not implemented | Not met |
| Retrieve Wiki page names | `list_wiki_pages` | Not implemented | Not met |
| Read architecture documentation through MCP | both | Not implemented | Not met |

## 2. Design questions for the feature SDD

| Question | Why it matters |
|---|---|
| How are wiki pages read? | The GitHub REST API has no wiki endpoint. A wiki is a separate Git repository (`<repo>.wiki.git`). Options: clone or fetch it, or read raw files. This decides whether a new dependency or a Git process is needed (approval required). |
| Which repositories are allowed? | AD-01 allows public and private repositories the token can see |
| How large can a page be? | Bound the payload, as for repository listing (NFR-02 of TASK-002) |
| Is wiki content untrusted? | Yes. Anyone with wiki edit rights writes it (ARCH-05) |
| Pagination of `list_wiki_pages` | Follow AD-02 if the page count can be large |

## 3. Requirements to design, code and tests

To be filled in when the feature SDD defines FR and NFR IDs (see `sdd/templates/traceability-template.md`).

| Requirement | Design | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
