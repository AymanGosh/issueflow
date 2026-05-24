# IssueFlow — Minimal Implementation Architecture

> Guiding principle: choose the option that a senior engineer would accept in a code review,
> requires the fewest moving parts, and can be debugged without IDE magic.

---

## 1. JWT Strategy

### Decision: `jjwt` 0.12.x + in-memory deny-list

**Use:**
- `io.jsonwebtoken:jjwt-api/impl/jackson` 0.12.x — the de-facto standard for Spring Boot JWT.
- Three classes total: `JwtTokenProvider`, `JwtAuthenticationFilter` (extends `OncePerRequestFilter`),
  `TokenDenyList`.
- Sign with HS256 using a configurable secret key from `application.yaml`
  (`app.jwt.secret`, `app.jwt.expiration-ms`).

**Token deny-list (logout):**
- `ConcurrentHashMap<String, Instant>` keyed on the JWT ID (`jti` claim).
- On `POST /auth/logout`, add the token's `jti` + its expiry instant to the map.
- On every request, `JwtAuthenticationFilter` rejects tokens whose `jti` is in the map.
- Purge expired entries lazily on each lookup — one `removeIf` call, no scheduler needed.

**Why not alternatives:**
| Option | Problem |
|---|---|
| Spring OAuth2 Resource Server | Needs public/private key infrastructure; far more config than needed |
| Nimbus JOSE | Low-level; more boilerplate than jjwt |
| Spring Session + session cookie | Stateful; contradicts the JWT requirement |
| Redis deny-list | Extra infrastructure; overkill for single-process assignment |

**Security config wiring:**
- One `SecurityFilterChain` bean in `SecurityConfig`.
- `.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)`.
- Only `POST /auth/login` is `permitAll()`; everything else requires authentication.
- ADMIN-only endpoints (`/tickets/deleted`, `/projects/deleted`, `*/restore`) use
  `.hasRole("ADMIN")`.

---

## 2. Database Strategy

### Decision: `schema.sql` + `ddl-auto: none` (prod), `ddl-auto: create-drop` (test)

**Main profile (PostgreSQL via Docker):**
- `spring.jpa.hibernate.ddl-auto: none` — Hibernate does not touch the schema.
- `spring.sql.init.mode: always` — Spring runs `schema.sql` on startup.
- `schema.sql` is the single source of truth for all DDL.

**Why `schema.sql` over Flyway:**
- The schema is written once from scratch. Flyway's value is versioning incremental changes;
  there are no incremental changes in a take-home assignment.
- No extra dependency or configuration.
- No `src/test/db/migration/` directory or `spring.flyway.enabled=false` test override needed.

**Why `schema.sql` over `ddl-auto: update`:**
- `update` cannot generate `CHECK` constraints, partial indexes, or `ON DELETE CASCADE` rules —
  all of which this schema needs.
- `update` silently diverges between developers / restarts.

**Test profile (H2 in-memory):**
- `spring.jpa.hibernate.ddl-auto: create-drop` — JPA generates tables from entities.
- `spring.sql.init.mode: never` — do not run `schema.sql` (it contains PostgreSQL-specific
  syntax like `BIGSERIAL` that H2 cannot parse even in `MODE=PostgreSQL`).
- Fix the existing bug: remove `spring.sql.init.platform: mssql` from the test config.

**Key design points in `schema.sql`:**
- `BIGSERIAL PRIMARY KEY` for all IDs.
- `CHECK` constraints for enum columns (`status`, `priority`, `type`, `role`).
- `UNIQUE(ticket_id, blocked_by_id)` on `ticket_dependencies`.
- `UNIQUE(comment_id, user_id)` on `mentions`.
- `ON DELETE CASCADE` on `mentions(comment_id)` so deleting a comment removes its mentions.
- Partial indexes: `WHERE deleted = FALSE` on tickets and projects for query performance.
- Index on `tickets(due_date)` filtered to non-DONE tickets for the escalation scheduler.

---

## 3. DTO Mapping Strategy

### Decision: Manual static factory methods — no mapping library

**Pattern:**
```
UserResponse.from(User entity)       // static factory on the response DTO
User entity = request.toEntity()     // method on request DTO (optional, or do in service)
```

**Why manual over alternatives:**
| Option | Problem |
|---|---|
| MapStruct | Adds annotation processor; interface + `@Mapper`; generated code is invisible during debugging |
| ModelMapper | Runtime reflection; surprising behavior on nested objects; `LazyInitializationException` risk |
| Spring's BeanUtils | Works only for flat objects with identical field names; breaks on enum/type conversion |

**Why manual is acceptable here:**
- The domain is small (8 entities, each with ≤10 fields).
- Static factory methods are explicit, fully type-checked, and trivially debuggable.
- No framework magic means no unexpected null fields in responses.
- A senior engineer reading `UserResponse.from(user)` knows exactly what happens.

