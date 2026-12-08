# Overdue Tracking, System Settings & Notifications API (`/api/v1`)

All endpoints require `Authorization: Bearer <Supabase JWT>` for a provisioned user.

## 1. Overdue Loans (`/api/v1/loans`)

Overdue status (`overdue`) and `overdueDays` are computed dynamically in UTC from `dueAt` and `Instant.now()` for non-returned loans (`ISSUED`, `RETURN_REQUESTED`). Fine/payment processing is out of scope.

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/loans/overdue` | `ADMIN`, `LIBRARIAN` | Paginated list of all active overdue loans (`?studentId=&bookId=&page=&size=&sort=`, default `dueAt,asc`). |
| `GET` | `/api/v1/loans/my/overdue` | `STUDENT` | Paginated list of the authenticated student's own active overdue loans. |

## 2. System Settings (`/api/v1/settings`)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/settings` | `ADMIN`, `LIBRARIAN` | Read singleton policy settings (`defaultLoanDays`, `maxActiveLoansPerStudent`, `allowSelfRegistration`). Defaults to `(14, 3, true)`. |
| `PUT` | `/api/v1/settings` | `ADMIN` | Update `defaultLoanDays` (1–365), `maxActiveLoansPerStudent` (1–50), and `allowSelfRegistration`. Records `SYSTEM_SETTINGS_UPDATED` audit log. Takes effect immediately in `BorrowingPolicy` and self-registration. |

## 3. In-App Notifications (`/api/v1/notifications`)

Users can only read and mark their **own** notifications (`recipient.id == caller.id`). `ADMIN` and `LIBRARIAN` receive `403 Forbidden` if attempting to mark another user's notification as read.

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/notifications` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Paginated list of caller's notifications (`?unreadOnly=false&page=&size=&sort=`, default `createdAt,desc`). |
| `GET` | `/api/v1/notifications/unread-count` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Returns `{"unreadCount": <long>}` for the caller. |
| `PATCH` | `/api/v1/notifications/{id}/read` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Mark caller's notification `{id}` as read (`403` if owned by another user). |
| `PATCH` | `/api/v1/notifications/read-all` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Mark all unread notifications for the caller as read (`{"count": <int>}`). |
| `POST` | `/api/v1/notifications/overdue/dispatch` | `ADMIN`, `LIBRARIAN` | Idempotently generate `LOAN_OVERDUE` notifications for all currently overdue active loans (`{"count": <int>}`). |

## Scheduled Overdue Notification Strategy
- `OverdueNotificationScheduler` runs daily at `01:00 UTC` (`app.overdue.notification-cron`, toggleable via `app.overdue.scheduler-enabled=true|false`).
- Deduplication is enforced both in application logic (`NotificationRepository.existsByRecipientIdAndTypeAndReferenceTypeAndReferenceId`) and at the database level via Flyway `V3__notification_dedup_index.sql` (`uq_notifications_dedup_reference`).
- In-app persistence is provided by `InAppNotificationSender`; email delivery is not promised unless an external provider is configured.
