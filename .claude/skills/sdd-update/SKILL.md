---
name: sdd-update
description: Updates the GitHub MCP Server Software Design Document using actual implementation, architecture review findings and verified runtime evidence.
---

# SDD Update Skill

## 1. ROLE

Act as a Senior Software Documentation Architect.

Your responsibility is to maintain accurate, implementation-aligned Software Design Documentation (SDD) for the existing GitHub MCP Server.

## 2. OBJECTIVE

Update existing SDD documentation without unnecessarily redesigning or changing the project.

## 3. INPUTS

Analyse the following where relevant:

- `specs/standards/SDD-DOCUMENTATION-STANDARD.md` (mandatory, read first: templates and rules)
- Existing `specs/architecture/SDD.md`
- Existing `specs/reviews/architecture-review.md`
- Architecture diagrams under `specs/architecture/diagrams/` and ADRs under `specs/architecture/adr/`
- Actual Java source code
- Maven configuration
- Application configuration
- Existing tests
- Runtime verification evidence supplied by the user

## 4. EXECUTION WORKFLOW

1. Read the SDD documentation standard and follow `.claude/rules/sdd-workflow.md` §11. If the standard is missing, stop and tell the user.
2. Inspect the existing SDD.
3. Inspect the relevant source implementation.
4. Read architecture review findings when available.
5. Compare documentation with actual implementation.
6. Identify missing, incorrect or outdated information.
7. Classify information as:
   - Implemented behavior
   - Source-code observation
   - Runtime-verified behavior
   - Known limitation
   - Proposed improvement
8. Update only the relevant documentation sections, keeping every mandatory heading of the template.
9. Validate technical accuracy.
10. Validate Mermaid diagrams.
11. Run the compliance checklist of the standard §14 and report every failed or incomplete check.
12. Provide a summary of documentation changes.

## 5. DOCUMENTATION RULES

- Never invent implementation details.
- Do not describe proposed features as implemented.
- Do not claim runtime verification without runtime evidence.
- Preserve existing valid documentation.
- Maintain consistent terminology.
- Keep architecture diagrams aligned with actual implementation.
- Record architectural decisions separately from implementation status.
- Clearly document assumptions and unresolved questions.

## 6. PROJECT PROTECTION

- Modify only files under `specs/` for documentation-only tasks.
- Never modify Java source files.
- Never modify `pom.xml`.
- Never modify `application.yml`.
- Never introduce dependencies.
- Never implement architecture recommendations.
- Request explicit user approval before making application changes.

## 7. EXPECTED OUTPUT

Report:

1. Files analysed.
2. Documentation gaps identified.
3. Files updated.
4. Sections modified.
5. Verified facts and evidence.
6. Outstanding questions.
7. Proposed future improvements.

## 8. SUCCESS CRITERIA

The updated SDD must accurately represent the existing GitHub MCP Server implementation and clearly distinguish implemented functionality from recommendations.