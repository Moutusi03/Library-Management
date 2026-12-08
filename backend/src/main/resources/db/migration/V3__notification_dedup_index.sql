-- University Library Management System — Notification Deduplication Index (Flyway V3)
-- Ensures idempotent overdue and reference-scoped notifications cannot be duplicated.

CREATE UNIQUE INDEX IF NOT EXISTS uq_notifications_dedup_reference
    ON public.notifications (recipient_id, type, reference_type, reference_id)
    WHERE reference_type IS NOT NULL AND reference_id IS NOT NULL;
