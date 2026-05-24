# IssueFlow - Claude Code Instructions

## Project Overview

IssueFlow is a Spring Boot backend application for project and ticket management.

Technology stack:

- Java 21
- Spring Boot 3.x
- PostgreSQL
- Spring Security
- JWT Authentication
- Maven
- Docker Compose
- JPA / Hibernate
- JUnit 5
- Testcontainers

---

## Architecture Rules

Use a layered architecture:

Controller
↓
Service
↓
Repository
↓
Database

Packages:

com.att.tdp.issueflow

├── auth
├── user
├── project
├── ticket
├── comment
├── attachment
├── dependency
├── audit
├── security
├── scheduler
├── common
├── exception
├── config

---

## Development Rules

1. Do not regenerate existing code unnecessarily.
2. Reuse existing DTOs and services whenever possible.
3. Prefer clean, readable code over clever code.
4. Follow Spring Boot best practices.
5. Return only changed files when implementing features.
6. Keep controllers thin.
7. Business logic belongs in services.
8. Database access belongs in repositories.
9. Use constructor injection.
10. Add validation annotations where appropriate.

---

## Security Rules

Use JWT authentication.

Endpoints:

POST /auth/login
POST /auth/logout
GET /auth/me

All business endpoints require authentication.

Passwords must be hashed using BCrypt.

---

## Database Rules

Use PostgreSQL.

Use JPA/Hibernate.

For concurrent editing:

Use optimistic locking:

@Version
private Long version;

Required for:

- Ticket
- Comment

---

## Ticket Rules

Status transitions:

TODO
→ IN_PROGRESS
→ IN_REVIEW
→ DONE

Backward transitions are forbidden.

DONE tickets cannot be modified.

---

## Comment Rules

Comments support concurrent editing protection using optimistic locking.

Mentions:

@username

must be detected case-insensitively.

---

## Soft Delete Rules

Projects and Tickets use soft delete.

Field:

deleted = true

Deleted records must be hidden from normal API responses.

---

## Audit Rules

Every create/update/delete action must generate an AuditLog record.

Support:

USER actions
SYSTEM actions

---

## Auto Assignment Rules

When assigneeId is absent:

1. Find all DEVELOPER users
2. Count non-DONE tickets
3. Assign lowest workload user
4. Tie breaker = oldest registration date

---

## Escalation Rules

Overdue tickets:

LOW → MEDIUM → HIGH → CRITICAL

CRITICAL overdue:

isOverdue = true

Manual priority updates reset escalation state.

---

## Testing Requirements

Generate:

- Unit tests
- Integration tests

Prioritize:

Authentication
Ticket workflow
Dependencies
Mentions
Auto Assignment
Escalation

Use Testcontainers for PostgreSQL integration testing.

---

## Before Any Implementation

Always:

1. Analyze existing code.
2. Check architecture.md.
3. Check implementation-plan.md.
4. Modify only required files.
5. Explain intended changes before implementation.
