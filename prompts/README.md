# Library Management System — Antigravity Prompt Pack

This pack contains 20 sequential implementation prompts for the existing project.

## Your current workspace
The user has already created a project root with:
- `backend/` — the extracted Spring Initializr project
- `frontend/` — currently empty

**Do not create a second project root or move the existing backend.** Work inside the current root.

## Important: how to use
1. Open the project root in Antigravity.
2. Read `MASTER_INSTRUCTIONS.md`.
3. Give the agent **one numbered prompt at a time**, in order.
4. Do not ask the agent to execute all 20 prompts in one go.
5. After each step, review the report and tests before proceeding.

## Existing backend starter facts
The uploaded starter project uses:
- Java 21
- Maven
- Spring Boot parent version `4.2.0` as currently declared in `backend/pom.xml`
- Spring Data JPA, Spring Security, Validation, Spring Web MVC, PostgreSQL driver, Lombok
- Main class package currently `com.example.library_management`
- `application.properties` currently contains only `spring.application.name=library-management`

The agent must inspect the actual workspace before changing anything. Do not assume these facts are still unchanged. Do not upgrade Spring Boot just for the sake of upgrading; first verify compatibility and build status.

## Product scope
A university Library Management System with three backend roles:
- `ADMIN`
- `LIBRARIAN`
- `STUDENT`

The user-facing portals are:
- Admin/Librarian portal (shared application shell; permissions differ)
- Student portal (separate navigation and capabilities)

Stack:
- Backend: Java 21 + Spring Boot + Maven + Spring Security + Spring Data JPA
- Database: Supabase-hosted PostgreSQL
- Authentication: Supabase Auth; Spring Boot verifies Supabase JWTs
- Frontend: Next.js App Router + TypeScript + Tailwind CSS
- Hosting: Render for backend, Vercel for frontend

Core requirements:
- All four OOP pillars must be demonstrably and meaningfully used: inheritance, encapsulation, abstraction, polymorphism.
- CRUD for books, categories, and user/profile administration as authorized.
- Student registration/login via Supabase Auth, with student identity/profile linked to Supabase Auth UUID.
- Students browse/search books, request books, view current loans/history/due dates, and request returns.
- Librarian approves/rejects borrowing requests, issues books, accepts physical returns, manages catalog and stock, and views student records/overdue loans.
- Admin manages users/roles/settings and has oversight.
- Default borrowing period: 14 days.
- Default maximum active loans per student: 3; configurable by admin.
- Return is not complete until librarian confirms physical receipt.
- Stock changes must be transactional and concurrency-safe.
- Notifications and audit logs.
- No passwords stored in application tables.
- Never expose Supabase service-role key or database credentials to frontend.

## Engineering rules
- Inspect existing files before editing.
- Preserve the existing starter project and user work.
- Make incremental, maintainable changes; avoid unnecessary abstractions.
- Keep controllers thin; put business rules in services.
- Use DTOs for API input/output; do not expose JPA entities directly.
- Validate input and return consistent error responses.
- Enforce authorization on backend endpoints, not only in UI.
- Use database transactions for issue/return and stock changes.
- Avoid hard deletion of books with loan history; prefer archive/soft-delete.
- Use Flyway migrations for schema changes, unless the project already has a deliberate migration approach. Do not mix migration tools.
- Never invent credentials. Use `.env.example` placeholders and document required environment variables.
- Do not commit `.env`, secrets, service-role keys, or real credentials.
- Add tests for critical business rules and authorization.
- Run relevant tests/build after each step; report exact commands and results.
- If a step fails, fix it before proceeding; do not silently skip failures.
- Do not start the next numbered step unless the user explicitly supplies it.
