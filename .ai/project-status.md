# IssueFlow — Project Status

_Last updated: 2026-05-25_

---

## Overall Status: COMPLETE

All planned phases have been implemented, tested, and verified.

---

## Completed Phases

| Phase | Description | Status |
|---|---|---|
| 1 | Infrastructure (BaseEntity, exceptions, enums) | Done |
| 2 | Authentication (JWT login/logout/me, token revocation) | Done |
| 3 | User Management (CRUD) | Done |
| 4 | Project Management (CRUD + soft delete) | Done |
| 5 | Ticket Management (CRUD + status machine + soft delete) | Done |
| 6 | Comment Management (CRUD + optimistic locking) | Done |
| 7 | Mentions (@username detection + retrieval) | Done |
| 8 | Ticket Dependencies (blocker guard) | Done |
| 9 | Attachments (upload/list/delete + validation) | Done |
| 10 | CSV Import / Export (partial failure handling) | Done |
| 11 | Unit Tests (JUnit 5 + Mockito) | Done |
| 12 | Documentation (README.md, run.md) | Done |
| 13 | Environment configuration (.env + spring-dotenv) | Done |

---

## Implemented Files

```
src/main/java/com/att/tdp/issueflow/
├── IssueFlowApplication.java
├── common/
│   └── BaseEntity.java                      ✓
├── config/
│   ├── JpaConfig.java                       ✓
│   └── SecurityConfig.java                  ✓
├── exception/
│   ├── ResourceNotFoundException.java       ✓
│   ├── BusinessRuleException.java           ✓
│   ├── ConflictException.java               ✓
│   ├── UnauthorizedException.java           ✓
│   ├── ErrorResponse.java                   ✓
│   └── GlobalExceptionHandler.java          ✓
├── security/
│   ├── UserPrincipal.java                   ✓
│   ├── UserDetailsServiceImpl.java          ✓
│   ├── JwtService.java                      ✓
│   ├── JwtAuthenticationFilter.java         ✓
│   ├── AuthEntryPoint.java                  ✓
│   └── AuthAccessDeniedHandler.java         ✓
├── auth/
│   ├── AuthController.java                  ✓
│   ├── AuthService.java                     ✓
│   ├── RevokedToken.java                    ✓
│   ├── RevokedTokenRepository.java          ✓
│   └── dto/
│       ├── LoginRequest.java                ✓
│       ├── LoginResponse.java               ✓
│       └── MeResponse.java                  ✓
├── user/
│   ├── User.java                            ✓
│   ├── UserRole.java                        ✓
│   ├── UserRepository.java                  ✓
│   ├── UserService.java                     ✓
│   ├── UserController.java                  ✓
│   └── dto/
│       ├── CreateUserRequest.java           ✓
│       ├── UpdateUserRequest.java           ✓
│       ├── UserResponse.java                ✓
│       └── UserSummary.java                 ✓
├── project/
│   ├── Project.java                         ✓
│   ├── ProjectRepository.java               ✓
│   ├── ProjectService.java                  ✓
│   ├── ProjectController.java               ✓
│   └── dto/
│       ├── CreateProjectRequest.java        ✓
│       ├── UpdateProjectRequest.java        ✓
│       └── ProjectResponse.java             ✓
├── ticket/
│   ├── Ticket.java                          ✓
│   ├── TicketStatus.java                    ✓
│   ├── TicketPriority.java                  ✓
│   ├── TicketType.java                      ✓
│   ├── TicketRepository.java                ✓
│   ├── TicketService.java                   ✓
│   ├── TicketController.java                ✓
│   ├── TicketCsvService.java                ✓
│   └── dto/
│       ├── CreateTicketRequest.java         ✓
│       ├── UpdateTicketRequest.java         ✓
│       ├── UpdateTicketStatusRequest.java   ✓
│       ├── TicketResponse.java              ✓
│       ├── ImportSummaryResponse.java       ✓
│       └── WorkloadEntry.java               ✓
├── comment/
│   ├── Comment.java                         ✓
│   ├── CommentRepository.java               ✓
│   ├── CommentService.java                  ✓
│   ├── CommentController.java               ✓
│   └── dto/
│       ├── CreateCommentRequest.java        ✓
│       ├── UpdateCommentRequest.java        ✓
│       └── CommentResponse.java             ✓
├── mention/
│   ├── Mention.java                         ✓
│   ├── MentionRepository.java               ✓
│   └── MentionService.java                  ✓
├── dependency/
│   ├── TicketDependency.java                ✓
│   ├── TicketDependencyRepository.java      ✓
│   ├── TicketDependencyService.java         ✓
│   ├── TicketDependencyController.java      ✓
│   └── dto/
│       ├── AddDependencyRequest.java        ✓
│       └── DependencyResponse.java          ✓
├── attachment/
│   ├── Attachment.java                      ✓
│   ├── AttachmentRepository.java            ✓
│   ├── AttachmentService.java               ✓
│   ├── AttachmentController.java            ✓
│   └── dto/
│       └── AttachmentResponse.java          ✓
└── audit/
    ├── AuditLog.java                        ✓
    ├── AuditLogRepository.java              ✓
    └── AuditLogService.java                 ✓

src/test/java/com/att/tdp/issueflow/
├── IssueFlowApplicationTests.java           ✓
└── ticket/
    └── TicketServiceTest.java               ✓ (15 unit tests)
```

