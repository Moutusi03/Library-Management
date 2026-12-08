# Test, Security & Quality Report (Step 18)

## 1. Execution Summary

| Stack | Command | Result | Details |
| :--- | :--- | :--- | :--- |
| **Backend** | `cd backend && ./mvnw clean package -o -Daether.syncContext.named.factory=noop` | `BUILD SUCCESS` (`9.625 s`) | `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0`; produced `backend/target/library-management-0.0.1-SNAPSHOT.jar` |
| **Frontend Lint** | `cd frontend && npm run lint` | Passed (exit `0`) | `0` errors; `1` warning (`@next/next/no-location-assign-relative-destination` on `window.location.href` session-expired fallback in `src/lib/api/client.ts`) |
| **Frontend Build** | `cd frontend && npm run build` | Passed (exit `0`) | TypeScript passed (`876ms`); `28/28` Next.js App Router pages compiled cleanly |

## 2. Backend Test Coverage (`44` Tests)
- `SecurityIntegrationTest` & `SecurityAndErrorRegressionTest`: Unauthenticated (`401`), unprovisioned (`403`), invalid signature / expired / wrong issuer / wrong audience JWTs (`401` JSON), malformed JSON / invalid enum / invalid `?sort=` field (`400` JSON), and strict `ADMIN` vs `LIBRARIAN` vs `STUDENT` role isolation.
- `ProfileAndUserAdminIntegrationTest`: First-login provisioning ignoring client-supplied roles, self-profile update, `ADMIN` role/status management, self-demotion/self-deactivation guards, `LIBRARIAN` student inspection.
- `CatalogIntegrationTest`: Category & Book CRUD, ISBN normalization & uniqueness (`409`), stock adjustment invariants, archive/restore, student active-only visibility, safe deletion guards, search/pagination/sorting.
- `BookRequestIntegrationTest`: Student request creation/cancellation, ownership (`403`), duplicate pending prevention, policy & loan-limit validation, staff approve/reject without premature stock allocation, concurrent duplicate request & approval race tests.
- `LoanIssueIntegrationTest`: Atomic physical issue (`PESSIMISTIC_WRITE` lock order `BookRequest -> Profile -> Book`), 14-day & 3-day due-date calculation, duplicate issue prevention, concurrent last-copy issue test.
- `ReturnWorkflowIntegrationTest`: Return request without premature stock restoration, physical confirmation & stock restoration, return rejection reverting to `ISSUED`, UTC overdue tracking, concurrent return confirmation test.
- `OverdueSettingsNotificationsIntegrationTest`: Dynamic UTC `overdue` & `overdueDays`, `ADMIN`-only settings update affecting borrowing policies, strict notification ownership (`403` for other users including `ADMIN`/`LIBRARIAN`), idempotent overdue notification dispatch (`V3__notification_dedup_index.sql`).
- `CirculationEndToEndIntegrationTest`: Full CORS preflight + `provision -> settings -> catalog -> request -> approve -> issue -> return-request -> confirm-return -> notifications` workflow.
- `DomainInvariantsTest`, `PolymorphicServicesTest`, `LibraryManagementApplicationTests`: OOP encapsulation, inheritance, abstraction, polymorphism, and Spring Boot context startup.

## 3. Security & Quality Audit Findings
- **Authentication & RBAC**: Verified stateless JWT verification, `Profile`-backed authority mapping, and `@PreAuthorize` enforcement across all controllers. Client-supplied `studentId` and `role` values are ignored.
- **SQL Injection & XSS**: Zero native/string-concatenated SQL queries in `backend/src/`; all queries use parameterized JPQL/Spring Data JPA. Zero `dangerouslySetInnerHTML`, `eval()`, or `innerHTML` in `frontend/src/`.
- **Secrets & PII Logging**: Zero secrets in `frontend/src/` or `application*.properties`; `LoggingNotificationSender` and `OverdueNotificationScheduler` log only IDs, types, and counts (no emails, names, passwords, or JWTs).
- **Error Handling Fix**: Hardened `GlobalExceptionHandler` to return `400 Bad Request` JSON responses (instead of `500`) for `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `InvalidDataAccessApiUsageException`, and `MissingServletRequestParameterException`.

## 4. Known Limitations
- Backend integration tests run against H2 in PostgreSQL compatibility mode with HS256 test JWTs; live Supabase Auth (RS256/ES256 JWKS) and live Supabase PostgreSQL RLS/Flyway execution require user-supplied environment variables.
- Dedicated `/api/v1/audit-logs` query/export endpoint is not yet exposed (audit logs are persisted in PostgreSQL `audit_logs`).
