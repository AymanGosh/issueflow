Implement Phase 1 Infrastructure for the IssueFlow Spring Boot project.

Requirements:

Create:

1. BaseEntity
   - createdAt
   - updatedAt
   - JPA auditing support

2. ErrorResponse DTO

3. GlobalExceptionHandler
   - ResourceNotFoundException -> 404
   - IllegalArgumentException -> 400
   - MethodArgumentNotValidException -> 400
   - Generic Exception -> 500

4. Enable auditing configuration

5. Create custom exceptions:
   - ResourceNotFoundException
   - BusinessRuleException
   - ConflictException

Architecture requirements:
- Follow CLAUDE.md
- Follow architecture.md
- Use constructor injection
- Keep code simple and production-quality

IMPORTANT:
- Do not implement business modules yet.
- Show planned file changes before editing.