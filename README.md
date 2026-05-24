# IssueFlow

A RESTful backend for project and ticket management, built with Java 21 and Spring Boot. IssueFlow supports full ticket lifecycle management, JWT-based authentication, file attachments, CSV import/export, and concurrent editing protection.

> This assignment was implemented with the assistance of **Claude Sonnet 4.6** (claude-sonnet-4-6) by Anthropic.

---

## Table of Contents

- [Architecture](#architecture)
- [Technology Stack](#technology-stack)
- [Features](#features)
- [Database Overview](#database-overview)
- [Authentication Flow](#authentication-flow)
- [Running Locally](#running-locally)
- [Running Tests](#running-tests)
- [API Overview](#api-overview)
- [Project Structure](#project-structure)
- [Future Improvements](#future-improvements)

---

## Architecture

IssueFlow follows a strict layered architecture:

```
Controller  →  Service  →  Repository  →  Database
```

Each layer has a single responsibility:

| Layer | Responsibility |
|---|---|
| Controller | HTTP request/response mapping, input validation |
| Service | Business logic, transaction management |
| Repository | Database access via Spring Data JPA |
| Database | PostgreSQL persistence |

Cross-cutting concerns (security, exception handling, auditing) live in dedicated packages outside the feature layers.

---

## Technology Stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3 |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL |
| Security | Spring Security + JWT (jjwt 0.12) |
| Build | Maven |
| Containerization | Docker / Docker Compose |
| Testing | JUnit 5, Mockito |

---

## Features

### Authentication
- JWT login with BCrypt password hashing
- Stateless sessions — no server-side session state
- Token revocation on logout (persisted in database)
- All business endpoints require a valid Bearer token

### User Management
- Create, read, update, and delete users
- Two roles: `ADMIN` and `DEVELOPER`
- Mention retrieval per user (`@username` detection)

### Project Management
- Full CRUD for projects
- Soft delete — deleted projects are hidden from API responses but preserved in the database

### Ticket Management
- Full CRUD for tickets within a project
- Soft delete
- Enforced one-way status transitions: `TODO → IN_PROGRESS → IN_REVIEW → DONE`
- Backward transitions are rejected with a `400 Bad Request`
- DONE tickets are immutable — all update attempts are rejected
- Optimistic locking via `@Version` to prevent concurrent edit conflicts
- Auto-assignment to the developer with the lowest open ticket count

### Comment Management
- Create, read, update, and delete comments on tickets
- `@username` mention detection (case-insensitive) on every save
- Optimistic locking to prevent concurrent edit conflicts

### Ticket Dependencies
- Mark one ticket as blocked by another
- A ticket cannot transition to `DONE` while it has unresolved blockers

### Mentions
- Comments are scanned for `@username` patterns on creation and update
- Mentions are persisted and retrievable per user via `GET /users/{userId}/mentions`

### Attachments
- Upload files to a ticket
- List and delete attachments per ticket
- File type and file size validation

### CSV Import / Export
- Export all tickets in a project to a CSV file
- Import tickets from a CSV file with partial success handling — valid rows are imported even if some rows fail

### Testing
- Unit tests with JUnit 5 and Mockito
- Mocked repositories — no database required to run unit tests
- Status transition logic and DONE-ticket immutability fully covered

---

## Database Overview

Key entities and their relationships:

```
User
 ├── owns → Project (many)
 └── assigned to → Ticket (many)

Project
 └── contains → Ticket (many, soft-deleted)

Ticket
 ├── has → Comment (many, with @version)
 ├── has → Attachment (many)
 ├── blocks / blocked by → Ticket (self-referential via TicketDependency)
 └── mentioned in → Mention (many)

RevokedToken
 └── stores jti + expiry for logout invalidation
```

Soft delete is implemented with a `deleted` boolean column on `Project` and `Ticket`. All queries filter `deleted = false` automatically.

Optimistic locking uses a `@Version Long version` column on `Ticket` and `Comment`. Concurrent updates that pass a stale version receive a `409 Conflict` response.

---

## Authentication Flow

```
Client                          Server
  │                               │
  │  POST /auth/login             │
  │  { username, password }  ───► │  Verify credentials (BCrypt)
  │                               │  Generate JWT (HS256, 24h TTL)
  │  ◄─── { token, user info }    │
  │                               │
  │  GET /any-endpoint            │
  │  Authorization: Bearer <token>│
  │                          ───► │  Validate signature + expiry
  │                               │  Check jti not in revoked_tokens
  │                               │  Inject UserPrincipal into context
  │  ◄─── 200 response            │
  │                               │
  │  POST /auth/logout            │
  │  Authorization: Bearer <token>│
  │                          ───► │  Extract jti + expiry
  │                               │  Persist to revoked_tokens
  │  ◄─── 204 No Content         │
  │                               │
  │  GET /any-endpoint            │
  │  Authorization: Bearer <token>│  (same token as before)
  │                          ───► │  jti found in revoked_tokens
  │  ◄─── 401 Unauthorized        │
```

JWT claims: `sub` (username), `uid` (user id), `role`, `jti` (UUID for revocation), `iat`, `exp`.

---

## Running Locally

### Prerequisites

- Java 21
- Docker and Docker Compose
- Maven (or use the included `mvnw` wrapper)

### Steps

**1. Start the database:**
```bash
docker compose up -d
```

**2. Run the application:**
```bash
./mvnw spring-boot:run
```

The API will be available at `http://localhost:8080`.

**3. Seed an initial user** (connect to PostgreSQL and run):
```sql
INSERT INTO users (username, email, password_hash, full_name, role, created_at, updated_at)
VALUES (
  'admin',
  'admin@example.com',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'Admin User',
  'ADMIN',
  NOW(), NOW()
);
```
> Password for this seed user is `password`.

**4. Log in:**
```http
POST http://localhost:8080/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password"
}
```

Use the returned `token` as `Authorization: Bearer <token>` on all subsequent requests.

---

## Running Tests

**Run all tests:**
```bash
./mvnw clean test
```

**Run a specific test class:**
```bash
./mvnw test -Dtest=TicketServiceTest
```

On Windows use `.\mvnw.cmd` instead of `./mvnw`.

Expected output on success:
```
[INFO] Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## API Overview

All endpoints except `POST /auth/login` require `Authorization: Bearer <token>`.

### Authentication

| Method | Path | Description |
|---|---|---|
| POST | `/auth/login` | Log in, receive JWT |
| POST | `/auth/logout` | Revoke current token |
| GET | `/auth/me` | Get current user info |

### Users

| Method | Path | Description |
|---|---|---|
| POST | `/users` | Create user |
| GET | `/users` | List all users |
| GET | `/users/{id}` | Get user by ID |
| PUT | `/users/{id}` | Update user |
| DELETE | `/users/{id}` | Delete user |
| GET | `/users/{id}/mentions` | Get comments where user is mentioned |

### Projects

| Method | Path | Description |
|---|---|---|
| POST | `/projects` | Create project |
| GET | `/projects` | List all projects |
| GET | `/projects/{id}` | Get project by ID |
| PUT | `/projects/{id}` | Update project |
| DELETE | `/projects/{id}` | Soft-delete project |

### Tickets

| Method | Path | Description |
|---|---|---|
| POST | `/tickets` | Create ticket |
| GET | `/tickets/{id}` | Get ticket by ID |
| PUT | `/tickets/{id}` | Update ticket (status, priority, assignee) |
| DELETE | `/tickets/{id}` | Soft-delete ticket |
| GET | `/projects/{projectId}/tickets` | List tickets in a project |
| GET | `/tickets/export?projectId={id}` | Export tickets to CSV |
| POST | `/tickets/import?projectId={id}` | Import tickets from CSV |

### Comments

| Method | Path | Description |
|---|---|---|
| POST | `/tickets/{ticketId}/comments` | Add comment |
| GET | `/tickets/{ticketId}/comments` | List comments on ticket |
| PUT | `/comments/{commentId}` | Update comment |
| DELETE | `/comments/{commentId}` | Delete comment |

### Ticket Dependencies

| Method | Path | Description |
|---|---|---|
| POST | `/tickets/{ticketId}/dependencies` | Add a blocker |
| GET | `/tickets/{ticketId}/dependencies` | List blockers |
| DELETE | `/tickets/{ticketId}/dependencies/{blockerId}` | Remove a blocker |

### Attachments

| Method | Path | Description |
|---|---|---|
| POST | `/tickets/{ticketId}/attachments` | Upload file |
| GET | `/tickets/{ticketId}/attachments` | List attachments |
| DELETE | `/attachments/{attachmentId}` | Delete attachment |

### Error Responses

All errors follow a consistent shape:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Ticket with id 42 not found"
}
```

| HTTP Status | Cause |
|---|---|
| 400 | Validation failure, illegal status transition, DONE ticket modification |
| 401 | Missing, invalid, or revoked token |
| 403 | Authenticated but not authorized |
| 404 | Resource not found |
| 409 | Optimistic locking conflict (stale version) |

---

## Project Structure

```
src/main/java/com/att/tdp/issueflow/
├── auth/                   # Login, logout, token revocation
│   └── dto/
├── security/               # JWT filter, UserPrincipal, entry points
├── config/                 # SecurityConfig, JpaConfig
├── user/                   # User CRUD
│   └── dto/
├── project/                # Project CRUD (soft delete)
│   └── dto/
├── ticket/                 # Ticket CRUD, status machine, CSV
│   └── dto/
├── comment/                # Comment CRUD, mention detection
│   └── dto/
├── mention/                # Mention persistence and retrieval
├── dependency/             # Ticket blocker relationships
│   └── dto/
├── attachment/             # File upload/download
│   └── dto/
├── audit/                  # Audit log entity and service
├── common/                 # BaseEntity (createdAt, updatedAt)
└── exception/              # GlobalExceptionHandler, exception types
```

---

## Future Improvements

- **Role-based access control** — restrict project deletion to `ADMIN`, ticket assignment to project members
- **Escalation scheduler** — automatically escalate priority of overdue tickets (`LOW → MEDIUM → HIGH → CRITICAL`)
- **Pagination** — add page/size parameters to list endpoints
- **Audit log endpoint** — expose audit trail via REST for admin inspection
- **Notification system** — notify mentioned users and assignees via email or webhook
