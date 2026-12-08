# Implementation Checklist — University Library Management System

Aligned with `prompts/PROMPT-INDEX.md` and `prompts/MASTER_INSTRUCTIONS.md`.

## Phase 01 — Foundation
- [x] **Step 01** (`01-project-planning.md`): Workspace discovery, requirements, feature & RBAC matrices, architecture overview, API domain map, ADRs, OOP outline, and checklist.
- [x] **Step 02** (`02-backend-foundation.md`): Verify/fix Maven wrapper (`.mvn/wrapper`), verify Java 21 + Spring Boot 4.2.0 build, add base config (`UTC`, CORS, health endpoint, global exception handler).
- [x] **Step 03** (`03-frontend-foundation.md`): Scaffold Next.js App Router + TypeScript + Tailwind CSS in `frontend/`, base layout, env template, API client shell.

## Phase 02 — Database & Auth
- [x] **Step 04** (`04-database-schema.md`): PostgreSQL schema & migrations (`profiles`, `categories`, `books`, `book_requests`, `loans`, `notifications`, `system_settings`, `audit_logs`), constraints, indexes, RLS/privileges.
- [x] **Step 05** (`05-supabase-auth-frontend.md`): Supabase Auth client/server helpers in `frontend/`, sign-up/sign-in/sign-out, session token handling.
- [x] **Step 06** (`06-backend-jwt-security.md`): Spring Security JWT verification against Supabase, `Profile`-backed role/authority resolution, CORS & endpoint authorization rules.

## Phase 03 — OOP Core
- [x] **Step 07** (`07-java-oop-domain.md`): Implement OOP domain entities, `BaseAuditEntity`, `BorrowingPolicy`, `NotificationChannel`, and update `docs/OOP-MAPPING.md` with exact class names.
- [x] **Step 08** (`08-user-profile-management.md`): `/api/v1/me` and `/api/v1/admin/users` endpoints, DTOs, role/status management.
- [x] **Step 09** (`09-book-category-crud.md`): Category & Book CRUD, search/filtering, unique ISBN validation, archive-instead-of-delete.

## Phase 04 — Library Operations
- [x] **Step 10** (`10-book-request-workflow.md`): Student request creation/cancellation, eligibility checks, librarian approve/reject.
- [x] **Step 11** (`11-book-issue-transactions.md`): Atomic book issue with pessimistic lock / conditional stock update, 14-day due date, audit log.
- [x] **Step 12** (`12-return-workflow.md`): Student return request, librarian physical return confirmation, idempotent stock restoration.
- [x] **Step 13** (`13-overdue-settings-notifications.md`): Dynamic UTC overdue calculation, system settings (`ADMIN`), notification persistence & read state.

## Phase 05 — Frontend
- [x] **Step 14** (`14-auth-pages-app-shell.md`): Auth pages, role-aware app shell, navigation, protected routes.
- [x] **Step 15** (`15-admin-librarian-dashboard.md`): Admin & Librarian dashboards (catalog, requests, issue/return desk, overdue, users, settings, audit/reports).
- [x] **Step 16** (`16-student-portal.md`): Student catalog browse/search, request book, active loans, history, return request, notifications.

## Phase 06 — Integration & Quality
- [x] **Step 17** (`17-frontend-backend-integration.md`): End-to-end API wiring, localized UTC date formatting, error/loading states.
- [x] **Step 18** (`18-testing-security-quality.md`): Unit/integration/concurrency tests, security & RBAC verification, lint/build checks.

## Phase 07 — Deployment & Submission
- [x] **Step 19** (`19-deployment-render-vercel.md`): Render (backend) & Vercel (frontend) deployment configuration and verification.
- [x] **Step 20** (`20-documentation-demo-submission.md`): Finalize README, `docs/OOP-MAPPING.md`, demo script, and submission verification.
