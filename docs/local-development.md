# Local Development & Frontend/Backend Integration Guide

## 1. Environment Variables

### Backend (`backend/.env`)
1. `backend/.env` is already created from `backend/.env.example` and is Git-ignored via `backend/.gitignore` and `.gitignore`.
2. Fill in the required values in `backend/.env`:
   - **PostgreSQL Connection** (from **Supabase Dashboard → Project Settings → Database → Connection string (JDBC)**, or your local PostgreSQL instance):
     - `SPRING_DATASOURCE_URL`: e.g. `jdbc:postgresql://<host>:5432/postgres?sslmode=require` (for Supabase) or `jdbc:postgresql://localhost:5432/library_management` (local PostgreSQL).
     - `SPRING_DATASOURCE_USERNAME`: Database user (e.g. `postgres` or Supabase pooler user).
     - `SPRING_DATASOURCE_PASSWORD`: Database password.
   - **Supabase Auth JWT Verification** (from **Supabase Dashboard → Project Settings → API**):
     - `SUPABASE_URL`: Project URL (`https://<project-ref>.supabase.co`). When set, Spring Boot automatically derives `SUPABASE_JWKS_URI` and `SUPABASE_JWT_ISSUER` if they are left blank.
     - `SUPABASE_JWKS_URI`: Optional explicit override (`https://<project-ref>.supabase.co/auth/v1/.well-known/jwks.json`).
     - `SUPABASE_JWT_ISSUER`: Optional explicit override (`https://<project-ref>.supabase.co/auth/v1`).
     - `SUPABASE_JWT_AUDIENCE`: `authenticated` (default).
   - **Server & CORS**:
     - `SPRING_PROFILES_ACTIVE`: `local` (default).
     - `PORT`: `8080` (default).
     - `APP_CORS_ALLOWED_ORIGINS`: `http://localhost:3000` (default).

### Frontend (`frontend/.env.local`)
1. Copy `frontend/.env.example` to `frontend/.env.local` (or edit the existing `frontend/.env.local`, which is Git-ignored via `frontend/.gitignore`).
2. Fill in the three public variables:
   - `NEXT_PUBLIC_SUPABASE_URL`: Found in **Supabase Dashboard → Project Settings → API → Project URL** (e.g. `https://<project-ref>.supabase.co`).
   - `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY`: Found in **Supabase Dashboard → Project Settings → API → Project API keys** (use the **Publishable** or **anon public** key; never use `service_role`).
   - `NEXT_PUBLIC_API_BASE_URL`: Set to your local Spring Boot backend URL (`http://localhost:8080`, with no trailing slash).
3. **Important**: Restart the Next.js development server (`npm run dev`) after creating or modifying `frontend/.env.local` so Next.js reloads the environment variables.

---

## 2. Exact Local Run Commands & Ports

| Service | Port | Start Command |
| :--- | :--- | :--- |
| **Spring Boot Backend** | `8080` | `cd backend && ./run-local.sh` |
| **Next.js Frontend** | `3000` | `cd frontend && npm install && npm run dev` |

`backend/run-local.sh` automatically loads and exports `backend/.env`, validates that required database and Supabase variables are non-empty, and starts Spring Boot with `./mvnw spring-boot:run`.

### Verification Commands
```bash
# Backend full test suite & production JAR
cd backend
./mvnw clean package

# Frontend lint & production build
cd frontend
npm run lint
npm run build
```

---

## 3. Troubleshooting
- **`Error: Missing required environment variable(s) in backend/.env`**: Open `backend/.env` and ensure `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and `SUPABASE_URL` (or `SUPABASE_JWKS_URI` + `SUPABASE_JWT_ISSUER`) are non-empty.
- **PostgreSQL SSL / Connection Error against Supabase**: Ensure `?sslmode=require` is appended to `SPRING_DATASOURCE_URL`. If using Supabase's transaction pooler on port `6543`, use `?sslmode=require&prepareThreshold=0`.
- **401 Unauthorized on `/api/v1/**`**: Verify `SUPABASE_URL` (or `SUPABASE_JWT_ISSUER` and `SUPABASE_JWKS_URI`) in `backend/.env` matches the same Supabase project as `NEXT_PUBLIC_SUPABASE_URL` in `frontend/.env.local`.
- **CORS Error in Browser**: Confirm `APP_CORS_ALLOWED_ORIGINS=http://localhost:3000` in `backend/.env` and restart `./run-local.sh`.

---

## 4. Integration Architecture Summary
- **Auth & Token Forwarding**: Frontend authenticates users via Supabase Auth (`@supabase/ssr` + `@supabase/supabase-js`) and forwards `Authorization: Bearer <access_token>` to Spring Boot `/api/v1/**` via `apiFetch`.
- **401 Refresh & 403 Handling**: On `401` in the browser, `apiFetch` attempts a single `supabase.auth.refreshSession()` and retries; if refresh fails, it signs out and redirects to `/login?error=session_expired`. `403` responses surface clear permission error messages.
- **Role Resolution**: Frontend never trusts client-side role metadata; `getAuthenticatedPortalContext()` and `requirePortalRole()` resolve roles from `GET /api/v1/me` (or `POST /api/v1/me/provision` on first login).
