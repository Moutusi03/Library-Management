# Profile & User Administration API (`/api/v1`)

All endpoints require `Authorization: Bearer <Supabase JWT>` unless noted. Identity (`id` UUID) and `email` are always derived from the verified JWT `sub` and `email` claims; client-supplied roles or IDs are never trusted.

## 1. Self-Profile & Provisioning (`/api/v1/me`)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/me/provision` | `UNPROVISIONED`, `ADMIN`, `LIBRARIAN`, `STUDENT` | Idempotently provisions a `profiles` row for a verified Supabase user. Always assigns `STUDENT` role; checks `system_settings.allow_self_registration`; records `PROFILE_PROVISIONED` audit event. |
| `GET` | `/api/v1/me` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Returns the authenticated user's profile (`ProfileResponse`). |
| `PATCH` | `/api/v1/me` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Updates own `fullName`, `studentId`, `department`, and `phone`. `role`, `active`, `id`, and `email` cannot be modified here. Records `PROFILE_UPDATED` audit event. |

## 2. Staff Student Inspection (`/api/v1/staff/students`)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/staff/students` | `ADMIN`, `LIBRARIAN` | Paginated list of student profiles (`?search=&page=&size=&sort=`). |
| `GET` | `/api/v1/staff/students/{id}` | `ADMIN`, `LIBRARIAN` | Inspect a student's profile details (`LIBRARIAN` is denied `403` if target is not `STUDENT`). |

## 3. Admin User Management (`/api/v1/admin/users`)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/admin/users` | `ADMIN` | Paginated list of all users (`?role=&search=&page=&size=&sort=`). |
| `GET` | `/api/v1/admin/users/{id}` | `ADMIN` | Inspect any user profile. |
| `PATCH` | `/api/v1/admin/users/{id}/role` | `ADMIN` | Assign `ADMIN`, `LIBRARIAN`, or `STUDENT`. Admins cannot change their own role. Records `USER_ROLE_UPDATED` audit event. |
| `PATCH` | `/api/v1/admin/users/{id}/status` | `ADMIN` | Activate or deactivate an account (`{"active": true|false}`). Admins cannot deactivate themselves. Records `USER_STATUS_UPDATED` audit event. |
