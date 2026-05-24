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



Prompt 6:
Implement all JPA entities for IssueFlow.

Create:

1. User
2. Project
3. Ticket
4. Comment
5. Mention
6. TicketDependency
7. Attachment
8. AuditLog

Requirements:

- Use JPA/Hibernate annotations
- Use Lombok
- Inherit from BaseEntity where appropriate
- Use proper relationships (OneToMany, ManyToOne, etc.)
- Add @Version to:
  - Ticket
  - Comment

Project:
- deleted flag for soft delete

Ticket:
- status
- priority
- type
- dueDate
- isOverdue
- deleted flag
- assignee
- project

Comment:
- author
- ticket

TicketDependency:
- ticket
- blockedByTicket

Mention:
- comment
- user

Attachment:
- ticket
- filename
- contentType
- fileSize
- filePath

AuditLog:
- action
- actor
- entityType
- entityId
- timestamp

Do not create repositories, services or controllers yet.

Show planned file changes before editing.



Prompt 7:
Generate Spring Data JPA repositories for all entities.

Create repositories for:

- User
- Project
- Ticket
- Comment
- Mention
- TicketDependency
- Attachment
- AuditLog

Add custom query methods needed for:

- find tickets by project
- workload calculation
- soft deleted entities
- dependency lookup
- mentions lookup
- audit filtering

Keep repositories focused and simple.

Do not create services or controllers.

Show planned file changes before editing.











# AI Prompt Summary

This document summarizes the significant AI prompts used during development of the IssueFlow project.

---

# Project Analysis & Architecture

## Architecture Analysis

Purpose:
Analyze the assignment requirements and propose a project architecture.

Prompt Summary:
- Review the assignment
- Design entities and relationships
- Propose package structure
- Define implementation phases
- Define testing strategy

Outcome:
- architecture.md
- project-status.md
- implementation roadmap

---

# Infrastructure

## Infrastructure Layer

Purpose:
Create common infrastructure components shared across the application.

Prompt Summary:
Implement:

- BaseEntity
- JPA Auditing
- ErrorResponse DTO
- GlobalExceptionHandler
- ResourceNotFoundException
- BusinessRuleException
- ConflictException

Outcome:
- Common exception handling
- Auditing support
- Standardized API error responses

---

# Domain Enums

## Enum Creation

Purpose:
Create all project enums.

Prompt Summary:
Implement:

- UserRole
- TicketStatus
- TicketPriority
- TicketType

Outcome:
- Shared domain enums
- Validation of allowed values

---

# Database Configuration

## Database Strategy Review

Purpose:
Evaluate schema management strategy.

Prompt Summary:
Compare:

- JPA-generated schema
- schema.sql ownership

Outcome:
- Hibernate schema generation retained
- SQL initialization disabled

---

# Domain Model

## Entity Implementation

Purpose:
Create all JPA entities and relationships.

Prompt Summary:
Implement:

- User
- Project
- Ticket
- Comment
- Mention
- Attachment
- AuditLog
- TicketDependency

Requirements:
- JPA relationships
- Lombok
- Auditing support
- Optimistic locking via @Version

Outcome:
- Complete domain model

---

# Repository Layer

## Repository Implementation

Purpose:
Create persistence layer.

Prompt Summary:
Generate repositories for all entities.

Requirements:
- CRUD support
- Custom lookup queries
- Project/ticket lookup methods

Outcome:
- Spring Data JPA repositories

---

# User Management

## User CRUD Design

Purpose:
Design User Management feature.

Prompt Summary:
Explain:

- DTOs
- Service methods
- Endpoints
- Validation rules
- Error scenarios

Outcome:
- CRUD design before implementation

---

## User DTOs

Purpose:
Create request/response objects.

Prompt Summary:
Implement:

- CreateUserRequest
- UpdateUserRequest
- UserResponse

Outcome:
- Validated API contracts

---

## User Service

Purpose:
Implement business logic.

