-- University Library Management System — Authoritative PostgreSQL Schema (Flyway V1)
-- All timestamps are stored in UTC (TIMESTAMPTZ).

-- 1. User Profiles (1:1 with Supabase auth.users.id)
CREATE TABLE public.profiles (
    id          UUID PRIMARY KEY,
    email       VARCHAR(255) NOT NULL UNIQUE,
    full_name   VARCHAR(150) NOT NULL,
    student_id  VARCHAR(50),
    department  VARCHAR(120),
    phone       VARCHAR(30),
    role        VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_profiles_role CHECK (role IN ('ADMIN', 'LIBRARIAN', 'STUDENT'))
);

CREATE UNIQUE INDEX uq_profiles_student_id_not_null
    ON public.profiles (student_id)
    WHERE student_id IS NOT NULL;

-- Link profiles.id -> auth.users(id) when running on Supabase PostgreSQL
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.tables
        WHERE table_schema = 'auth'
          AND table_name = 'users'
    ) THEN
        ALTER TABLE public.profiles
            ADD CONSTRAINT fk_profiles_auth_user
            FOREIGN KEY (id) REFERENCES auth.users(id) ON DELETE CASCADE;
    END IF;
END $$;

-- 2. Book Categories
CREATE TABLE public.categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    slug        VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Books & Copy Inventory
CREATE TABLE public.books (
    id               BIGSERIAL PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    author           VARCHAR(200) NOT NULL,
    isbn             VARCHAR(20),
    category_id      BIGINT NOT NULL REFERENCES public.categories(id) ON DELETE RESTRICT,
    publisher        VARCHAR(150),
    publication_year INTEGER,
    description      TEXT,
    shelf_location   VARCHAR(80),
    total_copies     INTEGER NOT NULL,
    available_copies INTEGER NOT NULL,
    borrowed_copies  INTEGER NOT NULL DEFAULT 0,
    archived         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_books_publication_year CHECK (
        publication_year IS NULL OR (publication_year >= 1400 AND publication_year <= 2100)
    ),
    CONSTRAINT chk_books_total_copies CHECK (total_copies >= 0),
    CONSTRAINT chk_books_available_copies CHECK (available_copies >= 0),
    CONSTRAINT chk_books_borrowed_copies CHECK (borrowed_copies >= 0),
    CONSTRAINT chk_books_stock_consistency CHECK (available_copies + borrowed_copies = total_copies)
);

CREATE UNIQUE INDEX uq_books_isbn_not_null
    ON public.books (isbn)
    WHERE isbn IS NOT NULL;

CREATE INDEX idx_books_category_id ON public.books (category_id);
CREATE INDEX idx_books_archived_title ON public.books (archived, title);
CREATE INDEX idx_books_author ON public.books (author);

-- 4. Book Borrow Requests (Student -> Librarian Approval)
CREATE TABLE public.book_requests (
    id               BIGSERIAL PRIMARY KEY,
    student_id       UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    book_id          BIGINT NOT NULL REFERENCES public.books(id) ON DELETE RESTRICT,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes            TEXT,
    reviewed_by      UUID REFERENCES public.profiles(id) ON DELETE RESTRICT,
    reviewed_at      TIMESTAMPTZ,
    rejection_reason TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_book_requests_status CHECK (
        status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')
    )
);

CREATE UNIQUE INDEX uq_book_requests_pending_student_book
    ON public.book_requests (student_id, book_id)
    WHERE status = 'PENDING';

CREATE INDEX idx_book_requests_student_status ON public.book_requests (student_id, status);
CREATE INDEX idx_book_requests_status_created ON public.book_requests (status, created_at);

-- 5. Borrow Records (Issued Loans)
CREATE TABLE public.borrow_records (
    id                    BIGSERIAL PRIMARY KEY,
    request_id            BIGINT UNIQUE REFERENCES public.book_requests(id) ON DELETE RESTRICT,
    book_id               BIGINT NOT NULL REFERENCES public.books(id) ON DELETE RESTRICT,
    student_id            UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    issued_by             UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    status                VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    issued_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    due_at                TIMESTAMPTZ NOT NULL,
    returned_at           TIMESTAMPTZ,
    returned_confirmed_by UUID REFERENCES public.profiles(id) ON DELETE RESTRICT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_borrow_records_status CHECK (
        status IN ('ISSUED', 'RETURN_REQUESTED', 'RETURNED')
    ),
    CONSTRAINT chk_borrow_records_due_after_issue CHECK (due_at >= issued_at)
);

CREATE INDEX idx_borrow_records_student_status ON public.borrow_records (student_id, status);
CREATE INDEX idx_borrow_records_book_status ON public.borrow_records (book_id, status);
CREATE INDEX idx_borrow_records_status_due_at ON public.borrow_records (status, due_at);

-- 6. Return Requests (Student initiates; Librarian confirms physical receipt)
CREATE TABLE public.return_requests (
    id               BIGSERIAL PRIMARY KEY,
    borrow_record_id BIGINT NOT NULL REFERENCES public.borrow_records(id) ON DELETE RESTRICT,
    requested_by     UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    student_note     TEXT,
    confirmed_by     UUID REFERENCES public.profiles(id) ON DELETE RESTRICT,
    confirmed_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_return_requests_status CHECK (
        status IN ('PENDING', 'CONFIRMED', 'CANCELLED')
    )
);

CREATE UNIQUE INDEX uq_return_requests_pending_borrow
    ON public.return_requests (borrow_record_id)
    WHERE status = 'PENDING';

CREATE INDEX idx_return_requests_status_created ON public.return_requests (status, created_at);

-- 7. In-App Notifications
CREATE TABLE public.notifications (
    id             BIGSERIAL PRIMARY KEY,
    recipient_id   UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    type           VARCHAR(50) NOT NULL,
    title          VARCHAR(180) NOT NULL,
    message        TEXT NOT NULL,
    is_read        BOOLEAN NOT NULL DEFAULT FALSE,
    read_at        TIMESTAMPTZ,
    reference_type VARCHAR(50),
    reference_id   BIGINT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_recipient_unread
    ON public.notifications (recipient_id, is_read, created_at DESC);

-- 8. Audit Logs
CREATE TABLE public.audit_logs (
    id          BIGSERIAL PRIMARY KEY,
    actor_id    UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    action      VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id   VARCHAR(80) NOT NULL,
    details     JSONB,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_entity ON public.audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_created_at ON public.audit_logs (created_at DESC);

-- 9. System Settings (Singleton row id = 1)
CREATE TABLE public.system_settings (
    id                           INTEGER PRIMARY KEY,
    default_loan_days            INTEGER NOT NULL DEFAULT 14,
    max_active_loans_per_student INTEGER NOT NULL DEFAULT 3,
    allow_self_registration      BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by                   UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    updated_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_system_settings_singleton CHECK (id = 1),
    CONSTRAINT chk_system_settings_loan_days CHECK (default_loan_days > 0 AND default_loan_days <= 365),
    CONSTRAINT chk_system_settings_max_loans CHECK (max_active_loans_per_student > 0 AND max_active_loans_per_student <= 50)
);

-- Enable Row Level Security on all public library tables so Supabase PostgREST
-- cannot expose protected tables directly to browser anon/authenticated clients.
-- Spring Boot connects via the privileged PostgreSQL database role.
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.books ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.book_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.borrow_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.return_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.system_settings ENABLE ROW LEVEL SECURITY;
