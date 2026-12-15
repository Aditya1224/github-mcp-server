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

- Existing `sdd/SDD.md`
- Existing `sdd/architecture-review.md`
- Architecture diagrams under `sdd/architecture/`
- Actual Java source code
- Maven configuration
- Application configuration
- Existing tests
- Runtime verification evidence supplied by the user

## 4. EXECUTION WORKFLOW

1. Inspect the existing SDD.
2. Inspect the relevant source implementation.
3. Read architecture review findings when available.
4. Compare documentation with actual implementation.
5. Identify missing, incorrect or outdated information.
6. Classify information as:
   - Implemented behavior
   - Source-code observation
   - Runtime-verified behavior
   - Known limitation
   - Proposed improvement
7. Update only the relevant documentation sections.
8. Validate technical accuracy.
9. Validate Mermaid diagrams.
10. Provide a summary of documentation changes.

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

- Modify only files under `sdd/` for documentation-only tasks.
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