# Architecture Overview — University Library Management System

## 1. System Context & Deployment Topology

```
┌───────────────────────────┐         HTTPS (Supabase Auth)        ┌──────────────────────────┐
│   Next.js Frontend        │ ───────────────────────────────────► │     Supabase Auth        │
│   (Vercel)                │ ◄─────────────────────────────────── │   (JWT Access Tokens)    │
│   App Router + TS + TW    │                                      └──────────────────────────┘
└─────────────┬─────────────┘
              │
              │ HTTPS REST + Authorization: Bearer <Supabase JWT>
              ▼
┌───────────────────────────┐         JDBC / TLS (SSL)             ┌──────────────────────────┐
│   Spring Boot Backend     │ ───────────────────────────────────► │   Supabase PostgreSQL    │
│   (Render)                │                                      │   (App Tables + Auth)    │
│   Java 21 / Boot 4.2.0    │                                      └──────────────────────────┘
└───────────────────────────┘
```

### Key Architectural Boundaries
1. **Frontend (`frontend/`)**: Next.js App Router + TypeScript + Tailwind CSS. Uses `@supabase/supabase-js` strictly for authentication (sign-up, sign-in, session refresh, sign-out). All library business operations go exclusively to the Spring Boot REST API with the Supabase access token in `Authorization: Bearer <token>`.
2. **Backend (`backend/`)**: Java 21 + Spring Boot `4.2.0` + Spring Security + Spring Data JPA. Verifies incoming Supabase JWTs cryptographically, loads the user's `Profile` (linked via `profiles.id = auth.users.id`) to resolve the authoritative `role` (`ADMIN`, `LIBRARIAN`, `STUDENT`), and enforces RBAC and business invariants.
3. **Database (Supabase PostgreSQL)**: Hosts `auth.users` (managed by Supabase Auth) and application tables (`profiles`, `categories`, `books`, `book_requests`, `loans`, `notifications`, `system_settings`, `audit_logs`). Direct browser access to protected library tables is disallowed.

---

## 2. Current Workspace Baseline (Discovered in Step 01)
- **Root**: `/Users/macbookairm2/Documents/Library-management`
- **`backend/`**: Generated Spring Boot `4.2.0` Maven project (`com.example:library-management`, `java.version=21`), currently containing:
  - `pom.xml` (JPA, Security, Validation, WebMVC, PostgreSQL, Lombok, DevTools, and corresponding test starters)
  - `src/main/java/com/example/library_management/LibraryManagementApplication.java`
  - `src/main/resources/application.properties`
  - `src/test/java/com/example/library_management/LibraryManagementApplicationTests.java`
  - `mvnw` / `mvnw.cmd` (Note: `.mvn/wrapper/maven-wrapper.properties` is currently missing; global `mvn` is available at `/opt/homebrew/bin/mvn`).
- **`frontend/`**: Empty directory (`frontend/`), ready to be scaffolded with Next.js in Step 03.

---

## 3. Backend Layered Architecture (`com.example.library_management`)

| Layer | Package (Planned) | Responsibility |
| :--- | :--- | :--- |
| **Config & Security** | `config`, `security` | CORS, UTC clock/Jackson config, Supabase JWT verification filter/decoder, `Profile`-backed `UserDetails` / authorities mapping, rate-limiting/security headers. |
| **API / Controllers** | `controller` | REST endpoints (`/api/v1/**`), request DTO validation (`@Valid`), HTTP status mapping, `@PreAuthorize` role guards. |
| **DTOs & Mappers** | `dto` | Request/response records/classes; strict separation from JPA entities so internal fields/roles cannot be mass-assigned. |
| **Domain & Policies** | `domain`, `policy` | OOP domain abstractions (`BaseEntity`, `BorrowableItem`, `BorrowingPolicy`, `NotificationChannel`, etc.) encapsulating invariants and polymorphic behavior. |
| **Services** | `service` | Transactional business logic: atomic book issue, idempotent return confirmation, overdue computation, audit logging, notification dispatch. |
| **Repositories** | `repository` | Spring Data JPA repositories with parameterized queries and pessimistic locking (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) for stock allocation. |
| **Exceptions** | `exception` | Domain exceptions (`InsufficientStockException`, `LoanLimitExceededException`, `UnauthorizedActionException`, etc.) + `@RestControllerAdvice` global handler. |

---

## 4. API Domain Map (`/api/v1`)

| Domain | Base Path | Key Endpoints | Primary Roles |
| :--- | :--- | :--- | :--- |
| **Health** | `/api/v1/health` | `GET /` | Public |
| **Profile / Me** | `/api/v1/me` | `GET /`, `PATCH /` | `ADMIN`, `LIBRARIAN`, `STUDENT` |
| **Admin Users** | `/api/v1/admin/users` | `GET /`, `GET /{id}`, `PATCH /{id}/role`, `PATCH /{id}/status` | `ADMIN` |
| **Categories** | `/api/v1/categories` | `GET /`, `POST /`, `PUT /{id}`, `DELETE /{id}` | Read: All auth; Write: `ADMIN`, `LIBRARIAN` |
| **Books** | `/api/v1/books` | `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/archive` | Read: All auth; Write: `ADMIN`, `LIBRARIAN` |
| **Book Requests** | `/api/v1/requests` | `POST /`, `GET /my`, `DELETE /{id}`, `GET /`, `POST /{id}/approve`, `POST /{id}/reject` | Student: create/my/cancel; Staff: list/approve/reject |
| **Loans & Returns** | `/api/v1/loans` | `POST /issue`, `GET /my`, `GET /`, `GET /overdue`, `POST /{id}/return-request`, `POST /{id}/confirm-return` | Student: my/return-request; Staff: issue/all/overdue/confirm-return |
| **Notifications** | `/api/v1/notifications` | `GET /`, `PATCH /{id}/read`, `PATCH /read-all` | `ADMIN`, `LIBRARIAN`, `STUDENT` (own only) |
| **System Settings** | `/api/v1/settings` | `GET /`, `PUT /` | Read: `ADMIN`, `LIBRARIAN`; Write: `ADMIN` |
| **Reports** | `/api/v1/reports` | `GET /summary`, `GET /overdue` | `ADMIN`, `LIBRARIAN` |
| **Audit Logs** | `/api/v1/audit-logs` | `GET /` | `ADMIN` |

---

## 5. Core State Machines

### Book Request Lifecycle
`PENDING` → `APPROVED` (transitions into an issued `Loan`) | `REJECTED` | `CANCELLED` (by student while `PENDING`).

### Loan Lifecycle
`ISSUED` → `RETURN_REQUESTED` (student initiates return) → `RETURNED` (librarian confirms physical receipt; stock restored once).
*Overdue* is computed dynamically: `status != RETURNED && nowUtc.isAfter(dueAtUtc)` (and/or `todayUtc.isAfter(dueDate)`).

---

## 6. Environment Variables (Names Only)

### Backend (Render / Local `.env`)
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SUPABASE_URL`
- `SUPABASE_JWT_ISSUER`
- `SUPABASE_JWT_AUDIENCE`
- `SUPABASE_JWT_SECRET` (or `SUPABASE_JWKS_URI` depending on Supabase signing algorithm)
- `APP_CORS_ALLOWED_ORIGINS`

### Frontend (Vercel / Local `.env.local`)
- `NEXT_PUBLIC_SUPABASE_URL`
- `NEXT_PUBLIC_SUPABASE_ANON_KEY`
- `NEXT_PUBLIC_API_BASE_URL`
