# IssueFlow — Architecture Reference

## 1. Requirements Summary

### Core (must-have)
| Area | Key constraint |
|---|---|
| Users | ADMIN or DEVELOPER role; username + email unique |
| Auth | JWT login/logout/me; BCrypt passwords; server-side token deny-list or short expiry |
| Projects | Soft-delete only; restore by ADMIN |
| Tickets | Forward-only status (TODO→IN_PROGRESS→IN_REVIEW→DONE); DONE tickets immutable; soft-delete; optimistic lock |
| Comments | Optimistic lock; `@mention` parsing on create & update |

### Extended (must-have per PDF §3)
| Feature | Key constraint |
|---|---|
| Audit Log | Append-only; every CUD action; actor = USER or SYSTEM |
| Ticket Dependencies | Same-project constraint; blocks DONE transition if unresolved blockers exist |
| Attachments | ≤10 MB; PNG/JPEG/PDF/text only; stored on disk or DB blob |
| CSV Export/Import | Apache Commons CSV (already in pom.xml); RFC-4180 quoting |
| Soft Delete | `deleted` flag; hidden from standard queries; ADMIN-only restore |
| @Mentions | Case-insensitive username match; re-evaluated on comment update |
| Auto-Escalation | Scheduled job; LOW→MEDIUM→HIGH→CRITICAL; `isOverdue` flag at CRITICAL; manual patch resets |
| Auto-Assignment | Least-loaded DEVELOPER in project on ticket creation; tie-break = oldest `createdAt`; audit entry actor=SYSTEM |
| Workload API | `GET /projects/{id}/workload` — non-DONE tickets per DEVELOPER, sorted ascending |

### Additional
- Input validation via `spring-boot-starter-validation` (Bean Validation 3)
- Structured error responses (RFC 7807 Problem Details recommended)
- `run.md` with setup/build/test steps
- `prompts.md` documenting AI usage and model name

---

## 2. Domain Model

```
User
  id, username (unique), email (unique), fullName, role (ADMIN|DEVELOPER)
  passwordHash, createdAt

Project
  id, name, description, ownerId → User
  deleted (boolean, default false), createdAt

Ticket
  id, title, description
  status   (TODO|IN_PROGRESS|IN_REVIEW|DONE)
  priority (LOW|MEDIUM|HIGH|CRITICAL)
  type     (BUG|FEATURE|TECHNICAL)
  projectId → Project, assigneeId → User (nullable)
  dueDate (timestamp, nullable), isOverdue (boolean, default false)
  deleted (boolean, default false)
  version (Long — optimistic lock)
  createdAt, updatedAt

Comment
  id, ticketId → Ticket, authorId → User
  content (text)
  version (Long — optimistic lock)
  createdAt, updatedAt

Mention  (join between Comment and User)
  id, commentId → Comment, userId → User

TicketDependency  (blocker relationship)
  id, ticketId → Ticket, blockedById → Ticket
  UNIQUE(ticketId, blockedById)

Attachment
  id, ticketId → Ticket, filename, contentType, fileSize
  filePath (stored on disk, UUID-named)
  uploadedAt

AuditLog  (append-only, no updates/deletes)
  id, action (CREATE|UPDATE|DELETE|AUTO_ASSIGN|...), entityType, entityId
  performedBy → User (nullable for SYSTEM), actor (USER|SYSTEM)
  timestamp
```

---

## 3. Entity Relationships

```
User ──────────────────────────────────────────────────────────┐
  │ owns (1:N)                                                  │
  ▼                                                             │
Project ──── (soft-delete)                                      │
  │ contains (1:N)                                              │ assigned (0..1:N)
  ▼                                                             │
Ticket ───── (soft-delete, optimistic lock) ────────────────────┘
  │  │  │
  │  │  └── TicketDependency (M:N self-ref: blocked / blocker)
  │  │
  │  └── Attachment (1:N)
  │
  └── Comment (1:N, optimistic lock)
        │
        └── Mention (M:N → User)

AuditLog ── references any entity by (entityType, entityId)
```

**Key FK rules:**
- `Project.ownerId` → `users.id` (NOT NULL)
- `Ticket.projectId` → `projects.id` (NOT NULL)
- `Ticket.assigneeId` → `users.id` (nullable)
- `Comment.ticketId` → `tickets.id` (NOT NULL)
- `Comment.authorId` → `users.id` (NOT NULL)
- `TicketDependency`: both `ticket_id` and `blocked_by_id` → `tickets.id` (same project enforced in service)
- `Attachment.ticketId` → `tickets.id` (NOT NULL)
- `Mention.commentId` → `comments.id` (CASCADE DELETE)
- `Mention.userId` → `users.id` (NOT NULL)

---

## 4. Database Schema Proposal

