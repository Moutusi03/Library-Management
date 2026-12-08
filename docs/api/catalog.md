# Catalog & Category API (`/api/v1`)

All endpoints require `Authorization: Bearer <Supabase JWT>` for a provisioned user (`ADMIN`, `LIBRARIAN`, or `STUDENT`). `UNPROVISIONED` and unauthenticated callers are denied (`403` / `401`).

## 1. Categories (`/api/v1/categories`)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/categories` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Paginated list of categories (`?search=&page=&size=&sort=`, default `size=20, sort=name`). Matches `name` and `slug`. |
| `GET` | `/api/v1/categories/{id}` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Fetch a single category by ID (`404` if not found). |
| `POST` | `/api/v1/categories` | `ADMIN`, `LIBRARIAN` | Create a category (`201 Created`). Auto-generates normalized `slug` from `name` if `slug` is omitted. Rejects duplicate `name` or `slug` (`409`). Records `CATEGORY_CREATED`. |
| `PUT` | `/api/v1/categories/{id}` | `ADMIN`, `LIBRARIAN` | Update category `name`, `slug`, and `description`. Rejects duplicate `name` or `slug` (`409`). Records `CATEGORY_UPDATED`. |
| `DELETE` | `/api/v1/categories/{id}` | `ADMIN`, `LIBRARIAN` | Delete a category (`204 No Content`). Rejected (`409 Conflict`) if any books are associated with it. Records `CATEGORY_DELETED`. |

## 2. Books (`/api/v1/books`)

| Method | Path | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/books` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Paginated catalog search (`?search=&categoryId=&availableOnly=&includeArchived=&archived=&page=&size=&sort=`, default `size=20, sort=title`). `search` matches `title`, `author`, `isbn`, and `category.name`. `STUDENT` is always restricted to non-archived books (`archived=false`). |
| `GET` | `/api/v1/books/{id}` | `ADMIN`, `LIBRARIAN`, `STUDENT` | Fetch a single book by ID. `STUDENT` receives `404` for archived books. |
| `POST` | `/api/v1/books` | `ADMIN`, `LIBRARIAN` | Create a book (`201 Created`). Normalizes and validates 10-char or 13-digit ISBN (`400` if invalid, `409` if duplicate). Initializes `availableCopies = totalCopies` and `borrowedCopies = 0`. Records `BOOK_CREATED`. |
| `PUT` | `/api/v1/books/{id}` | `ADMIN`, `LIBRARIAN` | Update book metadata and optionally adjust `totalCopies` via `Book.adjustTotalCopies(...)` (`409` if `totalCopies < borrowedCopies`). Records `BOOK_UPDATED`. |
| `PATCH` | `/api/v1/books/{id}/stock` | `ADMIN`, `LIBRARIAN` | Adjust `totalCopies` (`{"totalCopies": <int >= 0>}`) while enforcing `totalCopies >= borrowedCopies` and `availableCopies + borrowedCopies == totalCopies`. Records `BOOK_STOCK_ADJUSTED`. |
| `PATCH` | `/api/v1/books/{id}/archive` | `ADMIN`, `LIBRARIAN` | Soft-archive a book (`archived = true`, `borrowable = false`). Records `BOOK_ARCHIVED`. |
| `PATCH` | `/api/v1/books/{id}/restore` | `ADMIN`, `LIBRARIAN` | Restore an archived book (`archived = false`). Records `BOOK_RESTORED`. |
| `DELETE` | `/api/v1/books/{id}` | `ADMIN`, `LIBRARIAN` | Hard-delete a book (`204 No Content`). Rejected (`409 Conflict`) if any `BorrowRecord` or `BookRequest` history exists; archive instead. Records `BOOK_DELETED`. |
