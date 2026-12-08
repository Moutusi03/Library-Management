# Architecture Decision Records (ADRs) & Risk Register

## ADR-001: Keep Spring Boot `4.2.0` and Package `com.example.library_management`
- **Context**: `backend/pom.xml` was generated with Spring Boot `4.2.0`, Java `21`, and package `com.example.library_management`.
- **Decision**: Preserve the existing starter coordinates and package `com.example.library_management` unless a later step explicitly requires renaming, avoiding unnecessary churn.
- **Validation**: Aligns with `MASTER_INSTRUCTIONS.md` ("Inspect the actual files and build before modifying. If a package rename is needed, do it consistently and safely.").

## ADR-002: Backend-Authoritative RBAC via `profiles` Table
- **Context**: Supabase Auth issues JWTs containing user identity (`sub` UUID) and potentially user/app metadata.
- **Decision**: Spring Security verifies the Supabase JWT cryptographically, then resolves the user's `Profile` (`profiles.id = sub`) from PostgreSQL to obtain `role` (`ADMIN`, `LIBRARIAN`, `STUDENT`) and `active` status. Client-supplied roles or JWT `user_metadata` roles are never trusted.
- **Validation**: Satisfies `MASTER_INSTRUCTIONS.md` security rules ("Never trust a role supplied by the client", "Do not make the Supabase auth UUID inheritance hierarchy the source of truth for roles").

## ADR-003: All Business Operations Routed Through Spring Boot REST API
- **Context**: Supabase exposes PostgREST on PostgreSQL tables by default.
- **Decision**: The Next.js frontend uses Supabase Auth only for sign-up/sign-in/session management. All catalog, request, loan, return, settings, notification, and report operations call Spring Boot `/api/v1/**` with a Bearer JWT. Supabase RLS / table privileges should block direct anon/authenticated browser access to protected library tables.
- **Validation**: Enforces centralized business invariants (loan limits, atomic stock allocation, audit logging) in Java.

## ADR-004: Atomic Stock Allocation & Idempotent Return Confirmation
- **Context**: Concurrent librarian approvals/issues could oversell `availableCopies`; double-clicking return confirmation could double-increment stock.
- **Decision**:
  - **Issue**: Execute inside `@Transactional`, acquire a pessimistic write lock (`PESSIMISTIC_WRITE`) on the `Book` row (or atomic conditional update), verify `availableCopies > 0` and student active loan count `< maxActiveLoans`, then decrement `availableCopies` and increment `borrowedCopies`.
  - **Return**: Execute inside `@Transactional`, verify loan is in `ISSUED` or `RETURN_REQUESTED` (not already `RETURNED`), transition to `RETURNED`, and restore `availableCopies` / decrement `borrowedCopies` exactly once.
- **Validation**: Directly enforces concurrency and stock consistency rules.

## ADR-005: Dynamic Overdue Calculation & UTC Storage
- **Context**: Overdue status changes with time even without user writes.
- **Decision**: Store all timestamps in UTC (`Instant` / `OffsetDateTime` mapped to `TIMESTAMPTZ`). Compute `isOverdue` dynamically from `dueAt` vs `Clock.systemUTC().instant()` in domain/service logic.
- **Validation**: Prevents stale manual overdue flags and timezone drift between Render, Supabase, and Vercel.

## ADR-006: Archive-Instead-of-Delete for Books with History
- **Context**: Deleting a book referenced by past or active loans breaks audit/borrowing history.
- **Decision**: Books with any `loans` or `book_requests` history cannot be hard-deleted; they are soft-archived (`archived = true`) and hidden from active borrowing while remaining visible in historical loan records.
- **Validation**: Preserves borrowing history and foreign-key integrity.

## ADR-007: OOP Design Separated from Auth Hierarchy
- **Context**: Lab viva requires demonstrating Encapsulation, Inheritance, Abstraction, and Polymorphism without distorting JPA/Supabase auth mapping.
- **Decision**: Keep `Profile` flat with a `Role` enum (`ADMIN`, `LIBRARIAN`, `STUDENT`) for authorization, and demonstrate the 4 OOP pillars in clean domain/policy/notification classes (see `docs/OOP-MAPPING.md`).
- **Validation**: Meets both clean architecture and academic OOP requirements.

---

## Risks & Assumptions

| ID | Risk / Finding | Impact | Mitigation / Action |
| :--- | :--- | :--- | :--- |
| **R-01** | `backend/.mvn/wrapper/maven-wrapper.properties` is missing (`./mvnw` fails). | Render / CI builds using `./mvnw` will fail unless fixed. | Restore Maven Wrapper (`mvn wrapper:wrapper`) in Step 02 or configure Render build command to use `mvn`. |
| **R-02** | Local machine runs Java `26.0.2.1` while `pom.xml` targets Java `21`. | Potential compiler/Lombok compatibility quirks if toolchain differs from Render's Java 21 runtime. | Verify `mvn test-compile` / `mvn test` in Step 02 with Java 21 target (`<java.version>21</java.version>`). |
| **R-03** | Spring Boot `4.2.0` uses newer starter names (`spring-boot-starter-webmvc`) and Spring Security 7.x APIs. | Older Spring Boot 3.x snippets (e.g., `spring-boot-starter-web`, deprecated security methods) may not compile. | Inspect actual Spring Boot 4.2.0 APIs when adding `oauth2-resource-server` / security config in Step 02 & Step 06. |
| **R-04** | Supabase JWT signing algorithm (HS256 legacy secret vs RS256/ES256 JWKS). | Incorrect JWT verification config will reject valid tokens. | Inspect project's Supabase JWT configuration in Step 06 and support standard Spring Security `JwtDecoder` configuration. |
| **R-05** | `frontend/` is currently empty. | No frontend build/lint checks can run yet. | Scaffold Next.js App Router + TypeScript + Tailwind in Step 03. |

### Key Assumptions
- The user has (or will create) a Supabase project with PostgreSQL and Email/Password Auth enabled.
- Fine/payment processing is excluded from Release 1; overdue tracking and notifications are included.
- Initial `ADMIN` account bootstrapping will be handled via SQL seed or controlled registration + role promotion script in Phase 02.
