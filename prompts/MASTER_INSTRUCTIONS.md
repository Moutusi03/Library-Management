# MASTER INSTRUCTIONS FOR ANTIGRAVITY

You are implementing a real, maintainable University Library Management System in the already-open project workspace.

## First action
Inspect the current root and the contents of `backend/` and `frontend/`. Confirm the project root is the folder containing both directories. Do not create another nested root, do not re-extract the Spring Boot ZIP, and do not delete or replace existing files.

## Existing backend
The backend starter was generated with Java 21 and Maven. Its original package may still be `com.example.library_management`, and its Spring Boot parent may still be `4.2.0`. Inspect the actual files and build before modifying. If a package rename is needed, do it consistently and safely. Do not blindly assume the previous assistant's suggested configuration is correct.

## Architecture
- `backend/`: Java 21, Spring Boot, Spring Security, Spring Data JPA, PostgreSQL.
- `frontend/`: Next.js App Router, TypeScript, Tailwind CSS.
- Supabase: PostgreSQL database and Supabase Auth.
- Render: backend hosting.
- Vercel: frontend hosting.

Frontend must call the Spring Boot REST API for library business operations. Do not access protected library tables directly from the browser. Supabase Auth may be used by the frontend for sign-up/sign-in/session management; the access token must be sent to Spring Boot as a Bearer token. Spring Security must verify the Supabase JWT and map trusted profile role data to authorities.

## Roles
`ADMIN`, `LIBRARIAN`, `STUDENT`.
- Admin: system oversight, manage librarians/students, catalog, settings, reports, audit log.
- Librarian: manage catalog/stock, review requests, issue books, accept returns, inspect student loans and overdue items.
- Student: manage own profile, browse/search catalog, request available books, view own loans/history, request return, see notifications.
Never trust a role supplied by the client. Enforce all access rules in backend services/security.

## Business rules
- Default loan duration: 14 calendar days from actual issue date.
- Default active-loan limit: 3 per student, configurable in system settings.
- A student cannot request/borrow unavailable copies or exceed their active-loan limit.
- A request is not a loan until a librarian approves and issues it.
- Reserve/allocate stock atomically during issue; prevent race conditions and negative stock.
- A return request is not a completed return until a librarian confirms physical receipt.
- Restore stock exactly once on confirmed return.
- Calculate overdue from due date and current date; do not rely on a manual flag alone.
- Preserve borrowing history. Archive books rather than deleting books that have history.
- ISBN should be unique where present. Track total, available, and borrowed copy counts consistently.
- Store timestamps in a consistent timezone (UTC); display localized dates in the UI.
- Fine/payment processing is out of scope for the first release; overdue tracking is in scope.

## OOP learning requirements
Demonstrate all four pillars in meaningful, explainable Java code:
1. Encapsulation: private fields, controlled state transitions, validation, methods that protect invariants.
2. Inheritance: use a sensible shared base/domain abstraction only where it fits; avoid forcing JPA inheritance if it complicates identity/auth integration.
3. Abstraction: interfaces and/or abstract classes for meaningful contracts such as notification or borrowing policy.
4. Polymorphism: multiple implementations of a contract or overridden behavior used by application logic.
Document exact class names and examples in `docs/OOP-MAPPING.md`, with concise explanations suitable for a lab viva.
Do not make the Supabase auth UUID inheritance hierarchy the source of truth for roles. Roles are authorization data.

## Data/security
- Supabase Auth owns passwords. Never store passwords in app tables.
- Link `profiles.id` to Supabase Auth user UUID.
- Backend secrets and database credentials are server-side only.
- Never expose Supabase service-role key, database password, signing secrets, or private keys in Next.js public env vars.
- Frontend may use Supabase URL and publishable/anon key for Auth only, with appropriate Supabase Auth configuration.
- Verify JWT signature, issuer, audience (as applicable), and expiry using a supported secure method. Do not decode-only.
- Use least privilege and validate ownership (students can only view/manage their own data).
- Configure CORS for known frontend origins via environment variables.
- Add rate limiting or document deployment-layer mitigation for auth-sensitive endpoints if practical.
- Use parameterized ORM/repository access; no string-concatenated SQL from user input.

## Working protocol
For each numbered prompt:
1. Read it fully.
2. Inspect relevant current files.
3. Implement only that step's scope.
4. Add/update tests and docs.
5. Run tests/build/lint relevant to the changed area.
6. Fix failures caused by your changes.
7. Summarize files changed, commands run, results, remaining risks, and exact next prompt filename.
8. Stop. Do not begin the next step automatically.

If requirements conflict or a critical secret/config value is missing, use a safe placeholder and explain what the user must supply. Never invent secrets or claim a deployment succeeded without actually doing it.
