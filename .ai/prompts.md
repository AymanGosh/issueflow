## Infrastructure


Prompt 1:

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



Prompt 2:
Implement all domain enums.

Create:

UserRole
- ADMIN
- DEVELOPER

TicketStatus
- TODO
- IN_PROGRESS
- IN_REVIEW
- DONE

TicketPriority
- LOW
- MEDIUM
- HIGH
- CRITICAL

TicketType
- BUG
- FEATURE
- TECHNICAL

Requirements:

- place enums in appropriate packages
- use architecture.md package structure
- do not create entities yet

Show planned file changes before editing.




Prompt 3:

Planning Mode

Review database strategy.

For this take-home assignment should we:

1. Use JPA generated schema (ddl-auto=update)
2. Use schema.sql as schema owner

Recommend the simpler implementation.

Do not modify files.



Prompt 4:
Apply the approved database configuration changes.

Requirements:

1. Keep Hibernate schema generation:
   spring.jpa.hibernate.ddl-auto=update

2. Disable SQL initialization:
   spring.sql.init.mode=never

3. Remove the test profile mssql SQL-init configuration and replace it with:
   spring.sql.init.mode=never

Do not make any other architectural changes.

Show planned file modifications before editing.


Prompt 5:
Create or update .ai/project-status.md.

Include:

- completed work
- architectural decisions
- implemented files
- pending tasks
- next recommended steps

Do not modify application code.