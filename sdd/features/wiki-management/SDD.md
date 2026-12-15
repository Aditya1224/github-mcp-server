# Feature: Wiki management

Feature overview. Each user story of this feature has its own folder `TASK-nnn/` with its own `SDD.md`, `implementation-plan.md` and `traceability.md`, created from `sdd/templates/`. A story edits only its own folder, so stories developed in parallel do not conflict (see `.claude/rules/sdd-workflow.md` §6).

| Item | Value |
|---|---|
| Origin | [Issue #1](https://github.com/Aditya1224/github-mcp-server/issues/1), TASK-001 §2 and §3: `list_wiki_pages`, `read_wiki_page` |
| MCP tools | `list_wiki_pages`, `read_wiki_page` (neither implemented) |
| Stories | None yet. No `TASK-nnn/` folder exists. |
| Related | [SDD.md](../../SDD.md) · [Architecture decisions](../../architecture/architecture-decisions.md) |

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