> Replace the placeholder `schema.sql` content entirely. Strategy: `schema.sql` + `ddl-auto: none`
> (see [minimal-architecture.md](minimal-architecture.md) §2 for rationale).

```sql
CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    full_name     VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN','DEVELOPER')),
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS projects (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    owner_id    BIGINT       NOT NULL REFERENCES users(id),
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tickets (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    description TEXT,
    status      VARCHAR(20)  NOT NULL CHECK (status IN ('TODO','IN_PROGRESS','IN_REVIEW','DONE')),
    priority    VARCHAR(20)  NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    type        VARCHAR(20)  NOT NULL CHECK (type IN ('BUG','FEATURE','TECHNICAL')),
    project_id  BIGINT       NOT NULL REFERENCES projects(id),
    assignee_id BIGINT       REFERENCES users(id),
    due_date    TIMESTAMP,
    is_overdue  BOOLEAN      NOT NULL DEFAULT FALSE,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    version     BIGINT       NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS comments (
    id         BIGSERIAL PRIMARY KEY,
    ticket_id  BIGINT    NOT NULL REFERENCES tickets(id),
    author_id  BIGINT    NOT NULL REFERENCES users(id),
    content    TEXT      NOT NULL,
    version    BIGINT    NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS mentions (
    id         BIGSERIAL PRIMARY KEY,
    comment_id BIGINT NOT NULL REFERENCES comments(id) ON DELETE CASCADE,
    user_id    BIGINT NOT NULL REFERENCES users(id),
    UNIQUE (comment_id, user_id)
);

CREATE TABLE IF NOT EXISTS ticket_dependencies (
    id            BIGSERIAL PRIMARY KEY,
    ticket_id     BIGINT NOT NULL REFERENCES tickets(id),
    blocked_by_id BIGINT NOT NULL REFERENCES tickets(id),
    UNIQUE (ticket_id, blocked_by_id)
);

CREATE TABLE IF NOT EXISTS attachments (
    id           BIGSERIAL PRIMARY KEY,
    ticket_id    BIGINT       NOT NULL REFERENCES tickets(id),
    filename     VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size    BIGINT       NOT NULL,
    file_path    VARCHAR(500) NOT NULL,
    uploaded_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id           BIGSERIAL PRIMARY KEY,
    action       VARCHAR(50)  NOT NULL,
    entity_type  VARCHAR(50)  NOT NULL,
    entity_id    BIGINT,
    performed_by BIGINT       REFERENCES users(id),
    actor        VARCHAR(20)  NOT NULL CHECK (actor IN ('USER','SYSTEM')),
    timestamp    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Performance indexes
CREATE INDEX IF NOT EXISTS idx_tickets_project    ON tickets(project_id) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_tickets_assignee   ON tickets(assignee_id);
CREATE INDEX IF NOT EXISTS idx_tickets_due_date   ON tickets(due_date) WHERE deleted = FALSE AND status != 'DONE';
CREATE INDEX IF NOT EXISTS idx_comments_ticket    ON comments(ticket_id);
CREATE INDEX IF NOT EXISTS idx_mentions_user      ON mentions(user_id);
CREATE INDEX IF NOT EXISTS idx_audit_entity       ON audit_logs(entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_audit_performed_by ON audit_logs(performed_by);
```

---

## 5. Security Architecture

### JWT Flow
```
POST /auth/login
  → validate username/password (BCryptPasswordEncoder)
  → issue signed JWT (HS256, 1h expiry, unique jti claim)
  → return { accessToken, tokenType: "Bearer", expiresIn: 3600 }

POST /auth/logout
  → add token jti to in-memory ConcurrentHashMap deny-list
  → subsequent requests with this token rejected with 401

GET /auth/me
  → extract UserDetails from SecurityContextHolder
  → return user profile
```

### Dependencies to add to pom.xml
```xml
<!-- Spring Security -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<!-- JWT -->
<dependency>
  <groupId>io.jsonwebtoken</groupId>
  <artifactId>jjwt-api</artifactId>
  <version>0.12.6</version>
</dependency>
<dependency>
  <groupId>io.jsonwebtoken</groupId>
  <artifactId>jjwt-impl</artifactId>
  <version>0.12.6</version>
  <scope>runtime</scope>
</dependency>
<dependency>
  <groupId>io.jsonwebtoken</groupId>
  <artifactId>jjwt-jackson</artifactId>
  <version>0.12.6</version>
  <scope>runtime</scope>
</dependency>
```

### Endpoint Authorization Matrix
| Endpoint pattern | Public | DEVELOPER | ADMIN |
|---|---|---|---|
| `POST /auth/login` | ✓ | ✓ | ✓ |
| `GET /auth/me`, `POST /auth/logout` | — | ✓ | ✓ |
| `GET /tickets/deleted`, `GET /projects/deleted` | — | — | ✓ |
| `POST /tickets/{id}/restore`, `POST /projects/{id}/restore` | — | — | ✓ |
| All other business endpoints | — | ✓ | ✓ |

