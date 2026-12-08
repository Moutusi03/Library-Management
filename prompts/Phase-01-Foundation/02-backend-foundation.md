# STEP 02 — Verify and normalize Spring Boot backend foundation

> Execute only this step. Follow `MASTER_INSTRUCTIONS.md`. Inspect the current workspace first.

## Objective
Verify and normalize Spring Boot backend foundation.

## Instructions
Inspect backend/pom.xml, Java package, wrapper, app class, properties, and run Maven tests/package. Keep Java 21. Confirm all required dependencies for Spring MVC, JPA, Security, Validation, PostgreSQL, Lombok, and tests. Add Flyway only if selected as the migration mechanism. Correct dependency/version issues only when necessary and explain. Normalize package to com.library.lms only if safely feasible; if changing, move all packages consistently. Add application profiles (local/test) and safe config placeholders. Do not add secrets. Ensure ./mvnw test and ./mvnw -DskipTests package work.

## Required completion report
- Summary of implemented work.
- Files created/modified.
- Commands executed and exact results.
- Tests/build/lint status.
- Any environment variables the user must configure (names only; never ask them to paste secrets into chat).
- Known limitations or blockers.
- Confirm that you stopped and did not start the next step.
