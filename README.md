# University Library Management System

A full-stack, role-based **University Library Management System** built with **Java 21 + Spring Boot 4.2.0**, **Next.js App Router (TypeScript + Tailwind CSS)**, and **Supabase (PostgreSQL + Auth)**.

---

## Architecture Overview

```mermaid
flowchart LR
    Browser["Next.js App Router (Vercel)"] -->|"Sign Up / Sign In / Session"| SupaAuth["Supabase Auth"]
    Browser -->|"REST + Bearer JWT (/api/v1/**)"| API["Spring Boot API (Render)"]
    API -->|"Verify JWT via JWKS"| SupaAuth
    API -->|"JPA + Flyway + Pessimistic Locks"| PG["PostgreSQL (Supabase)"]
```

- **Frontend (`frontend/`)**: Next.js 16 App Router, TypeScript, Tailwind CSS, `@supabase/ssr`. Uses Supabase Auth strictly for authentication/session management and calls Spring Boot `/api/v1/**` with a Bearer JWT for all library operations.
- **Backend (`backend/`)**: Java 21, Spring Boot 4.2.0, Spring Security OAuth2 Resource Server, Spring Data JPA, Flyway, PostgreSQL (H2 in PostgreSQL mode for automated tests).
- **Security**: Backend verifies JWT signatures, issuer, audience, and expiry, resolves authoritative roles (`ADMIN`, `LIBRARIAN`, `STUDENT`) from PostgreSQL `public.profiles`, and enforces `@PreAuthorize` on every endpoint. Supabase RLS blocks direct browser access to protected library tables.

---

## Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 4.2.0, Spring Security, Spring Data JPA, Flyway, Lombok, Maven Wrapper |
| **Frontend** | Next.js 16.5.0 (App Router), React 19, TypeScript 5, Tailwind CSS 4, `@supabase/ssr`, `@supabase/supabase-js` |
| **Database & Auth** | Supabase PostgreSQL, Supabase Auth (JWT / JWKS) |
| **Testing** | JUnit 5, Spring MockMvc, H2 (PostgreSQL mode), ESLint, Next.js TypeScript & Production Build |
| **Deployment** | Render (`backend/Dockerfile`, `render.yaml`) & Vercel (`frontend/vercel.json`) |

---

## Roles & Workflows

### Role & Permission Matrix

| Capability | `ADMIN` | `LIBRARIAN` | `STUDENT` |
| :--- | :---: | :---: | :---: |
| Browse & search active, non-archived catalog | Yes | Yes | Yes |
| Browse/manage archived books, CRUD books & categories, adjust stock | Yes | Yes | No |
| Submit & cancel own borrow requests; request loan return | No | No | Yes |
| View all requests/loans; approve/reject requests; issue books; confirm/reject returns | Yes | Yes | No |
| View overdue loans & dispatch overdue notifications | Yes | Yes | Own overdue only |
| Manage own profile & own in-app notifications | Yes | Yes | Yes |
| Inspect student profiles | Yes | Yes | No |
| Manage all user roles & account activation (`/api/v1/admin/users`) | Yes | No | No |
| Update global loan policy settings (`/api/v1/settings`) | Yes | Read-only | No |

### Complete Circulation Workflow
1. **Borrow Request (`STUDENT`)**: Student searches `/student/catalog`, selects an available book, and submits `POST /api/v1/requests`. Stock is **not** decremented yet.
2. **Approval (`LIBRARIAN` / `ADMIN`)**: Staff reviews `/staff/requests` and calls `POST /api/v1/requests/{id}/approve` (`PENDING -> APPROVED`). Stock is still untouched.
3. **Physical Issue (`LIBRARIAN` / `ADMIN`)**: At `/staff/circulation`, staff calls `POST /api/v1/loans/issue`. Inside a single `@Transactional` boundary with `PESSIMISTIC_WRITE` locks (`BookRequest -> Profile -> Book`), Spring Boot validates eligibility, calls `Book.allocateCopy()`, creates a `BorrowRecord` (`ISSUED`), and computes `dueAt` (default 14 days, or 3 days for `reference-general`).
4. **Return Request (`STUDENT`)**: From `/student/loans`, student submits `POST /api/v1/loans/{id}/return-request` (`ISSUED -> RETURN_REQUESTED`, creating a `PENDING` `ReturnRequest`). Stock is **not** restored yet.
5. **Physical Return Confirmation (`LIBRARIAN` / `ADMIN`)**: After receiving the physical book, staff calls `POST /api/v1/loans/{id}/confirm-return`. Atomically confirms the `ReturnRequest`, marks `BorrowRecord` `RETURNED`, and calls `Book.restoreCopy()`.

---

## OOP Design (Four Pillars)

See [`docs/OOP-MAPPING.md`](docs/OOP-MAPPING.md) for viva explanations and details.

1. **Encapsulation**: `domain.Book` protects `totalCopies`, `availableCopies`, `borrowedCopies`, and `archived` (no public setters) via `allocateCopy()`, `restoreCopy()`, and `adjustTotalCopies(int)`, enforcing `availableCopies + borrowedCopies == totalCopies`. `BorrowRecord`, `BookRequest`, and `SystemSetting` encapsulate state transitions and bounds.
2. **Inheritance**: Two-level `@MappedSuperclass` hierarchy: `domain.BaseCreatedEntity` (`createdAt` UTC) → `domain.BaseAuditEntity` (`updatedAt` UTC), inherited by domain entities without forcing JPA inheritance onto authorization roles.
3. **Abstraction**: `policy.BorrowingPolicy` and `notification.NotificationSender` decouple application services from concrete rule and delivery implementations.
4. **Polymorphism**: `policy.BorrowingPolicyResolver` selects `StandardBorrowingPolicy` or `ReferenceBookBorrowingPolicy` at runtime; `notification.NotificationDispatcher` invokes `InAppNotificationSender` and `LoggingNotificationSender` uniformly.

