# First Admin Account Setup & Authentication Verification Guide

This guide explains how the first `ADMIN` account is registered, provisioned, promoted safely in Supabase PostgreSQL, and verified across the Next.js frontend and Spring Boot backend.

---

## 1. Registration & Email Confirmation Behavior

1. Start both servers locally (`cd backend && ./run-local.sh` on port `8080`, and `cd frontend && npm run dev` on port `3000`).
2. Open `http://localhost:3000/register` and create your first user account.
3. **Email Confirmation Behavior** (controlled in **Supabase Dashboard → Authentication → Providers → Email**):
   - **Confirm email enabled (default in Supabase)**: `signUp` does not create a session yet and redirects to `/verify-email`. Click the confirmation link sent to your inbox; Supabase redirects to `/auth/callback?next=/portal`, exchanges the verification code for a session, and forwards you to `/portal`.
   - **Confirm email disabled (local dev convenience)**: `signUp` returns an active session immediately, provisions the profile, and redirects to `/student`.
4. **Important**: Ensure `http://localhost:3000/auth/callback` (and your production Vercel `/auth/callback` URL) is listed under **Supabase Dashboard → Authentication → URL Configuration → Redirect URLs**.

---

## 2. Automatic `STUDENT` Profile Provisioning

- On first authenticated visit to `/portal`, `/account`, or immediately after sign-in/sign-up, the frontend calls `POST /api/v1/me/provision` with your Supabase Bearer JWT.
- Spring Boot (`ProfileService.provisionFromAuthenticatedUser`) extracts `id` (UUID) and `email` strictly from the verified JWT, checks `system_settings.allow_self_registration`, and **always** inserts the new `public.profiles` row with `role = 'STUDENT'`.
- Any `role` field in Supabase `user_metadata` is ignored by the backend.

---

## 3. Safely Promoting the First Account to `ADMIN`

Because self-registration can only create `STUDENT` accounts, promote your first registered user to `ADMIN` directly in PostgreSQL:

1. Open **Supabase Dashboard → SQL Editor**.
2. Verify the provisioned row exists:
   ```sql
   SELECT id, email, full_name, role, active
   FROM public.profiles
   ORDER BY created_at ASC;
   ```
3. Promote the specific account to `ADMIN` (replace with the email you registered):
   ```sql
   UPDATE public.profiles
   SET role = 'ADMIN',
       updated_at = NOW()
   WHERE email = 'your-admin-email@university.edu';
   ```
4. **Do not** grant roles via `auth.users.raw_user_meta_data` — `SupabaseJwtAuthenticationConverter` resolves authorities exclusively from `public.profiles.role`.

---

## 4. Verification Checklist

1. **Sign out & Sign in**: Sign out from `/student` and sign back in at `/login` with your promoted account.
2. **Role-based redirect**: `/portal` queries `GET /api/v1/me`, sees `role = "ADMIN"`, and redirects to `/staff` with Admin-only navigation visible (`User Management`, `System Settings`, `Reports & Audit`).
3. **Create Librarian / Student accounts**:
   - Register a second account at `/register` → verify it lands on `/student` and is denied access (`redirected` in UI / `403` in API) on `/staff` and `/api/v1/admin/users`.
   - As `ADMIN` on `/staff/users`, promote a staff member to `LIBRARIAN` → verify they can access `/staff`, `/staff/catalog`, `/staff/requests`, `/staff/circulation`, `/staff/overdue`, `/staff/students`, and `/staff/notifications`, while Admin-only routes (`/staff/users`, `/staff/settings`, `/staff/reports`) remain inaccessible.
4. **Session & Logout**:
   - Refreshing the browser preserves the Supabase session cookie.
   - Clicking **Sign out** clears the session; visiting `/portal`, `/student`, `/staff`, or `/account` redirects to `/login`.