Prompt Summary:
Implement:

- createUser
- getUserById
- getAllUsers
- updateUser
- deleteUser

Rules:
- unique username
- unique email

Outcome:
- User business layer

---

## User Controller

Purpose:
Expose REST endpoints.

Prompt Summary:
Implement:

POST /users
GET /users/{id}
GET /users
PUT /users/{id}
DELETE /users/{id}

Outcome:
- Fully working User CRUD

---

# Project Management

## Project CRUD

Purpose:
Implement project management functionality.

Prompt Summary:
Implement:

- Create Project
- Get Project
- Get All Projects
- Update Project
- Delete Project

Rules:
- ownerId must reference existing User

Outcome:
- Fully working Project CRUD

---

# Ticket Management

## Ticket CRUD Design

Purpose:
Design ticket lifecycle and business rules.

Prompt Summary:
Explain:

- DTOs
- Service methods
- Validation rules
- Status transitions
- Optimistic locking

Outcome:
- Ticket implementation plan

---

## Ticket Management Implementation

Purpose:
Implement ticket business logic.

Prompt Summary:
Implement:

- Create Ticket
- Get Ticket
- Update Ticket
- Delete Ticket
- Get Tickets By Project

Rules:

Status flow:

TODO
→ IN_PROGRESS
→ IN_REVIEW
→ DONE

Restrictions:

- No backward transitions
- DONE tickets cannot be modified
- projectId must exist
- assigneeId must exist if provided

Outcome:
- Working ticket lifecycle management

---

# Comment Management

## Comment CRUD

Purpose:
Implement ticket comments.

Prompt Summary:
Implement:

- Add Comment
- Get Ticket Comments
- Update Comment
- Delete Comment

Rules:

- ticketId must exist
- authorId must exist
- optimistic locking using @Version

Outcome:
- Fully working Comment Management

---

# Concurrency Handling

## Optimistic Locking

Purpose:
Prevent concurrent modifications.

Prompt Summary:
Use:

@Version

on:

- Ticket
- Comment

Require version field during updates.

Outcome:
- Concurrent updates safely prevented
- Conflicting edits return HTTP 409




Implement Ticket Dependencies.

Requirements:

Endpoints:

POST /tickets/{ticketId}/dependencies
GET /tickets/{ticketId}/dependencies
DELETE /tickets/{ticketId}/dependencies/{blockerId}

Rules:

- Both tickets must exist
- Both tickets must belong to the same project
- Prevent duplicate dependencies
- A ticket cannot depend on itself
- A ticket cannot transition to DONE if any blocker is not DONE

Use existing Ticket and TicketDependency entities.

Implement:

- DTOs
- Service
- Controller


Implement Comment Mentions feature.

Requirements:

When a comment contains:

@username

the system should:

1. Find matching users by username
2. Matching is case-insensitive
3. Create Mention records
4. Associate the mentioned user with the comment

Features:

GET /users/{userId}/mentions

Returns all comments where the user was mentioned.

Newest comments first.

Comment responses must include:

mentionedUsers:
[
  {
    "id": 1,
    "username": "john",
    "fullName": "John Doe"
  }
]

On comment update:

- Re-evaluate mentions
- Create newly added mentions
- Remove deleted mentions

Requirements:

- Use existing User, Comment and Mention entities
- Use existing repositories when possible
- Keep implementation simple
- Do not implement notifications
- Persist mentions only

Show planned file changes before editing.




Planning Mode:

Design JWT Authentication for IssueFlow.

Requirements:

Endpoints:

POST /auth/login
POST /auth/logout
GET /auth/me

Requirements:

- Spring Security
- JWT authentication
- BCrypt password hashing
- Persistent token revocation support
- Protect all endpoints except login
- Existing User entity already contains:
  username, password, email, fullName, role

Show:

1. Package structure
2. DTOs
3. SecurityConfig design
4. Filter chain
5. JWT claims
6. Revoked token design
7. Database changes
