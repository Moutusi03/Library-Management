-- University Library Management System — Safe Non-Secret Seed Data (Flyway V2)
-- Note: No fake auth.users or hardcoded credentials are created here.

-- Default system settings (14-day loan duration, max 3 active loans per student)
INSERT INTO public.system_settings (
    id,
    default_loan_days,
    max_active_loans_per_student,
    allow_self_registration
)
VALUES (1, 14, 3, TRUE)
ON CONFLICT (id) DO NOTHING;

-- Baseline academic categories
INSERT INTO public.categories (name, slug, description)
VALUES
    ('Computer Science & Software', 'computer-science', 'Algorithms, systems, software engineering, and artificial intelligence.'),
    ('Mathematics & Statistics', 'mathematics', 'Pure and applied mathematics, probability, and statistical modeling.'),
    ('Engineering & Technology', 'engineering', 'Electrical, mechanical, civil, and industrial engineering references.'),
    ('Natural Sciences', 'natural-sciences', 'Physics, chemistry, biology, and environmental sciences.'),
    ('Literature & Humanities', 'literature-humanities', 'World literature, history, philosophy, and linguistics.'),
    ('Business & Economics', 'business-economics', 'Microeconomics, macroeconomics, finance, and management.'),
    ('Law & Social Sciences', 'law-social-sciences', 'Constitutional law, sociology, political science, and psychology.'),
    ('Reference & General', 'reference-general', 'Dictionaries, encyclopedias, research methodology, and academic writing.')
ON CONFLICT (slug) DO NOTHING;