---

## Database Schema & Migrations

Flyway migrations in `backend/src/main/resources/db/migration/`:
- `V1__init_schema.sql`: Tables `profiles`, `categories`, `books`, `book_requests`, `borrow_records`, `return_requests`, `notifications`, `audit_logs`, `system_settings`, stock/status check constraints, partial unique indexes (`uq_book_requests_pending_student_book`, `uq_return_requests_pending_borrow`), `borrow_records.request_id` unique constraint, and RLS enabled on all tables.
- `V2__seed_data.sql`: Safe non-secret defaults (`system_settings` singleton `id=1`, `default_loan_days=14`, `max_active_loans_per_student=3`, and 8 academic categories).
- `V3__notification_dedup_index.sql`: Partial unique index `uq_notifications_dedup_reference` preventing duplicate `LOAN_OVERDUE` notifications.

```mermaid
erDiagram
    profiles ||--o{ book_requests : submits
    books ||--o{ book_requests : requested_in
    categories ||--o{ books : classifies
    book_requests ||--o| borrow_records : fulfilled_by
    profiles ||--o{ borrow_records : borrows
    books ||--o{ borrow_records : loaned_in
    borrow_records ||--o{ return_requests : has
    profiles ||--o{ notifications : receives
    profiles ||--o{ audit_logs : performs
```

---

## API Reference

- [Profile & User Administration (`profiles-users.md`)](docs/api/profiles-users.md): `/api/v1/me/**`, `/api/v1/staff/students/**`, `/api/v1/admin/users/**`
- [Catalog & Categories (`catalog.md`)](docs/api/catalog.md): `/api/v1/categories/**`, `/api/v1/books/**`
- [Borrow Requests (`requests.md`)](docs/api/requests.md): `/api/v1/requests/**`
- [Loans, Issue & Returns (`loans.md`)](docs/api/loans.md): `/api/v1/loans/**`, `/api/v1/return-requests/**`
- [Overdue, Settings & Notifications (`overdue-settings-notifications.md`)](docs/api/overdue-settings-notifications.md): `/api/v1/loans/overdue`, `/api/v1/settings`, `/api/v1/notifications/**`

---

## Local Setup & Running

### Prerequisites
- **Java 21** (JDK) & Maven Wrapper (`backend/mvnw`)
- **Node.js 20+** & npm
- **Supabase project** (PostgreSQL + Auth) or local PostgreSQL 15+

### Environment Variables

**Backend** (set via shell/IDE environment variables; never commit secrets):
- `SPRING_DATASOURCE_URL` (e.g. `jdbc:postgresql://localhost:5432/library_management`)
- `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `SUPABASE_URL`, `SUPABASE_JWKS_URI`, `SUPABASE_JWT_ISSUER`, `SUPABASE_JWT_AUDIENCE`
- `APP_CORS_ALLOWED_ORIGINS` (default `http://localhost:3000`)

**Frontend** (`frontend/.env.local`, copied from `frontend/.env.example`):
- `NEXT_PUBLIC_SUPABASE_URL`
- `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY`
- `NEXT_PUBLIC_API_BASE_URL` (e.g. `http://localhost:8080`)

### Run Locally
```bash
# Terminal 1 — Backend (http://localhost:8080)
cd backend
./mvnw spring-boot:run

# Terminal 2 — Frontend (http://localhost:3000)
cd frontend
npm install
npm run dev
```

See [`docs/local-development.md`](docs/local-development.md), [`docs/FIRST-ADMIN-SETUP.md`](docs/FIRST-ADMIN-SETUP.md), and [`docs/deployment/render-vercel.md`](docs/deployment/render-vercel.md) for full details.

---

## Verification & Test Results

- **Automated Backend Suite** (`cd backend && ./mvnw clean package -o -Daether.syncContext.named.factory=noop`):
  - **Result**: `BUILD SUCCESS` — `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0` (against H2 in PostgreSQL compatibility mode with signed HS256 test JWTs).
- **Frontend Lint & Build** (`cd frontend && npm run lint && npm run build`):
  - **ESLint**: `0` errors (`1` warning in `src/lib/api/client.ts` on `window.location.href` session-expired fallback).
  - **Next.js Production Build**: Passed; `28/28` routes compiled.
- **Live Cloud Integration**: Not executed in this workspace because live Supabase/Render/Vercel credentials are not configured.

See [`docs/TEST-REPORT.md`](docs/TEST-REPORT.md) and [`docs/DEMO-GUIDE.md`](docs/DEMO-GUIDE.md).

---

## Known Limitations & Future Improvements
- **Fines & Payments**: Out of scope for Release 1; overdue days are tracked dynamically in UTC.
- **Email Delivery**: Notifications are persisted in-app (`notifications` table) and logged operationally; external email/SMTP delivery is not configured.
- **Audit Log Viewer**: Mutations are recorded in `audit_logs`, but a dedicated `/api/v1/audit-logs` query/export endpoint is planned for a future release.
- **Automated Live E2E**: Browser-level Playwright tests against live Supabase Auth can be added once cloud credentials are provisioned.
