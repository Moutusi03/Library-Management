#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ ! -f ".env" ]]; then
  echo "Error: backend/.env not found."
  echo "Copy backend/.env.example to backend/.env and fill in your PostgreSQL and Supabase values:"
  echo "  cp .env.example .env"
  exit 1
fi

set -a
# shellcheck disable=SC1091
source ".env"
set +a

missing=()
[[ -z "${SPRING_DATASOURCE_URL:-}" ]] && missing+=("SPRING_DATASOURCE_URL")
[[ -z "${SPRING_DATASOURCE_USERNAME:-}" ]] && missing+=("SPRING_DATASOURCE_USERNAME")
[[ -z "${SPRING_DATASOURCE_PASSWORD:-}" ]] && missing+=("SPRING_DATASOURCE_PASSWORD")

if [[ -z "${SUPABASE_JWT_SECRET:-}" && -z "${SUPABASE_URL:-}" ]]; then
  [[ -z "${SUPABASE_JWKS_URI:-}" ]] && missing+=("SUPABASE_URL or SUPABASE_JWKS_URI")
  [[ -z "${SUPABASE_JWT_ISSUER:-}" ]] && missing+=("SUPABASE_URL or SUPABASE_JWT_ISSUER")
fi

if (( ${#missing[@]} > 0 )); then
  echo "Error: Missing required environment variable(s) in backend/.env:"
  for var in "${missing[@]}"; do
    echo "  - $var"
  done
  exit 1
fi

echo "Starting Spring Boot backend (profile=${SPRING_PROFILES_ACTIVE:-local}, port=${PORT:-8080})..."
exec ./mvnw spring-boot:run