---

## Test Results

```
Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Test Class | Tests | Coverage |
|---|---|---|
| `IssueFlowApplicationTests` | 1 | Full Spring context loads successfully |
| `TicketServiceTest` | 15 | Valid transitions, backward transitions, DONE immutability, blocker guard |

---

## Verified via Postman

### Authentication
- Login → receive JWT
- Access protected endpoint with token → 200
- Access without token → 401
- Logout → 204; reuse token → 401 (revoked)

### User Management
- Create, Get, Update, Delete, List users

### Project Management
- Create, Get, Update, Delete (soft), List projects

### Ticket Management
- Create, Get, Update, Delete (soft), List tickets by project
- Status transitions enforced (`TODO → IN_PROGRESS → IN_REVIEW → DONE`)
- Backward transitions rejected (400)
- DONE ticket modification rejected (400)
- Optimistic locking conflict rejected (409)

### Comment Management
- Create, Get, Update, Delete comments
- Optimistic locking validated

### Ticket Dependencies
- Add, List, Remove dependencies
- Same-project restriction enforced
- Duplicate prevention enforced
- Self-dependency prevention enforced
- DONE transition blocked while unresolved blockers exist

### Mentions
- `@username` detected on comment create and update
- Mentions retrievable per user via `GET /users/{id}/mentions`

### Attachments
- Upload PNG, JPEG, PDF, TXT
- Unsupported file types rejected
- Oversized files rejected (> 10 MB)
- List and delete attachments

### CSV Import / Export
- Export project tickets to CSV
- Import tickets from CSV with partial failure handling

---

## Architectural Decisions

| Decision | Choice | Rationale |
|---|---|---|
| **Database DDL** | `ddl-auto: update` | Simpler for assignment; no DDL file to maintain |
| **JWT** | `jjwt 0.12.6` + DB revocation table | No Redis dependency; persistent across restarts |
| **DTO mapping** | Manual static factory (`Response.from(entity)`) | No annotation processor; fully debuggable |
| **File storage** | Local filesystem; UUID filename; path in DB | No external dependency; 10 MB limit configured |
| **Secrets** | `.env` + `spring-dotenv`; `.env` in `.gitignore` | Secret never committed to Git |
| **Testing** | Unit tests with Mockito; H2 for context test | No Docker required to run tests |

---

## Key Business Rules (enforced in service layer)

- Status transitions: forward-only `TODO → IN_PROGRESS → IN_REVIEW → DONE`
- `DONE` tickets are immutable — all update attempts rejected
- A ticket cannot move to `DONE` if it has unresolved blockers
- `@username` mentions detected case-insensitively on every comment save/update
- Attachments validated for MIME type and file size
- Passwords hashed with BCrypt
- JWT tokens revoked via `jti` stored in `revoked_tokens` table