**Lombok reduces boilerplate:**
- `@Getter`, `@Setter`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor` on entities and DTOs.
- `@Data` on simple request DTOs. Avoid `@Data` on JPA entities (breaks `equals`/`hashCode`).

---

## 4. Audit Logging Strategy

### Decision: Explicit service calls — no AOP, no JPA listeners

**Pattern:**
In each service method that performs a CUD operation, call:
```
auditLogService.log(action, entityType, entityId, actor, performedBy);
```
as the last statement before returning, within the same `@Transactional` boundary.

**Why not AOP (`@Around` advice):**
- AOP intercepts method calls, not business intent — it cannot distinguish a `save()` that
  creates from one that updates without inspecting arguments.
- Harder to test in isolation.
- Cannot capture system-generated actions (AUTO_ASSIGN) cleanly without custom annotations.

**Why not JPA `@EntityListeners` / `@PrePersist`:**
- Lifecycle listeners fire inside the Hibernate session but before the transaction commits —
  they cannot reliably know if the overall business transaction will succeed.
- Cannot capture the `actor` (USER vs SYSTEM) or `performedBy` without thread-local tricks.
- `AUTO_ASSIGN` is not an entity lifecycle event.

**Why explicit calls work here:**
- The domain has a fixed, known set of auditable actions — it will not grow unboundedly.
- The call site documents what is being audited, which is easier to audit in code review.
- `AuditLogService.log()` is a single-line call; the verbosity is low.

**`AuditLogService` implementation:**
- A `@Service` with a direct `AuditLogRepository.save()` call.
- No business logic; no further side effects.
- Annotate with `@Transactional(propagation = REQUIRES_NEW)` so that an audit write failure
  does not roll back the parent business transaction (optional — acceptable to skip for assignment).

---

## 5. File Storage Strategy

### Decision: Local filesystem with path stored in DB

**Flow:**
1. `POST /tickets/{id}/attachments` receives `MultipartFile`.
2. `AttachmentService` validates MIME type and file size (≤10 MB; PNG, JPEG, PDF, text/plain).
3. File is written to a configurable upload directory (`app.storage.upload-dir`, default `./uploads`).
4. Stored filename is `{UUID}.{extension}` to avoid collisions and path-traversal attacks.
5. `Attachment` row is persisted with `filename` (original), `content_type`, `file_size`, `file_path`.
6. Serving files back is out of scope for this assignment — the API only returns metadata.

**Why not DB blobs (`bytea`):**
- PostgreSQL `bytea` columns load the entire file into heap on every query of that table.
- Requires streaming workarounds for large files that add complexity.
- Complicates backup/restore.

**Why not S3/cloud storage:**
- External dependency; requires credentials; does not run offline.
- Massively over-engineered for a homework submission.

**Security note:**
- Always use `UUID` as the on-disk filename, never the original client-supplied filename.
- Never pass the stored `filePath` to shell commands (no `Runtime.exec()`).
- Validate MIME type from the `MultipartFile.getContentType()` header AND inspect magic bytes
  for the four allowed types (optional for assignment, but good practice).

**Configuration:**
```yaml
app:
  storage:
    upload-dir: ./uploads
```
Create the directory on startup in a `@PostConstruct` method in `FileStorageService`.

---

## 6. Testing Strategy

### Decision: `@SpringBootTest` + H2 for integration; plain JUnit 5 for unit logic

**Unit tests (no Spring context):**
- Test service and utility logic with plain JUnit 5 + Mockito.
- Target: `JwtTokenProvider`, `MentionParser`, `TicketService` (status machine, auto-assign),
  `EscalationScheduler` (priority promotion chain).
- No database, no Spring context — fast and deterministic.

**Integration tests (`@SpringBootTest` + H2):**
- Test complete request→response cycles through the real Spring Security filter chain.
- Use `MockMvc` (`@AutoConfigureMockMvc`) to fire HTTP requests.
- H2 is already configured in the test `application.yaml`.
- Wrap each test in `@Transactional` and rollback — no manual cleanup needed.
- Priority test cases:
  - Login → use token → logout → token rejected (401)
  - Ticket status forward-only (400 on backward transition)
  - DONE ticket is immutable (400 on PATCH)
  - Dependency blocks DONE transition (400)
  - Auto-assignment picks least-loaded DEVELOPER
  - @Mention created and re-evaluated on comment update
  - Soft-delete hides record; restore makes it visible
  - Attachment MIME and size rejection (400)
  - CSV import partial failure returns correct counts

**Why not Testcontainers for the primary test suite:**
- Requires Docker running during `mvn test` — adds an environment dependency that can fail CI.
- H2 `MODE=PostgreSQL` covers the domain logic correctly for this schema.
- The schema uses `BIGSERIAL`, `CHECK`, and partial indexes — none of which affect the JPA
  entity behavior that integration tests exercise.
- If a specific PostgreSQL behavior must be validated (e.g., unique index on `ticket_dependencies`),
  add a single `@Testcontainers` test class for that case rather than converting the entire suite.

**Test data:**
- Use `@Sql` annotations or `@BeforeEach` setup methods with `repository.save()` calls.
- Do not rely on `data.sql` for test fixtures — it makes tests order-dependent.

**Coverage target:**
- All happy paths for all 13 endpoint groups.
- All constraint violations that return 400 (status machine, DONE immutability,
  dependency blocker, MIME, size).
- Auth rejection (401) and authorization (403 for non-ADMIN on restricted endpoints).

---

## Summary Table

| Decision | Chosen approach | Rejected alternatives |
|---|---|---|
| JWT | `jjwt` 0.12.x + in-memory `ConcurrentHashMap` deny-list | OAuth2 resource server, Redis, session cookie |
| Database DDL | `schema.sql` + `ddl-auto: none` | Flyway (overkill), `ddl-auto: update` (unsafe constraints) |
| DTO mapping | Manual static factory methods on response DTOs | MapStruct (annotation processor), ModelMapper (reflection magic) |
| Audit logging | Explicit `auditLogService.log()` calls in service methods | AOP (opaque), JPA listeners (no actor context) |
| File storage | Local filesystem, UUID filename, path in DB | DB blobs (memory pressure), S3 (external dependency) |
| Testing | `@SpringBootTest` + H2 + MockMvc | Testcontainers-first (Docker dependency), unit-only (misses security layer) |
