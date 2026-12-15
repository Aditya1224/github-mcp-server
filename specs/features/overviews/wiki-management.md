# Feature: Wiki management

Feature overview. Each task of this feature has its own folder `TASK-nnn/` with one `SDD.md`, created from `sdd/templates/task-sdd-template.md` (folders up to TASK-011 also hold `implementation-plan.md` and `traceability.md`). A task edits only its own folder while in progress (see `.claude/rules/sdd-workflow.md` §7).

| Item | Value |
|---|---|
| Origin | [Issue #1](https://github.com/Aditya1224/github-mcp-server/issues/1), TASK-001 §2 and §3: `list_wiki_pages`, `read_wiki_page` |
| MCP tools | `list_wiki_pages`, `read_wiki_page` (neither implemented) |
| Stories | The `TASK-*` folders in this directory |
| Related | [SDD.md](../../architecture/SDD.md) · [Architecture decisions](../../architecture/SDD.md#17-architecture-decisions) |

## 1. Origin requirements and current state

| Origin item (issue #1) | Tool | Current state | Status |
|---|---|---|---|
| Read GitHub Wiki documentation | `read_wiki_page` | Not implemented | Not met |
| Retrieve Wiki page names | `list_wiki_pages` | Not implemented | Not met |
| Read architecture documentation through MCP | both | Not implemented | Not met |

## 2. Design questions for the first story

| Question | Why it matters |
|---|---|
| How are wiki pages read? | The GitHub REST API has no wiki endpoint. A wiki is a separate Git repository (`<repo>.wiki.git`). Options: clone or fetch it, or read raw files. This decides whether a new dependency or a Git process is needed (approval required). |
| Which repositories are allowed? | AD-01 allows public and private repositories the token can see |
| How large can a page be? | Bound the payload, as for repository listing (TASK-002 NFR-02) |
| Is wiki content untrusted? | Yes. Anyone with wiki edit rights writes it (ARCH-05) |
| Pagination of `list_wiki_pages` | Follow AD-02 if the page count can be large |
