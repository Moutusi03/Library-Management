# University Library Management System — Requirements & Scope

## 1. Product Overview
The University Library Management System (ULMS) is a web application for managing a university library's book catalog, physical copy inventory, student borrowing requests, librarian-approved book issues and returns, overdue tracking, notifications, and administrative oversight.

### Technology Stack (Confirmed Baseline)
- **Backend**: Java 21 (configured in `backend/pom.xml`), Spring Boot `4.2.0`, Spring Security, Spring Data JPA, Spring Validation, PostgreSQL (`backend/`).
- **Frontend**: Next.js (App Router), TypeScript, Tailwind CSS (`frontend/` — currently an empty directory, to be scaffolded in Step 03).
- **Database & Auth**: Supabase (managed PostgreSQL + Supabase Auth).
- **Hosting**: Render (backend) and Vercel (frontend).

---

## 2. User Roles & Personas
| Role | Description | Primary Responsibilities |
| :--- | :--- | :--- |
| `ADMIN` | System administrator | System oversight, manage librarians and students, full catalog management, configure system settings, view reports and audit logs. |
| `LIBRARIAN` | Library staff | Manage catalog and copy stock, review student book requests, issue books, confirm physical returns, inspect student loans and overdue items. |
| `STUDENT` | University borrower | Manage own profile, browse/search catalog, request available books, view own active loans and borrowing history, request book returns, view notifications. |

> **Security invariant**: Roles are authorization data stored on the backend (`profiles.role`) and enforced by Spring Security and backend services. Client-supplied roles are never trusted.

---

## 3. Functional Requirements & Business Rules

### 3.1 Authentication & Profile Management
- **FR-AUTH-01**: Users authenticate via Supabase Auth (email/password); Supabase Auth owns passwords and issues JWT access tokens.
- **FR-AUTH-02**: Application tables must never store passwords. `profiles.id` links 1:1 to the Supabase Auth user UUID (`auth.users.id`).
- **FR-AUTH-03**: Every authenticated API request from the frontend to Spring Boot must include `Authorization: Bearer <access_token>`.
- **FR-AUTH-04**: Students can view and update their own profile fields (e.g., full name, department, student ID/phone) without being able to escalate their role or account status.
- **FR-AUTH-05**: Admins can list users, update user roles (`ADMIN`, `LIBRARIAN`, `STUDENT`), and activate/deactivate accounts.

### 3.2 Catalog & Inventory Management
- **FR-CAT-01**: Books have metadata (title, author, ISBN, category, publisher, publication year, description, cover/metadata) and inventory counts (`totalCopies`, `availableCopies`, `borrowedCopies`).
- **FR-CAT-02**: ISBN must be unique where present (nullable for items without ISBN, unique when non-null).
- **FR-CAT-03**: Copy counts must remain consistent at all times: `availableCopies >= 0`, `borrowedCopies >= 0`, and `availableCopies + borrowedCopies <= totalCopies` (accounting for any reserved/archived states if applicable, or `availableCopies + borrowedCopies == totalCopies` for active stock).
- **FR-CAT-04**: Books with borrowing history must be **archived** (soft-deleted / marked inactive) rather than hard-deleted so borrowing history is preserved.
- **FR-CAT-05**: All authenticated users (and/or catalog browsers per route policy) can search and filter the catalog by title, author, ISBN, category, and availability.

### 3.3 Borrowing & Request Workflow
- **FR-BOR-01**: A student can submit a book request only when the book is active, has `availableCopies > 0`, the student does not already have an active loan or pending request for the same book (configurable/enforced invariant), and the student has not reached their active-loan limit.
- **FR-BOR-02**: Default active-loan limit is **3 active loans per student**, configurable by `ADMIN` in system settings.
- **FR-BOR-03**: A request is **not** a loan until a `LIBRARIAN` (or `ADMIN`) approves and issues it.
- **FR-BOR-04**: Stock allocation during book issue must be **atomic** (e.g., database transaction + pessimistic lock or atomic conditional update) to prevent race conditions and negative `availableCopies`.
- **FR-BOR-05**: Default loan duration is **14 calendar days** from the actual issue date (configurable in system settings).

### 3.4 Return & Overdue Tracking
- **FR-RET-01**: A student can initiate a return request on an active loan.
- **FR-RET-02**: A return request is **not** a completed return until a `LIBRARIAN` (or `ADMIN`) confirms physical receipt.
- **FR-RET-03**: Confirming a return must restore `availableCopies` (and decrement `borrowedCopies`) **exactly once** (idempotent state transition guard against double-confirmation).
- **FR-OVD-01**: Overdue status is calculated dynamically from `dueDate` and the current date (`UTC`), not solely from a static manual flag.
- **FR-OVD-02**: Notifications inform students (and optionally librarians) of request approvals/rejections, due dates, overdue loans, and confirmed returns.

### 3.5 System Settings, Reporting & Audit Log
- **FR-SYS-01**: `ADMIN` can configure system settings (default loan duration in days, max active loans per student).
- **FR-SYS-02**: `ADMIN` (and `LIBRARIAN` for operational views) can view library metrics/reports (total books, available copies, active loans, overdue loans, pending requests).
- **FR-SYS-03**: `ADMIN` can inspect an audit log of key administrative and circulation actions (book issue, return confirmation, role changes, settings updates, book archival).

---

