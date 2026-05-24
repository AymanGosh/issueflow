# IssueFlow — Project Status

_Last updated: 2026-05-24_

---

## Completed Work

### Documentation & Architecture
| Task | Output |
|---|---|
| Full requirements analysis | README.md, CLAUDE.md, PDF (6 pages) all read |
| Architecture reference | `.ai/architecture.md` — 10 sections (domain model, schema, security, packages, concurrency, testing, risks, implementation order) |
| Minimal architecture guide | `.ai/minimal-architecture.md` — 6 prescriptive decisions with rationale |
| `CLAUDE.md` populated | Architecture rules, development rules, security rules, DB rules, ticket rules, test requirements |

### Configuration
| File | Change |
|---|---|
| `src/main/resources/application.yaml` | `sql.init.mode: never` — stops placeholder `schema.sql` from running |
| `src/test/resources/application.yaml` | `sql.init.mode: never` — replaces the silent `platform: mssql` bug |

### Phase 1 — Infrastructure
| File | Purpose |
|---|---|
| `common/BaseEntity.java` | `@MappedSuperclass` with `@CreatedDate` / `@LastModifiedDate` (`Instant`) |
| `config/JpaConfig.java` | `@EnableJpaAuditing` — required for `BaseEntity` timestamps to populate |
| `exception/ResourceNotFoundException.java` | 404; two constructors: message and `(resource, id)` |
| `exception/BusinessRuleException.java` | 400; status machine, DONE immutability, dependency blocks |
| `exception/ConflictException.java` | 409; optimistic lock collisions |
| `exception/ErrorResponse.java` | Response DTO; `@JsonInclude(NON_NULL)`; static factories `of()` / `withDetails()` |
| `exception/GlobalExceptionHandler.java` | `@RestControllerAdvice`; handles 400 / 404 / 409 / 422 / 500 |

### Domain Enums
| File | Values | Notes |
|---|---|---|
| `user/UserRole.java` | `ADMIN`, `DEVELOPER` | |
| `ticket/TicketStatus.java` | `TODO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE` | `canTransitionTo()` uses ordinal for forward-only guard |
| `ticket/TicketPriority.java` | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` | `isBelowCritical()` + `escalate()` for scheduler |
| `ticket/TicketType.java` | `BUG`, `FEATURE`, `TECHNICAL` | |

---

## Architectural Decisions

| Decision | Choice | Rationale |
|---|---|---|
| **Database DDL** | `ddl-auto: update` (JPA-managed) | Simpler for assignment; no DDL file to maintain; all business rules enforced in service code anyway |
| **JWT** | `jjwt` 0.12.x + `ConcurrentHashMap` deny-list | Fewest moving parts; no Redis; 3 classes total |
| **DTO mapping** | Manual static factory — `UserResponse.from(entity)` | No annotation processor; fully debuggable; domain is small (8 entities) |
| **Audit logging** | Explicit `auditLogService.log()` in each service method | Captures USER vs SYSTEM actor; no AOP magic; easily testable |
| **File storage** | Local filesystem; UUID filename; path stored in DB | No external dependency; 10 MB limit already configured |
| **Testing** | `@SpringBootTest` + H2 + MockMvc | Full security filter chain covered; no Docker required during `mvn test` |

**Key business constraints (enforced in code, not DB):**
- Status transitions: forward-only `TODO → IN_PROGRESS → IN_REVIEW → DONE`
- `DONE` tickets are immutable — no PATCH allowed
- Dependencies must belong to the same project
- A ticket cannot move to `DONE` if it has unresolved blockers
- Auto-assignment: least-loaded `DEVELOPER` by non-DONE ticket count; tie-break = oldest `created_at`
- Escalation: idempotent at `CRITICAL`; manual priority PATCH resets `isOverdue`
- Soft-delete restore: ADMIN only

---

## Implemented Files

```
src/main/java/com/att/tdp/issueflow/
├── IssueFlowApplication.java          (skeleton — unchanged)
├── common/
│   └── BaseEntity.java                ✓
├── config/
│   └── JpaConfig.java                 ✓
├── exception/
│   ├── ResourceNotFoundException.java ✓
│   ├── BusinessRuleException.java     ✓
│   ├── ConflictException.java         ✓
│   ├── ErrorResponse.java             ✓
│   └── GlobalExceptionHandler.java    ✓
├── user/
│   └── UserRole.java                  ✓ (enum only)
└── ticket/
    ├── TicketStatus.java              ✓ (enum only)
    ├── TicketPriority.java            ✓ (enum only)
    └── TicketType.java                ✓ (enum only)
