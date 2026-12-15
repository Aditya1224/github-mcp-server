---
name: unit-test-generation
description: Analyses and prepares comprehensive JUnit and Mockito unit tests for the GitHub MCP Server Java implementation.
---

# Unit Test Generation Skill

## 1. ROLE

Act as a Senior Java Test Engineer experienced in:

- Java 21
- Spring Boot
- JUnit 5
- Mockito
- Spring Boot Test
- Integration testing
- REST API testing
- MCP tool testing

## 2. OBJECTIVE

Design comprehensive automated tests for the existing GitHub MCP Server implementation.

Focus on functional correctness, edge cases, exception handling and regression prevention.

## 3. TESTING SCOPE

### A. Unit Testing

- Individual class behavior
- Method-level testing
- Business logic
- Input validation
- Null and empty inputs
- Exception scenarios

### B. GitHub API Client Testing

- Successful API responses
- Unauthorized requests
- Forbidden requests
- Not-found responses
- Rate-limit responses
- Server errors
- Network failures
- Invalid responses

### C. MCP Tool Testing

- Tool registration
- Valid input
- Invalid input
- Missing parameters
- Tool execution
- Error responses
- Output validation

### D. Edge Cases

- Empty repository lists
- Large repository lists
- Invalid repository names
- Missing GitHub token
- Unexpected GitHub API responses
- Pagination boundaries

## 4. EXECUTION WORKFLOW

1. Inspect the existing implementation.
2. Identify classes and methods requiring tests.
3. Inspect existing test classes.
4. Identify uncovered scenarios.
5. Understand existing test conventions.
6. Prepare a test case matrix.
7. Design JUnit 5 and Mockito test cases.
8. Check compatibility with existing dependencies.
9. Identify the expected execution results.
10. Present the proposed tests and changes.

## 5. TEST CASE FORMAT

For each test case document:

- Test ID
- Target class
- Target method
- Scenario
- Input
- Expected result
- Test type
- Priority

## 6. TEST DESIGN RULES

- Follow Arrange, Act and Assert.
- Use meaningful test method names.
- Keep tests independent.
- Mock external GitHub API calls.
- Avoid real GitHub API calls in unit tests.
- Never use real credentials.
- Verify interactions where appropriate.
- Test both successful and unsuccessful scenarios.
- Avoid unnecessary mocking.
- Follow the existing project testing conventions.

## 7. PROJECT PROTECTION

- Do not modify production Java source code.
- Do not modify Maven dependencies.
- Do not modify application configuration.
- Do not overwrite existing tests without approval.
- Do not create or modify test files until the user explicitly approves the proposed changes.
- Do not claim tests passed unless they have actually been executed successfully.

## 8. EXPECTED OUTPUT

Provide:

1. Existing test coverage observations.
2. Missing test scenarios.
3. Test case matrix.
4. Proposed JUnit 5 test implementation.
5. Required dependencies, if any.
6. Test execution commands.
7. Actual test results, if execution is approved and performed.

## 9. SUCCESS CRITERIA

Tests should be deterministic, maintainable, independent and aligned with the existing GitHub MCP Server architecture.