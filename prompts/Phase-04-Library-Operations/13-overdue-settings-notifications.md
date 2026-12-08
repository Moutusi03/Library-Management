# STEP 13 — Implement overdue tracking, settings, and notifications

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Implement overdue tracking, settings, and notifications.

## Instructions
Implement computed overdue status/days based on due date and returned state; expose librarian/admin overdue list and student own overdue list. Implement system settings for default loan days (14) and max active loans (3), admin-only update, safe defaults. Implement in-app notifications for request approved/rejected, issue, due reminder if scheduling is supported, overdue, and return accepted/rejected. Do not promise email delivery unless provider is configured. Add tests and document scheduled-task strategy if used.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
