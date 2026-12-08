# Deployment Guide — Render (Backend) & Vercel (Frontend)

This guide covers deploying the University Library Management System using **Supabase** (PostgreSQL + Auth), **Render** (Spring Boot REST API), and **Vercel** (Next.js App Router frontend).

---

## 1. Supabase Prerequisites

1. Create a Supabase project and note your Project Reference (`<project-ref>`).
2. In **Authentication → URL Configuration**:
   - **Site URL**: `https://<your-vercel-domain>`
   - **Redirect URLs**:
     - `https://<your-vercel-domain>/auth/callback`
     - `http://localhost:3000/auth/callback` (for local development)
3. Note the **Publishable / Anon Key** (safe for `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY`). Never place the `service_role` key, database password, or JWT secret in any `NEXT_PUBLIC_*` variable.
4. For Spring Boot's PostgreSQL connection (`SPRING_DATASOURCE_URL`), use the Supabase PostgreSQL JDBC URL with SSL enabled:
   ```text
   jdbc:postgresql://<supabase-db-host>:5432/postgres?sslmode=require
   ```
   *(If using Supabase's connection pooler on port `6543`, keep `?sslmode=require&prepareThreshold=0`.)*

---

## 2. Backend Deployment on Render

A Render Blueprint ([`render.yaml`](file:///Users/macbookairm2/Documents/Library-management/render.yaml)) and multi-stage [`backend/Dockerfile`](file:///Users/macbookairm2/Documents/Library-management/backend/Dockerfile) are included.

### Render Web Service Settings
- **Root Directory**: `backend`
- **Runtime**: `Docker` (uses `backend/Dockerfile`)
- **Health Check Path**: `/api/v1/health`

### Required Render Environment Variables
| Variable | Description / Format |
| :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `PORT` | `8080` (or Render-injected port) |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<host>:<port>/postgres?sslmode=require` |
| `SPRING_DATASOURCE_USERNAME` | Supabase PostgreSQL user |
| `SPRING_DATASOURCE_PASSWORD` | Supabase PostgreSQL password (secret) |
| `SUPABASE_URL` | `https://<project-ref>.supabase.co` |
| `SUPABASE_JWKS_URI` | `https://<project-ref>.supabase.co/auth/v1/.well-known/jwks.json` |
| `SUPABASE_JWT_ISSUER` | `https://<project-ref>.supabase.co/auth/v1` |
| `SUPABASE_JWT_AUDIENCE` | `authenticated` |
| `APP_CORS_ALLOWED_ORIGINS` | `https://<your-vercel-domain>` (comma-separated if multiple) |

Flyway migrations (`V1__init_schema.sql`, `V2__seed_data.sql`, `V3__notification_dedup_index.sql`) run automatically on startup when `SPRING_PROFILES_ACTIVE=prod`.

---

## 3. Frontend Deployment on Vercel

### Vercel Project Settings
- **Root Directory**: `frontend`
- **Framework Preset**: `Next.js` (also declared in [`frontend/vercel.json`](file:///Users/macbookairm2/Documents/Library-management/frontend/vercel.json))
- **Install Command**: `npm ci`
- **Build Command**: `npm run build`

### Required Vercel Environment Variables
| Variable | Description |
| :--- | :--- |
| `NEXT_PUBLIC_SUPABASE_URL` | `https://<project-ref>.supabase.co` |
| `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` | Supabase publishable/anon key |
| `NEXT_PUBLIC_API_BASE_URL` | `https://<your-render-service>.onrender.com` (no trailing slash) |

---

## 4. Post-Deployment Verification Checklist
1. Visit `https://<your-render-service>.onrender.com/api/v1/health` → expect `200 OK` JSON `{"status":"UP","service":"library-management",...}`.
2. Visit `https://<your-vercel-domain>/status` → verify all 3 `NEXT_PUBLIC_*` badges are green and Backend API Target reports `Healthy`.
3. Register a new student account, verify email via Supabase Auth, sign in, and confirm automatic provisioning to `/student`.
4. Promote an `ADMIN` or `LIBRARIAN` account directly in `public.profiles` (or via an existing `ADMIN` in `/staff/users`) to test staff/admin portals.