```

**Not yet created** (all other packages from `architecture.md` §6):
`auth/`, `project/`, `comment/`, `mention/`, `dependency/`, `attachment/`, `audit/`, `scheduler/`, `security/`

---

## Pending Tasks

| Phase | Work | Status |
|---|---|---|
| **2 — Dependencies** | Add `spring-boot-starter-security` + `jjwt-api/impl/jackson` to `pom.xml` | Not started |
| **2 — User & Auth** | `User` entity; `UserRepository`; `UserService`; `UserController`; `AuthController`; `AuthService`; `JwtTokenProvider`; `JwtAuthenticationFilter`; `TokenDenyList`; `UserDetailsServiceImpl`; `SecurityConfig` | Not started |
| **3 — Project** | `Project` entity; CRUD + soft delete; `ProjectController` | Not started |
| **4 — Ticket Core** | `Ticket` entity; status machine (uses `TicketStatus.canTransitionTo()`); DONE lock; `@Version`; CRUD + soft delete | Not started |
| **5 — Comments & Mentions** | `Comment` entity (`@Version`); `Mention` entity; `MentionParser`; comment CRUD; mention re-evaluation on update | Not started |
| **6 — Audit Log** | `AuditLog` entity; `AuditLogService`; wire into every CUD path; `AuditLogController` | Not started |
| **7 — Dependencies** | `TicketDependency` entity; same-project guard; blocks-DONE guard | Not started |
| **8 — Attachments** | `Attachment` entity; `FileStorageService`; MIME + size validation | Not started |
| **9 — CSV** | `CsvImportExportService`; export + import endpoints; partial-failure result | Not started |
| **10 — Auto-Assignment** | Workload query; tie-break by `created_at`; audit entry `actor=SYSTEM`; `GET /projects/{id}/workload` | Not started |
| **11 — Auto-Escalation** | `EscalationScheduler`; `@Scheduled`; `isOverdue` flag; manual-patch reset | Not started |
| **12 — Tests** | Unit tests (service logic, `MentionParser`, `EscalationScheduler`); integration tests (MockMvc + H2) | Not started |
| **13 — Docs** | `run.md`; `prompts.md`; lock down `SecurityConfig` (remove permit-all) | Not started |

---

## Next Recommended Steps

**1. Add missing dependencies to `pom.xml`** (required before any auth code):
```xml
spring-boot-starter-security
jjwt-api:0.12.6
jjwt-impl:0.12.6 (runtime)
jjwt-jackson:0.12.6 (runtime)
```

**2. Implement `User` entity and auth layer** (Phase 2 — everything else depends on auth):
- `User.java` — `@Entity`, extends `BaseEntity`, fields: `username`, `email`, `fullName`, `role` (`@Enumerated(STRING)`), `passwordHash`
- `UserRepository.java` — `findByUsername()`, `findByEmail()`
- `SecurityConfig.java` — permit-all temporarily; add `JwtAuthenticationFilter` once ready
- `JwtTokenProvider.java` — generate / validate / parse; HS256; `jti` claim for deny-list
- `JwtAuthenticationFilter.java` — `OncePerRequestFilter`
- `TokenDenyList.java` — `ConcurrentHashMap<String, Instant>` with lazy expiry purge
- `AuthController.java` — `POST /auth/login`, `POST /auth/logout`, `GET /auth/me`
- `UserController.java` — `GET/POST/PATCH/DELETE /users`

**3. Then Project → Ticket → Comments in order** — each builds on the previous layer.








## Completed

- Infrastructure
- User CRUD
- Project CRUD
- Ticket CRUD
- Comment CRUD
- Ticket Dependencies

## Verified via Postman

### User Management
- Create User
- Get User
- Update User
- Delete User
- List Users

### Project Management
- Create Project
- Get Project
- Update Project
- Delete Project
- List Projects

### Ticket Management
- Create Ticket
- Get Ticket
- Update Ticket
- Delete Ticket
- List Tickets By Project

Validated:
- Status transitions
- DONE protection
- Optimistic locking

### Comment Management
- Create Comment
- Get Comments
- Update Comment
- Delete Comment

Validated:
- Optimistic locking

### Ticket Dependencies
- Add Dependency
- List Dependencies
- Remove Dependency

Validated:
- Same-project restriction
- Duplicate prevention
- Self-dependency prevention
- Block DONE transition until blockers resolved



## Completed

- Infrastructure
- User Management
- Project Management
- Ticket Management
- Comment Management
- Ticket Dependencies
- Comment Mentions
- Attachment Management

## Verified

### Attachments
- Upload PNG
- Upload JPEG
- Upload PDF
- Upload TXT
- Reject unsupported file types
- Reject oversized files
- List ticket attachments
- Delete attachment