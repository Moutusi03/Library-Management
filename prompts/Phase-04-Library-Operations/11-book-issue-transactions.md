# STEP 11 — Implement issue/checkout and borrowing records

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Implement issue/checkout and borrowing records.

## Instructions
Implement librarian issue action for an approved request. In one database transaction, verify request state, student loan limit, available stock, and concurrency safety (pessimistic lock or atomic guarded update); create borrow record, set issue date and due date (14 days by default), decrement available and increment borrowed counts, update request status. Prevent duplicate issue and negative stock. Add tests for simultaneous/duplicate issue, limits, date calculation, and rollback. Document transaction strategy.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
