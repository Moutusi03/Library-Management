# STEP 12 — Implement return request and librarian acceptance

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Implement return request and librarian acceptance.

## Instructions
Student can request return for an active borrow record. Librarian/Admin can accept only after physical receipt, or reject/flag with reason. On acceptance, transactionally mark returned, record received date and staff actor, decrement borrowed and increment available exactly once. Do not release stock at request time. Enforce ownership and valid state transitions. Add notifications, audit log, tests for duplicate acceptance and rollback.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
