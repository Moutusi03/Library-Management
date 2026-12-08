# Lab Demonstration & Viva Guide (5–8 Minutes)

Use this step-by-step walkthrough to demonstrate the University Library Management System.

> **Pre-demo setup**: Ensure the Spring Boot backend (`http://localhost:8080`) and Next.js frontend (`http://localhost:3000`) are running with valid Supabase Auth and PostgreSQL environment variables, and prepare one `ADMIN`, one `LIBRARIAN`, and one `STUDENT` account.

---

## 1. Architecture & Health Check (1 minute)
1. Open `/status` in the browser to show live `NEXT_PUBLIC_*` readiness and the Spring Boot `/api/v1/health` status badge (`Healthy`).
2. Explain that Supabase Auth handles sign-in/JWT issuance, while Spring Boot verifies the JWT and resolves authoritative roles from `public.profiles`.

*Screenshot placeholder: `[Capture /status page showing Healthy backend badge]`*

---

## 2. Student Portal — Browse & Request (1.5 minutes)
1. Sign in as the **Student** at `/login` → automatically routed to `/student`.
2. Open `/student/catalog`, search for a book by title/author/ISBN, and select it to inspect availability (`availableCopies / totalCopies`).
3. Submit a borrow request (`Request This Book`) with an optional note.
4. Open `/student/requests` to show the request in `PENDING` state. Highlight that book stock has **not** decreased yet.

*Screenshot placeholder: `[Capture /student/catalog with book detail & Request button]`*

---

## 3. Librarian Desk — Approve & Physical Issue (2 minutes)
1. Sign in as the **Librarian** at `/login` → automatically routed to `/staff` (note that Admin-only links like `User Management` and `System Settings` are hidden).
2. Open `/staff/requests`, locate the student's `PENDING` request, and click **Approve** (`PENDING -> APPROVED`).
3. Open `/staff/circulation` and click **Issue Copy** on the approved request:
   - Point out the atomic transaction: `availableCopies` decrements by 1, `borrowedCopies` increments by 1, and `dueAt` is set to 14 days from `issuedAt` (or 3 days for `reference-general`).

*Screenshot placeholder: `[Capture /staff/circulation showing issued loan and updated stock]`*

---

## 4. Return Workflow — Request & Physical Confirmation (1.5 minutes)
1. Switch back to the **Student** session, open `/student/loans`, and click **Request Return** (`ISSUED -> RETURN_REQUESTED`). Highlight that stock is still held until physical receipt.
2. Switch to the **Librarian** session, open `/staff/circulation`, and click **Confirm Receipt** on the pending return request:
   - Loan becomes `RETURNED` and stock is restored (`availableCopies` +1, `borrowedCopies` -1).
3. In the **Student** session, open `/student/notifications` to show the in-app notifications generated across the lifecycle and click **Mark all read**.

*Screenshot placeholder: `[Capture /student/notifications showing lifecycle updates]`*

---

## 5. Admin Oversight — Users, Settings & Overdue (1–2 minutes)
1. Sign in as **Admin** at `/login` → `/staff` now displays Admin-only navigation (`User Management`, `System Settings`, `Reports & Audit`).
2. Open `/staff/settings` to demonstrate configurable `defaultLoanDays` and `maxActiveLoansPerStudent`.
3. Open `/staff/users` to show role assignment (`ADMIN` / `LIBRARIAN` / `STUDENT`) and account activation controls.
4. Open `/staff/overdue` to show dynamic UTC overdue calculation (`overdueDays`) and idempotent `Dispatch Overdue Notifications`.

*Screenshot placeholder: `[Capture /staff/users and /staff/settings]`*

---

## 6. Viva Quick Reference (OOP Pillars)
- **Encapsulation**: `Book.allocateCopy()`, `Book.restoreCopy()`, `Book.adjustTotalCopies(int)` (no public stock setters).
- **Inheritance**: `BaseCreatedEntity` → `BaseAuditEntity` (`@MappedSuperclass` for UTC timestamps).
- **Abstraction**: `BorrowingPolicy` and `NotificationSender` interfaces.
- **Polymorphism**: `BorrowingPolicyResolver` (`StandardBorrowingPolicy` vs `ReferenceBookBorrowingPolicy`) and `NotificationDispatcher` (`InAppNotificationSender` vs `LoggingNotificationSender`).
