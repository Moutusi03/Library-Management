# Database Schema & Migration Guide

## 1. Authoritative Migration Strategy
- **Single Source of Truth**: Flyway migrations in `backend/src/main/resources/db/migration/` (`V1__init_schema.sql`, `V2__seed_data.sql`, `V3__notification_dedup_index.sql`).
- Do **not** create duplicate or competing migration folders (such as a separate `database/migrations/` or `schema.sql`), and do **not** enable Hibernate `ddl-auto=update` in production.
- In `application-local.properties`, `spring.jpa.hibernate.ddl-auto` defaults to `validate` so Hibernate verifies entity mappings against the Flyway-managed schema.
- In `application-test.properties`, `spring.flyway.enabled=false` and Hibernate runs against an isolated in-memory H2 database (`MODE=PostgreSQL`) for fast unit/context tests without requiring Supabase credentials.

---

## 2. Schema Summary (`V1__init_schema.sql` & `V2__seed_data.sql`)
- `public.profiles`: Linked 1:1 to `auth.users(id)` (`ON DELETE CASCADE`) when running on Supabase PostgreSQL; stores `role` (`ADMIN`, `LIBRARIAN`, `STUDENT`), `active`, `student_id` (unique when non-null), and contact metadata. Passwords are never stored here.
- `public.categories`: Normalized book categories (seeded with 8 academic categories in `V2`).
- `public.books`: Catalog entries with partial unique index on non-null `isbn`, `archived` soft-delete flag, and `CHECK (available_copies + borrowed_copies = total_copies)` to enforce stock consistency.
- `public.book_requests`: Student borrow requests (`PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`), with a partial unique index preventing duplicate `PENDING` requests for the same `(student_id, book_id)`.
- `public.borrow_records`: Issued loans (`ISSUED`, `RETURN_REQUESTED`, `RETURNED`) with `CHECK (due_at >= issued_at)`.
- `public.return_requests`: Student return requests (`PENDING`, `CONFIRMED`, `CANCELLED`), with a partial unique index allowing at most one `PENDING` return request per `borrow_record_id`.
- `public.notifications`: In-app notifications per `recipient_id`.
- `public.audit_logs`: Immutable administrative and circulation audit trail (`JSONB` details).
- `public.system_settings`: Singleton row (`id = 1`) seeded with `default_loan_days = 14`, `max_active_loans_per_student = 3`, and `allow_self_registration = TRUE`.
- **Supabase PostgREST Protection**: `ENABLE ROW LEVEL SECURITY` is enabled on all 9 `public.*` tables without `anon`/`authenticated` PostgREST policies, blocking direct browser queries to protected library tables.

---

## 3. Applying Migrations to Supabase

### Option A — Automatic via Spring Boot + Flyway (Recommended)
1. In your Supabase project, copy the **Direct Connection** or **Session Pooler** JDBC connection details (avoid Transaction Pooler port `6543` for Flyway advisory locks; use port `5432` with `sslmode=require`).
2. Configure environment variables for the backend:
   - `SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/postgres?sslmode=require`
   - `SPRING_DATASOURCE_USERNAME=<db-user>`
   - `SPRING_DATASOURCE_PASSWORD=<db-password>`
   - `FLYWAY_ENABLED=true`
3. Start the Spring Boot application (`./mvnw spring-boot:run`). Flyway will automatically execute `V1__init_schema.sql` and `V2__seed_data.sql` and record them in `public.flyway_schema_history`.

### Option B — Manual Verification in Supabase SQL Editor (If Needed)
If you want to inspect or pre-apply the exact same scripts before booting the backend:
1. Open **Supabase Dashboard → SQL Editor**.
2. Run `backend/src/main/resources/db/migration/V1__init_schema.sql`, then `V2__seed_data.sql`.
3. If you pre-apply manually before Flyway's first run, perform a **one-time** baseline matching the highest applied migration (e.g. `SPRING_FLYWAY_BASELINE_ON_MIGRATE=true` and `SPRING_FLYWAY_BASELINE_VERSION=3` when `V1`–`V3` are already applied), then immediately remove those temporary variables so `baselineOnMigrate` remains disabled for normal runs.

---

## 4. Baseline History & Current Migration Status
- **Baseline Applied**: `public.flyway_schema_history` was initialized via a one-time Flyway baseline at **version `3`** (`installed_rank=1`, `type=BASELINE`, `description=<< Flyway Baseline >>`, `success=true`), reflecting the pre-applied `V1`, `V2`, and `V3` objects in Supabase PostgreSQL without re-running `V1`–`V3`.
- **Normal Runtime Verification**: Temporary `SPRING_FLYWAY_BASELINE_*` variables were removed from `backend/.env`. Subsequent startup verified Flyway validation, Hibernate `ddl-auto=validate`, and `GET /api/v1/health` (`{"status":"UP"}`). Future migrations (`V4__...`) will execute automatically on startup.