---

## 6. Package Structure

```
com.att.tdp.issueflow
├── IssueFlowApplication.java

├── config/
│   ├── SecurityConfig.java            — SecurityFilterChain, CORS
│   ├── JwtConfig.java                 — secret + expiry bound from application.yaml
│   └── SchedulerConfig.java           — @EnableScheduling

├── security/
│   ├── JwtTokenProvider.java          — generate / validate / parse JWT
│   ├── JwtAuthenticationFilter.java   — OncePerRequestFilter
│   ├── TokenDenyList.java             — ConcurrentHashMap<jti, Instant>
│   └── UserDetailsServiceImpl.java    — loads User by username for Spring Security

├── exception/
│   ├── GlobalExceptionHandler.java    — @RestControllerAdvice; maps exceptions to HTTP codes
│   ├── ResourceNotFoundException.java — 404
│   ├── BusinessRuleException.java     — 400 (status machine, DONE lock, dependency blocker)
│   └── ConflictException.java         — 409 (optimistic lock collision)

├── common/
│   └── AuditService.java              — shared helper: single log() method used by all services

├── auth/
│   ├── AuthController.java
│   ├── AuthService.java
│   └── dto/  LoginRequest, AuthResponse

├── user/
│   ├── User.java                      — @Entity
│   ├── UserRole.java                  — enum ADMIN, DEVELOPER
│   ├── UserRepository.java
│   ├── UserService.java
│   ├── UserController.java
│   └── dto/  CreateUserRequest, UpdateUserRequest, UserResponse, MentionPageResponse

├── project/
│   ├── Project.java
│   ├── ProjectRepository.java
│   ├── ProjectService.java
│   ├── ProjectController.java
│   └── dto/  CreateProjectRequest, UpdateProjectRequest, ProjectResponse, WorkloadEntry

├── ticket/
│   ├── Ticket.java
│   ├── TicketStatus.java              — enum; ordinal encodes forward-only constraint
│   ├── TicketPriority.java            — enum; ordinal encodes escalation order
│   ├── TicketType.java                — enum
│   ├── TicketRepository.java
│   ├── TicketService.java
│   ├── TicketController.java
│   ├── CsvImportExportService.java
│   └── dto/  CreateTicketRequest, UpdateTicketRequest, TicketResponse, ImportResult

├── comment/
│   ├── Comment.java
│   ├── CommentRepository.java
│   ├── CommentService.java
│   ├── CommentController.java
│   └── dto/  CreateCommentRequest, UpdateCommentRequest, CommentResponse

├── mention/
│   ├── Mention.java
│   ├── MentionRepository.java
│   └── MentionParser.java             — regex @username extractor (case-insensitive)

├── dependency/
│   ├── TicketDependency.java
│   ├── TicketDependencyRepository.java
│   ├── TicketDependencyService.java
│   └── DependencyController.java

├── attachment/
│   ├── Attachment.java
│   ├── AttachmentRepository.java
│   ├── AttachmentService.java
│   ├── AttachmentController.java
│   └── FileStorageService.java        — save/delete files; UUID filenames

├── audit/
│   ├── AuditLog.java
│   ├── AuditLogRepository.java
│   ├── AuditLogService.java
│   └── AuditLogController.java

└── scheduler/
    └── EscalationScheduler.java       — @Scheduled; promotes priority of overdue tickets
```

---

## 7. Concurrency Strategy

### Optimistic Locking (Ticket & Comment)
- `@Version private Long version;` on `Ticket` and `Comment` entities.
- JPA appends `WHERE version = ?` to every `UPDATE` statement automatically.
- On collision, JPA throws `ObjectOptimisticLockingFailureException`.
- `GlobalExceptionHandler` catches it and returns **HTTP 409 Conflict**.
- Clients must include the current `version` in PATCH requests and retry on 409.

### Escalation Scheduler
- `@Scheduled(fixedRate = ...)` on a single Spring-managed thread — no concurrency within the job.
- Entire job runs inside one `@Transactional` method; a failure rolls back all updates atomically.
- Skips `DONE` tickets and tickets without a `dueDate` in the query (`WHERE` clause).

### Token Deny-List
- `ConcurrentHashMap<String, Instant>` is thread-safe for the single-process case.
- Expired entries are removed lazily on each `isRevoked()` check via `removeIf`.

### Auto-Assignment
- Runs inside the same `@Transactional` block as ticket creation.
- Single `SELECT … ORDER BY open_ticket_count ASC, created_at ASC LIMIT 1` query atomically
  selects the assignee — no pessimistic lock needed.

---

## 8. Testing Strategy

