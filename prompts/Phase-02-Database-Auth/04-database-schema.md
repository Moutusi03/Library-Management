# STEP 04 — Design and implement PostgreSQL schema and migrations

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Design and implement PostgreSQL schema and migrations.

## Instructions
Implement normalized schema/migrations for profiles, books, categories, book_requests, borrow_records, return_requests, notifications, audit_logs, and system_settings. Link profiles.id to auth.users(id) where feasible with Supabase-managed auth schema. Define enums/check constraints/foreign keys/indexes/unique ISBN rule; track total_copies, available_copies, borrowed_copies consistently. Use Flyway migrations from Spring Boot or SQL migrations in database/migrations, but choose one authoritative approach and document it; do not maintain duplicate competing migrations. Include seed data for categories and safe non-secret settings. Do not create a fake Supabase auth user. Explain how to apply migrations to Supabase.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
