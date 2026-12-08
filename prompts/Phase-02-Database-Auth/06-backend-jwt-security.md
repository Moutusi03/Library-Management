# STEP 06 — Verify Supabase JWT and implement backend role authorization

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Verify Supabase JWT and implement backend role authorization.

## Instructions
Implement Spring Security stateless JWT verification for Supabase-issued access tokens using a maintained supported library/JWK or configured verification method. Verify signature, issuer, expiry, and relevant claims; never decode-only. Resolve profile/role from trusted database data using token subject UUID. Add authorities ADMIN, LIBRARIAN, STUDENT, method/route security, CORS allowlist via env, and consistent 401/403 handling. Never trust role from request body or frontend metadata. Add security tests for missing/invalid/expired token and role boundaries. Document required backend env vars.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
