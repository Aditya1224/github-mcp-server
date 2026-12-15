# Traceability: TASK-nnn, <Feature title>

<!-- TEMPLATE. Copy to sdd/features/<feature>/TASK-nnn/ and rename (feature-sdd-template.md -> SDD.md, implementation-plan-template.md -> implementation-plan.md, traceability-template.md -> traceability.md). Then fix the links: change "../" to "../../../" and drop "-template" from the three sibling file names (feature-sdd-template.md -> SDD.md). Delete this comment. -->

| Item | Value |
|---|---|
| Task | TASK-nnn |
| GitHub issue | [#<n>](https://github.com/<owner>/<repo>/issues/<n>) |
| Branch | `feature/task<nnn>-<short-name>` |
| Pull request | #<pr> (description contains `Closes #<n>`) |
| Commits | `<sha>` … |
| Status | Not started / In progress / Implemented / Verified |
| Related | [Feature SDD](feature-sdd-template.md) · [Implementation plan](implementation-plan-template.md) |

## 1. Issue to requirements

Each acceptance criterion or scope line of the GitHub issue, mapped to feature requirements.

| Issue item | Requirements | Status |
|---|---|---|
| | FR-01 | Met / Partly met / Not met |

## 2. Requirements to design, code and tests

| Requirement | Design (feature SDD §) | Code | Tests | Acceptance | Status |
|---|---|---|---|---|---|
| FR-01 | | `Class#method` | `TestClass` (T-XXX-01) | AC-01 | |

## 3. Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-01 | Pass / Fail / Not run | test name or live check |

## 4. Architecture decisions and findings

| ID | Effect of this feature |
|---|---|
| AD-nn | |
| ARCH-nn | |

## 5. Deviations

| ID | Summary | Approved |
|---|---|---|

## 6. Gaps and follow-ups

| Gap | Action |
|---|---|
