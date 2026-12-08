# STEP 08 — Implement profile and user administration APIs

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Implement profile and user administration APIs.

## Instructions
Implement profile DTOs/entities/repositories/services/controllers. Student self-profile read/update; Librarian/Admin can inspect student details according to permissions; Admin can manage librarian access/role assignment through a safe admin-only flow. Do not create passwords or manage Supabase passwords in PostgreSQL. Handle profile provisioning after Supabase sign-up securely (e.g., authenticated first-login completion endpoint or trusted server flow). Enforce student ownership. Add validation, pagination where appropriate, audit events, API tests, and endpoint documentation.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
