# AI-Assisted Development Log

## Models Used

During development the following AI tools were used:

- Claude Code (Sonnet 4)
  - Architecture planning
  - Code generation
  - Refactoring
  - Test generation
  - Documentation support

- ChatGPT (GPT-5.5)
  - Architecture review
  - Design validation
  - Security review
  - Testing strategy
  - Documentation review

All generated code was manually reviewed, integrated, tested, and modified where required.

---

# Prompt 1 – Infrastructure Setup

Model:
Claude Code (Sonnet 4)

Goal:
Create common infrastructure components before implementing business features.

Prompt:

```text
Implement Phase 1 Infrastructure for the IssueFlow Spring Boot project.

Requirements:

Create:

- BaseEntity
- ErrorResponse DTO
- GlobalExceptionHandler
- Auditing configuration
- ResourceNotFoundException
- BusinessRuleException
- ConflictException

Follow CLAUDE.md and architecture.md.
Show planned file changes before editing.
```

Outcome:

- BaseEntity created
- Auditing enabled
- Standardized error handling
- Custom exception hierarchy

---

# Prompt 2 – Domain Model Design

Model:
Claude Code (Sonnet 4)

Goal:
Create all JPA entities and relationships.

Prompt:

```text
Implement all JPA entities for IssueFlow.

Create:

- User
- Project
- Ticket
- Comment
- Mention
- Attachment
- TicketDependency

Requirements:

- JPA relationships
- Lombok
- Auditing support
- @Version on Ticket and Comment
```

Outcome:

- Complete domain model
- Entity relationships established
- Optimistic locking enabled

---

# Prompt 3 – Ticket Management

Model:
Claude Code (Sonnet 4)

Goal:
Implement ticket lifecycle management.

Prompt:

```text
Implement Ticket Management.

Requirements:

- Create Ticket
- Get Ticket
- Update Ticket
- Delete Ticket
- Get Tickets By Project

Rules:

TODO
→ IN_PROGRESS
→ IN_REVIEW
→ DONE

Restrictions:

- No backward transitions
- DONE tickets cannot be modified
```

Outcome:

- Ticket CRUD
- Status transition validation
- Business rule enforcement

---

# Prompt 4 – Ticket Dependencies

Model:
Claude Code (Sonnet 4)

Goal:
Prevent blocked tickets from being completed.

Prompt:

```text
Implement Ticket Dependencies.

Requirements:

POST /tickets/{ticketId}/dependencies
GET /tickets/{ticketId}/dependencies
DELETE /tickets/{ticketId}/dependencies/{blockerId}

Rules:

- Same project validation
- No self-dependencies
- No duplicate dependencies
- Block completion until blockers are DONE
```

Outcome:

- Dependency management
- Completion validation

---

# Prompt 5 – Comment Mentions

Model:
Claude Code (Sonnet 4)

Goal:
Support @username mentions.

Prompt:

```text
Implement Comment Mentions feature.

Requirements:

- Detect @username
- Case-insensitive matching
- Persist Mention entities
- GET /users/{userId}/mentions
- Re-evaluate mentions on update
```

Outcome:

- Mention detection
- Mention persistence
- Mention retrieval endpoint

---

# Prompt 6 – Attachment Management

Model:
Claude Code (Sonnet 4)

Goal:
Allow ticket file attachments.

Prompt:

```text
Implement Attachment Management.

Requirements:

- Upload attachment
- List attachments
- Delete attachment

Constraints:

- Max file size 10MB
- Allowed types:
  image/png
  image/jpeg
  application/pdf
  text/plain
```

Outcome:

- File upload support
- Validation rules
- Attachment persistence

---

# Prompt 7 – CSV Import/Export

Model:
Claude Code (Sonnet 4)

Goal:
Support bulk ticket migration.

Prompt:

```text
Implement Ticket CSV Export and Import.

Requirements:

GET /tickets/export
POST /tickets/import

Use Apache Commons CSV.

Support:
- commas
- quotes
- escaped values

Return import summary:
created
failed
errors
```

Outcome:

- CSV export
- CSV import
- Partial success handling

---

# Prompt 8 – JWT Authentication

Model:
Claude Code (Sonnet 4)

Goal:
Secure all application endpoints.

Prompt:

```text
Design JWT Authentication for IssueFlow.

Requirements:

POST /auth/login
POST /auth/logout
GET /auth/me

Requirements:

- Spring Security
- JWT
- BCrypt
- Token revocation
- Stateless authentication
```

Outcome:

- JWT authentication
- Logout token revocation
- Protected endpoints
- Current user endpoint

---

# Prompt 9 – Testing Strategy

Model:
ChatGPT (GPT-5.5)

Goal:
Identify high-value test coverage.

Prompt:

```text
Recommend the most important service-layer tests for this project.

Focus on:

- Ticket lifecycle
- Dependency validation
- Mention parsing
- CSV import
- Authentication
```

Outcome:

- Unit test plan
- Business rule verification
- Mockito-based service tests

---

# Accountability Statement

AI tools were used as development assistants for planning, code generation, review, and documentation.

All generated code was manually reviewed, tested, debugged, integrated, and adapted to project requirements before inclusion in the final solution.

The final implementation and all submitted code remain the responsibility of the author.