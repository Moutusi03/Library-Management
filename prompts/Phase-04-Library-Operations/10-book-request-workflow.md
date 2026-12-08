# STEP 10 — Implement student book request workflow

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Implement student book request workflow.

## Instructions
Implement student request creation and cancellation rules, request listing/detail, librarian/admin review, approve/reject with reason. A request is not an issued loan. Validate active status, availability policy, duplicate active requests, and student's current active-loan count. Use explicit request statuses and allowed transitions. Student sees only own requests; staff can view/manage all. Add notification/audit events and comprehensive tests.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
