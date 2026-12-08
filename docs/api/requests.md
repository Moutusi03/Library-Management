# Book Borrow Request Workflow API (`/api/v1/requests`)

All endpoints require `Authorization: Bearer <Supabase JWT>` for a provisioned user. Student identity is always derived from the verified JWT `sub` claim (`AuthenticatedUser.id()`); client-supplied `studentId` values are never trusted.

## Endpoints

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/requests` | `STUDENT` | Submit a borrow request (`201 Created`, status `PENDING`). Locks the student's profile row to prevent concurrent duplicate pending requests or loan-limit bypasses, validates `BorrowingPolicy` (active student, borrowable non-archived book, under `maxActiveLoansPerStudent`), records `BOOK_REQUEST_CREATED`, and dispatches `BOOK_REQUEST_SUBMITTED`. Does **not** allocate stock or create a `BorrowRecord`. |
| `GET` | `/api/v1/requests/my` | `STUDENT` | Paginated list of the authenticated student's own requests (`?status=&page=&size=&sort=`, default `createdAt,desc`). |
| `GET` | `/api/v1/requests` | `ADMIN`, `LIBRARIAN` | Paginated list of all requests (`?status=&studentId=&bookId=&page=&size=&sort=`, default `createdAt,desc`). |
| `GET` | `/api/v1/requests/{id}` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Get request details. `STUDENT` can view only their own request (`403` otherwise). |
| `DELETE` | `/api/v1/requests/{id}` | `STUDENT` | Cancel own `PENDING` request (`PENDING -> CANCELLED`). Rejects non-owners (`403`) and non-pending requests (`409`). Records `BOOK_REQUEST_CANCELLED` and dispatches notification. |
| `POST` | `/api/v1/requests/{id}/approve` | `ADMIN`, `LIBRARIAN` | Approve a `PENDING` request (`PENDING -> APPROVED`). Locks the request row (`PESSIMISTIC_WRITE`), re-validates `BorrowingPolicy`, records `BOOK_REQUEST_APPROVED`, and dispatches `BOOK_REQUEST_APPROVED`. Does **not** decrement stock or issue a loan (handled in Step 11). |
| `POST` | `/api/v1/requests/{id}/reject` | `ADMIN`, `LIBRARIAN` | Reject a `PENDING` request with a required `reason` (`PENDING -> REJECTED`). Locks the request row (`PESSIMISTIC_WRITE`), records `BOOK_REQUEST_REJECTED`, and dispatches `BOOK_REQUEST_REJECTED`. |
