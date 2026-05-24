# IssueFlow — Project Status

_Last updated: 2026-05-24_

---

## Completed Tasks

| Task | Output |
|---|---|
| Read all requirements | README.md, CLAUDE.md, PDF (6 pages) |
| Analyzed DB initialization strategy | Recommended `schema.sql` + `ddl-auto: none` |
| Created full architecture reference | `.ai/architecture.md` (10 sections) |
| Created minimal architecture guide | `.ai/minimal-architecture.md` (6 decisions) |
| Populated `CLAUDE.md` | Project instructions, architecture rules, security/DB/ticket/test rules |

**No production Java code has been written yet.** The project is a pure skeleton.

---

## Pending Tasks

Ordered by the implementation sequence in [architecture.md](architecture.md) §10.

| Phase | Work | Status |
|---|---|---|
| 1 | Replace `schema.sql`; add Security + JWT deps to `pom.xml`; `SecurityConfig`; `GlobalExceptionHandler`; `JwtTokenProvider` | Not started |
| 2 | `User` entity + CRUD; `AuthController`; `JwtAuthenticationFilter`; BCrypt; token deny-list | Not started |
| 3 | `Project` entity; CRUD + soft delete | Not started |
| 4 | `Ticket` entity + enums; status machine; DONE lock; `@Version`; CRUD + soft delete | Not started |
| 5 | `Comment` + `Mention`; `MentionParser`; mention re-evaluation on update | Not started |
| 6 | `AuditLog`; wire `auditLogService.log()` into every CUD path | Not started |
| 7 | `TicketDependency`; same-project guard; blocks-DONE guard | Not started |
| 8 | `Attachment`; `FileStorageService`; MIME + size validation | Not started |
| 9 | `CsvImportExportService`; export + import endpoints | Not started |
| 10 | Auto-assignment; workload query; `GET /projects/{id}/workload` | Not started |
| 11 | `EscalationScheduler`; `isOverdue` flag; manual-patch reset | Not started |
| 12 | Unit tests + integration tests; fix test `application.yaml` | Not started |
| 13 | `run.md`; `prompts.md`; lock down `SecurityConfig` | Not started |

---

## Important Architectural Decisions

Full rationale in [minimal-architecture.md](minimal-architecture.md).

| Decision | Choice | Key reason |
|---|---|---|
| **JWT** | `jjwt` 0.12.x + `ConcurrentHashMap` deny-list | Fewest moving parts; no Redis needed |
| **Database DDL** | `schema.sql` + `ddl-auto: none` | Supports `CHECK`, partial indexes, `CASCADE`; explicit and auditable |
| **DTO mapping** | Manual static factory (`UserResponse.from(entity)`) | No annotation processor; fully debuggable |
| **Audit logging** | Explicit `auditLogService.log()` calls in each service | Can capture USER vs SYSTEM actor; no AOP magic |
| **File storage** | Local filesystem; UUID filename; path in DB | No external dependency; 10 MB limit already in config |
| **Testing** | `@SpringBootTest` + H2 + MockMvc | Security filter chain covered; no Docker required for test run |

Additional constraints recorded in [architecture.md](architecture.md):
- Status transitions are forward-only: `TODO → IN_PROGRESS → IN_REVIEW → DONE`
- `DONE` tickets are immutable (no further PATCH)
- Dependencies must share the same project
- Auto-assignment uses only `DEVELOPER` role users; tie-break = oldest `created_at`
- Escalation is idempotent at `CRITICAL`; manual priority PATCH resets `isOverdue`
- Soft-delete restore endpoints are ADMIN-only

---

## Current Branch Status

```
Branch:   master
Commits:  1 (05538cf — "Initial skeleton project")
Remote:   none tracked
```

**Working tree changes (not committed):**

| File | State | Notes |
|---|---|---|
| `CLAUDE.md` | Modified | Was empty at HEAD; now contains full project instructions |
| `ai/architecture.md` | Deleted | Moved to `.ai/` (was empty at HEAD) |
| `ai/claude-workflow.md` | Deleted | Moved to `.ai/` (was empty at HEAD) |
| `ai/decisions.md` | Deleted | Moved to `.ai/` (was empty at HEAD) |
| `ai/implementation-plan.md` | Deleted | Moved to `.ai/` (was empty at HEAD) |
| `ai/prompts.md` | Deleted | Moved to `.ai/` (was empty at HEAD) |
| `.ai/` (entire dir) | Untracked | Contains all current AI reference files |

**Files in `.ai/` and their status:**

| File | Content |
|---|---|
| `architecture.md` | Complete — 10 sections |
| `minimal-architecture.md` | Complete — 6 decisions |
| `project-status.md` | This file |
| `claude-workflow.md` | Empty placeholder |
| `decisions.md` | Empty placeholder |
| `implementation-plan.md` | Empty placeholder |
| `prompts.md` | Empty placeholder |

---

## Next Recommended Steps

**Immediate (before any code):**

1. Commit the current working-tree state — `CLAUDE.md` is populated and `.ai/` contains the architecture documents. This creates a clean checkpoint before implementation begins.
2. Fix the test `application.yaml` bug: remove `spring.sql.init.platform: mssql`.

**Phase 1 — Infrastructure (start here):**

3. Add to `pom.xml`: `spring-boot-starter-security`, `jjwt-api`, `jjwt-impl`, `jjwt-jackson`.
4. Replace `src/main/resources/schema.sql` with the full domain schema from [architecture.md](architecture.md) §4.
5. Replace `src/main/resources/data.sql` with seed data for local development (at minimum one ADMIN user with a BCrypt-hashed password).
6. Set `spring.jpa.hibernate.ddl-auto: none` in the main `application.yaml`.
7. Create `GlobalExceptionHandler` and the three exception classes (`ResourceNotFoundException`, `BusinessRuleException`, `ConflictException`).
8. Create `JwtTokenProvider` and `SecurityConfig` (all endpoints permit-all temporarily so other phases can be tested without auth).

**Then proceed through phases 2–13 in order** — each phase's output is a prerequisite for the next.