### Unit Tests (no Spring context, no DB)
| Class under test | Scenarios |
|---|---|
| `JwtTokenProvider` | Generate → parse → validate; expired token rejected; revoked jti rejected |
| `TicketService` | Forward-only status; backward transition throws; DONE immutability; auto-assign logic |
| `MentionParser` | Single mention; multiple mentions; case-insensitivity; no false positives |
| `EscalationScheduler` | LOW→MED→HIGH→CRITICAL chain; CRITICAL stays CRITICAL; `isOverdue` flag |
| `CsvImportExportService` | RFC-4180 quoting; partial failure count; error list format |

### Integration Tests (`@SpringBootTest` + H2 + MockMvc)
| Scenario | Expected |
|---|---|
| Login → use token → logout → reuse token | 200, 200, 200, 401 |
| Ticket status backward transition | 400 |
| PATCH on DONE ticket | 400 |
| Dependency blocks DONE transition | 400 |
| Create ticket without assigneeId | Least-loaded DEVELOPER assigned; audit log entry |
| Comment with @mention → update removes mention | Mention list re-evaluated |
| Soft-delete ticket; GET tickets | Deleted ticket absent |
| ADMIN restores ticket | 200; ticket visible again |
| Non-ADMIN calls `/tickets/deleted` | 403 |
| Attachment with wrong MIME | 400 |
| Attachment >10 MB | 400 |
| CSV import with one malformed row | `created` + `failed` counts correct |

### Test Configuration
- Test `application.yaml`: H2 `MODE=PostgreSQL`, `ddl-auto: create-drop`, `sql.init.mode: never`.
- Remove the existing `platform: mssql` bug from the test config.
- Use `@BeforeEach` + `repository.save()` for test fixtures; avoid relying on `data.sql`.
- Wrap each integration test in `@Transactional` for automatic rollback.

---

## 9. Risk Areas

| Risk | Severity | Mitigation |
|---|---|---|
| Missing JWT + Security dependencies | High | First change: add `spring-boot-starter-security` + `jjwt-*` to `pom.xml` |
| `schema.sql` is a placeholder with wrong table | High | Replace entirely before any entity is mapped |
| `ddl-auto: update` left in main profile | High | Switch to `none`; Hibernate must not silently miss `CHECK` constraints |
| `platform: mssql` bug in test config | Medium | Remove it; tests currently skip SQL init silently |
| Circular audit writes | Medium | `AuditLogService` must only call `repository.save()`; no further side effects |
| Dependency same-project constraint | Medium | Enforce in service, not only at DB level; both tickets must share `project_id` |
| DONE ticket + escalation scheduler conflict | Medium | Escalation query must filter `status != 'DONE'` |
| H2 / PostgreSQL dialect gaps | Medium | `BIGSERIAL`, `CHECK`, partial indexes work in Postgres; H2 skips them silently — test entity logic only, not DDL |
| File storage path traversal | Low | UUID filename on disk; never expose `filePath` to client; never pass to shell |
| Token deny-list lost on restart | Low | Acceptable for assignment; document in `run.md` |

---

## 10. Recommended Implementation Order

Each phase delivers a testable vertical slice before the next begins.

| Phase | Deliverables |
|---|---|
| **1. Infrastructure** | Replace `schema.sql`; add Security + JWT deps to `pom.xml`; `SecurityConfig` (permit-all temporarily); `GlobalExceptionHandler`; `JwtTokenProvider` |
| **2. User & Auth** | `User` entity + `UserRepository`; `UserService` + `UserController`; `AuthController` + `AuthService`; `JwtAuthenticationFilter`; BCrypt; token deny-list |
| **3. Project** | `Project` entity; CRUD + soft delete; `ProjectController` |
| **4. Ticket Core** | `Ticket` entity + enums; forward-only status guard; DONE immutability; `@Version`; CRUD + soft delete |
| **5. Comments & Mentions** | `Comment` + `Mention` entities; `MentionParser`; comment CRUD; mention re-evaluation on update |
| **6. Audit Log** | `AuditLog` entity; `AuditLogService`; wire `auditLogService.log()` into every CUD path; `AuditLogController` |
| **7. Ticket Dependencies** | `TicketDependency`; same-project validation; blocks-DONE guard |
| **8. Attachments** | `Attachment`; `FileStorageService`; MIME + size validation |
| **9. CSV Export/Import** | `CsvImportExportService` using Apache Commons CSV (already in pom.xml); partial-failure result |
| **10. Auto-Assignment** | Workload query; tie-break by `created_at`; audit entry `actor=SYSTEM`; `GET /projects/{id}/workload` |
| **11. Auto-Escalation** | `EscalationScheduler`; `@Scheduled`; `isOverdue` flag; manual-patch reset |
| **12. Tests** | Unit + integration tests per strategy above; fix test `application.yaml` |
| **13. Docs** | `run.md`; `prompts.md`; lock down `SecurityConfig` (remove permit-all) |
