# OOP Mapping — University Library Management System

> **Implemented Baseline (Step 07)**: All classes, interfaces, and methods below are implemented in `backend/src/main/java/com/example/library_management/` and verified by unit/integration tests.

---

## 1. Encapsulation
**Principle**: Hide internal state with `private` fields and expose only controlled domain methods that enforce business invariants.

| Class | Protected Fields | Controlled Methods & Invariants |
| :--- | :--- | :--- |
| `domain.Book` | `totalCopies`, `availableCopies`, `borrowedCopies`, `archived` (no public setters) | `allocateCopy()` checks `!archived` and `availableCopies > 0`, then decrements `availableCopies` and increments `borrowedCopies`. `restoreCopy()` prevents double-restoration (`borrowedCopies <= 0`). `adjustTotalCopies(int)` prevents `totalCopies < borrowedCopies`. `assertStockInvariant()` guarantees `availableCopies + borrowedCopies == totalCopies`. |
| `domain.BorrowRecord` | `status`, `issuedAt`, `dueAt`, `returnedAt`, `returnedConfirmedBy` | Private constructor + static factory `BorrowRecord.issue(...)` enforces `dueAt >= issuedAt`. `markReturnRequested()` requires `ISSUED`. `confirmReturn(Profile, Instant)` prevents confirming an already `RETURNED` loan. `isOverdue(Instant)` computes overdue status dynamically in UTC. |
| `domain.BookRequest` | `status`, `reviewedBy`, `reviewedAt`, `rejectionReason` | `approve(...)`, `reject(...)`, and `cancel(UUID)` guard that transitions only occur from `PENDING` and that only the owning student can cancel. |
| `domain.SystemSetting` | `defaultLoanDays`, `maxActiveLoansPerStudent`, `allowSelfRegistration` | `updatePolicy(...)` validates `defaultLoanDays` (`1..365`) and `maxActiveLoansPerStudent` (`1..50`). |

**Viva Explanation**: *"Instead of letting controllers or services call `book.setAvailableCopies(...)` directly, `Book` encapsulates its copy counts behind `allocateCopy()` and `restoreCopy()`. Even if a caller makes a mistake, `Book` refuses to go negative or exceed `totalCopies`."*

---

## 2. Inheritance
**Principle**: Share common persistence lifecycle behavior through a clean `@MappedSuperclass` hierarchy without forcing JPA inheritance onto user authorization roles.

| Base / Subclass | What is Inherited | Why This Design Fits |
| :--- | :--- | :--- |
| `domain.BaseCreatedEntity` (`@MappedSuperclass`) | `createdAt` (`Instant`, UTC) initialized in `@PrePersist` (`initializeCreatedAt()`) and `onPrePersist()` template hook | Shared by append-only entities `domain.Notification` and `domain.AuditLog` (matching `V1__init_schema.sql` where those tables have `created_at` without `updated_at`). |
| `domain.BaseAuditEntity extends BaseCreatedEntity` (`@MappedSuperclass`) | Inherits `createdAt`, overrides `onPrePersist()`, and adds `updatedAt` (`Instant`) updated via `@PreUpdate` (`touchUpdatedAt()`) | Inherited by mutable entities `domain.Profile`, `domain.Category`, `domain.Book`, `domain.BookRequest`, `domain.BorrowRecord`, and `domain.ReturnRequest`. |

**Authorization Separation**: `domain.Profile` has a flat `Role` enum (`ADMIN`, `LIBRARIAN`, `STUDENT`) resolved from PostgreSQL by `security.SupabaseJwtAuthenticationConverter`. We intentionally did **not** model `Student extends Profile` or `Admin extends Profile` as JPA inheritance because Supabase Auth UUIDs represent identity while roles are mutable authorization data.

**Viva Explanation**: *"We used a two-level `@MappedSuperclass` hierarchy (`BaseCreatedEntity` → `BaseAuditEntity`) so every entity gets consistent UTC audit timestamps without duplicating `@PrePersist`/`@PreUpdate` code, while keeping `Profile.role` as authorization data."*

---

## 3. Abstraction
**Principle**: Define clear behavioral contracts (interfaces) so application services depend on abstractions rather than concrete rule or delivery implementations.

| Interface / Contract | Key Methods | Decoupled Consumer |
| :--- | :--- | :--- |
| `policy.BorrowingPolicy` | `supports(Book, Profile)`, `validateEligibility(Profile, Book, long, SystemSetting)`, `calculateDueAt(Instant, SystemSetting)` | `policy.BorrowingPolicyResolver` (and Phase 04 circulation services) |
| `notification.NotificationSender` | `channel()`, `send(NotificationMessage)` | `notification.NotificationDispatcher` |

**Viva Explanation**: *"Circulation logic does not hardcode loan duration or eligibility rules inside `if/else` blocks; it depends on the `BorrowingPolicy` interface. Similarly, `NotificationDispatcher` depends only on `NotificationSender`, not on PostgreSQL or logging details."*

---

## 4. Polymorphism
**Principle**: Multiple concrete implementations of a shared interface are selected or invoked uniformly at runtime.

| Contract | Concrete Implementations | Runtime Polymorphic Behavior |
| :--- | :--- | :--- |
| `policy.BorrowingPolicy` | `policy.StandardBorrowingPolicy` (`@Order(100)`) and `policy.ReferenceBookBorrowingPolicy` (`@Order(10)`) | `BorrowingPolicyResolver.resolve(book, borrower)` iterates over `List<BorrowingPolicy>` injected by Spring and selects the matching strategy at runtime: general books get 14-day loans (`maxActiveLoansPerStudent`), whereas `reference-general` books get a 3-day cap and stricter loan headroom. |
| `notification.NotificationSender` | `notification.InAppNotificationSender` and `notification.LoggingNotificationSender` | `NotificationDispatcher.dispatchAll(message)` loops over `List<NotificationSender>` and invokes `sender.send(message)` polymorphically—persisting to `notifications` and writing an operational log without coupling to concrete classes. |

**Viva Explanation**: *"Spring injects all `BorrowingPolicy` beans into `BorrowingPolicyResolver` and all `NotificationSender` beans into `NotificationDispatcher`. At runtime, calling `policy.calculateDueAt(...)` or `sender.send(...)` executes different concrete behavior depending on the object selected, and new policies or channels can be added without modifying the dispatcher."*