## 4. Non-Functional Requirements
- **NFR-SEC-01**: Spring Security verifies Supabase JWT signature, issuer, audience (as applicable), and expiry using a supported cryptographic method (JWKS / HMAC secret — never decode-only).
- **NFR-SEC-02**: Backend secrets (`SUPABASE_JWT_SECRET` / JWKS config, DB credentials) stay strictly server-side; Next.js public env vars may only contain `NEXT_PUBLIC_SUPABASE_URL`, `NEXT_PUBLIC_SUPABASE_ANON_KEY`, and `NEXT_PUBLIC_API_BASE_URL`.
- **NFR-SEC-03**: All SQL/data access uses parameterized JPA/Spring Data queries (no string-concatenated SQL).
- **NFR-SEC-04**: CORS is restricted to known frontend origins configured via environment variables.
- **NFR-SEC-05**: Auth-sensitive endpoints have rate-limiting or documented deployment-layer mitigation.
- **NFR-TIME-01**: All backend timestamps are stored and compared in **UTC**; the frontend renders localized dates for the user.
- **NFR-MAINT-01**: Backend code must cleanly demonstrate all four OOP pillars (Encapsulation, Inheritance, Abstraction, Polymorphism) documented in `docs/OOP-MAPPING.md`.

---

## 5. Out of Scope (Release 1)
- Monetary fine calculation, payment gateway integration, and invoice/receipt processing (overdue tracking *is* in scope; fines/payments are *out* of scope).
- Direct browser-to-Supabase-table queries for protected library data (all business data goes through Spring Boot REST API).
- External university SIS/LDAP/SSO integrations beyond Supabase Auth.
- Physical barcode/RFID hardware scanner integration.

---

## 6. Feature Matrix

| Module | Feature | Admin | Librarian | Student |
| :--- | :--- | :---: | :---: | :---: |
| **Auth & Profile** | Sign up / Sign in / Sign out (Supabase Auth) | Yes | Yes | Yes |
| **Auth & Profile** | View & edit own profile | Yes | Yes | Yes |
| **User Management** | List users, change roles, activate/deactivate | Yes | No | No |
| **Catalog** | Browse & search books/categories | Yes | Yes | Yes |
| **Catalog** | Create / update / archive books & categories | Yes | Yes | No |
| **Requests** | Submit book borrow request | No (or self) | No | Yes |
| **Requests** | Cancel own pending request | No | No | Yes |
| **Requests** | Approve / reject borrow requests | Yes | Yes | No |
| **Circulation** | Issue book (atomic stock decrement, 14-day due date) | Yes | Yes | No |
| **Circulation** | View all active & overdue loans | Yes | Yes | No |
| **Circulation** | View own active loans & borrowing history | Yes | Yes | Yes |
| **Returns** | Request return of an active loan | No | No | Yes |
| **Returns** | Confirm physical return (idempotent stock restore) | Yes | Yes | No |
| **Notifications** | View & mark own notifications as read | Yes | Yes | Yes |
| **Settings** | View & update loan duration / max active loans | Yes | View only | No |
| **Reports & Audit** | Library summary reports | Yes | Yes (ops) | No |
| **Reports & Audit** | System audit log | Yes | No | No |

---

## 7. Roles & Permissions Matrix (RBAC)

| Resource / Action | `ADMIN` | `LIBRARIAN` | `STUDENT` | Ownership / Extra Rule |
| :--- | :---: | :---: | :---: | :--- |
| `GET /api/v1/health` | Public | Public | Public | Unauthenticated health check |
| `GET /api/v1/me`, `PATCH /api/v1/me` | Allow | Allow | Allow | Own profile only; role/status immutable here |
| `GET/PATCH /api/v1/admin/users/**` | Allow | Deny | Deny | Admin only |
| `GET /api/v1/books/**`, `GET /api/v1/categories/**` | Allow | Allow | Allow | Authenticated users |
| `POST/PUT/PATCH /api/v1/books/**`, `/categories/**` | Allow | Allow | Deny | Archive instead of hard delete if history exists |
| `POST /api/v1/requests` | Deny* | Deny* | Allow | Must have `availableCopies > 0` & under loan limit |
| `GET /api/v1/requests/my`, `DELETE /api/v1/requests/{id}` | Allow | Allow | Allow | Own requests only (student) |
| `GET /api/v1/requests`, `POST /api/v1/requests/{id}/approve\|reject` | Allow | Allow | Deny | Staff review |
| `POST /api/v1/loans/issue` | Allow | Allow | Deny | Atomic stock reservation |
| `GET /api/v1/loans/my` | Allow | Allow | Allow | Own loans only |
| `GET /api/v1/loans`, `GET /api/v1/loans/overdue` | Allow | Allow | Deny | Staff oversight |
| `POST /api/v1/loans/{id}/return-request` | Deny* | Deny* | Allow | Must be loan's student & status `ISSUED` |
| `POST /api/v1/loans/{id}/confirm-return` | Allow | Allow | Deny | Idempotent stock restoration |
| `GET /api/v1/notifications/**`, `PATCH .../read` | Allow | Allow | Allow | Own notifications only |
| `GET /api/v1/settings` | Allow | Allow | Deny | Read settings |
| `PUT /api/v1/settings` | Allow | Deny | Deny | Admin only |
| `GET /api/v1/reports/**` | Allow | Allow | Deny | Summary metrics |
| `GET /api/v1/audit-logs/**` | Allow | Deny | Deny | Admin only |

*\*Note: `STUDENT` is the primary borrower persona; `ADMIN`/`LIBRARIAN` operational accounts are not intended to borrow as students unless explicitly tested.*
