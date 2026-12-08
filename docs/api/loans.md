# Loans & Issue Transactions API (`/api/v1/loans`)

All endpoints require `Authorization: Bearer <Supabase JWT>` for a provisioned user.

## Endpoints (Step 11)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/loans/issue` | `ADMIN`, `LIBRARIAN` | Atomically issue a physical copy for an `APPROVED` `BookRequest` (`201 Created`). Allocates 1 copy via `Book.allocateCopy()`, creates a `BorrowRecord` (`ISSUED`), calculates `dueAt` via `BorrowingPolicy` (default 14 days, 3 days for `reference-general`), records `LOAN_ISSUED` audit event, and dispatches `LOAN_ISSUED` notification. |
| `GET` | `/api/v1/loans/my` | `STUDENT` | Paginated list of the authenticated student's own loans (`?status=&page=&size=&sort=`, default `issuedAt,desc`). |
| `GET` | `/api/v1/loans` | `ADMIN`, `LIBRARIAN` | Paginated list of all loans (`?status=&studentId=&bookId=&page=&size=&sort=`, default `issuedAt,desc`). |
| `GET` | `/api/v1/loans/{id}` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Get loan details. `STUDENT` can view only their own loan (`403` otherwise). |

## Return Workflow Endpoints (Step 12)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/loans/{id}/return-request` | `STUDENT` | Initiate a return request for own `ISSUED` loan (`201 Created`). Transitions `BorrowRecord` to `RETURN_REQUESTED` and creates a `PENDING` `ReturnRequest`. Does **not** restore `Book` stock. |
| `POST` | `/api/v1/loans/{id}/confirm-return` | `ADMIN`, `LIBRARIAN` | Atomically confirm physical receipt of the book. Locks `BorrowRecord` and `Book` (`PESSIMISTIC_WRITE`), confirms any `PENDING` `ReturnRequest` (`CONFIRMED`), marks `BorrowRecord` `RETURNED`, and restores 1 copy via `Book.restoreCopy()`. |
| `POST` | `/api/v1/loans/{id}/reject-return` | `ADMIN`, `LIBRARIAN` | Cancel a `PENDING` `ReturnRequest` (`CANCELLED`) with a required `reason` when the book was not physically received, reverting `BorrowRecord` from `RETURN_REQUESTED` to `ISSUED`. |
| `GET` | `/api/v1/return-requests/my` | `STUDENT` | Paginated list of the authenticated student's own return requests (`?status=`). |
| `GET` | `/api/v1/return-requests` | `ADMIN`, `LIBRARIAN` | Paginated list of all return requests (`?status=&studentId=&borrowRecordId=`). |

## Transaction & Locking Strategy (`POST /api/v1/loans/issue`)

1. **Single ACID Transaction**: `LoanService.issueBook` runs inside `@Transactional`. Any policy, stock, or persistence failure rolls back the entire transaction.
2. **Consistent Pessimistic Lock Order (`PESSIMISTIC_WRITE`)**:
   - `BookRequestRepository.findByIdForUpdate(requestId)` — prevents concurrent duplicate issue of the same `APPROVED` request.
   - `ProfileRepository.findByIdForUpdate(studentId)` — serializes concurrent issues for the same student so `maxActiveLoansPerStudent` cannot be bypassed.
   - `BookRepository.findByIdForUpdate(bookId)` — serializes concurrent issues of the last copy of a book so `availableCopies` can never go negative.
3. **Database-Level Safety Nets**:
   - `borrow_records.request_id` has a `UNIQUE` constraint (`uq_borrow_records_request_id` / JPA `unique = true`), guaranteeing at most one `BorrowRecord` per `BookRequest`.
   - `books` enforces `chk_books_stock_non_negative` and `chk_books_stock_equation` (`available_copies + borrowed_copies = total_copies`).
