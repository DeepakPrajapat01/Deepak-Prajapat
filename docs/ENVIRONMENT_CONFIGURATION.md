# Environment Variables & Secrets Configuration

This document defines the environment variable architecture for the **Developer Portfolio Platform** across **Local Development**, **Staging**, and **Production**.

---

## 1. Environment Files Overview & Git Policy

| File | Purpose | Tracked in Git? |
| --- | --- | --- |
| `.env.example` | Root template for Docker Compose & full-stack local setup | **Yes** (Commit) |
| `.env` | Local Docker Compose & full-stack secrets/config | **No** (Gitignored) |
| `backend/.env.example` | Backend-only Spring Boot template | **Yes** (Commit) |
| `backend/.env` | Backend-only local development variables | **No** (Gitignored) |
| `frontend/.env.example` | Frontend-only Next.js template | **Yes** (Commit) |
| `frontend/.env.local` | Frontend-only local development variables | **No** (Gitignored) |

> **Note:** In the `local` Spring profile (`application-local.yml`), Spring Boot automatically imports `backend/.env` and root `.env` via `spring.config.import` (with real OS environment variables taking precedence). In `prod` (`SPRING_PROFILES_ACTIVE=prod`), `.env` files are **never** loaded—all variables must come from your deployment environment or secret manager.

---

## 2. Complete Environment Variable Inventory

### A. Database & Connection Pool (PostgreSQL 16 + Flyway + HikariCP)

| Variable | Required? | Consumer | Default (`application.yml` / `local` / `prod`) | Purpose |
| --- | --- | --- | --- | --- |
| `POSTGRES_DB` | Required (Compose) | Docker Compose | `portfolio_db` | Database name initialized by `postgres:16-alpine` |
| `POSTGRES_USER` | Required (Compose) | Docker Compose | `portfolio_user` | Superuser/owner created in local PostgreSQL |
| `POSTGRES_PASSWORD` | Required (Compose) | Docker Compose | `change_me_local_only` | Password for local PostgreSQL container |
| `POSTGRES_PORT` | Optional (Compose) | Docker Compose | `5432` (`.env.example`: `5433`) | Host port mapped to container `5432` |
| `DB_HOST` | Required (`prod`) | Backend | `localhost` | PostgreSQL hostname |
| `DB_PORT` | Optional | Backend | `5433` (`local`), `5432` (`prod`) | PostgreSQL port |
| `DB_NAME` | Required (`prod`) | Backend | `portfolio_db` | PostgreSQL database name |
| `DB_USERNAME` | Required | Backend (JPA + Flyway) | `portfolio_user` (`local` only) | Database username used by Hibernate & Flyway |
| `DB_PASSWORD` | Required | Backend (JPA + Flyway) | None (must be set in `.env` or env var) | Database password used by Hibernate & Flyway |
| `DB_SSL_MODE` | Optional (`prod`) | Backend (`prod` profile) | `require` (`prod`) | PostgreSQL JDBC `sslmode` (`require`, `verify-full`, etc.) |
| `DB_POOL_MAX_SIZE` | Optional (`prod`) | Backend (`prod` profile) | `10` | HikariCP `maximum-pool-size` |
| `DB_POOL_MIN_IDLE` | Optional (`prod`) | Backend (`prod` profile) | `2` | HikariCP `minimum-idle` |
| `DB_POOL_CONNECTION_TIMEOUT` | Optional (`prod`) | Backend (`prod` profile) | `30000` | HikariCP `connection-timeout` (ms) |

### B. Spring Boot Runtime

| Variable | Required? | Consumer | Default | Purpose |
| --- | --- | --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Recommended | Backend | `local` | Active Spring profile (`local` or `prod`) |
| `SERVER_PORT` | Optional | Backend | `8080` | HTTP server port |
| `SHUTDOWN_TIMEOUT` | Optional | Backend | `20s` | Graceful shutdown timeout per phase |

### C. Security, Sessions, CORS & Rate Limiting

| Variable | Required? | Consumer | Default | Purpose |
| --- | --- | --- | --- | --- |
| `SESSION_COOKIE_NAME` | Optional | Backend | `PORTFOLIO_SESSION` | Server-managed HTTP session cookie name |
| `SESSION_TIMEOUT` | Optional | Backend | `30m` | HTTP session idle timeout |
| `SESSION_COOKIE_SECURE` | Required (`prod`: `true`) | Backend | `true` (`application.yml`), `false` (`local`) | Marks `PORTFOLIO_SESSION` & `XSRF-TOKEN` cookies `Secure` |
| `CORS_ALLOWED_ORIGINS` | Required (`prod`) | Backend | `http://localhost:3000` | Comma-separated allowed browser origins for `/api/v1/**` |
| `ADMIN_BOOTSTRAP_EMAIL` | Optional | Backend | `""` | Initial owner email (idempotent on first startup) |
| `ADMIN_BOOTSTRAP_PASSWORD` | Optional | Backend | `""` | Initial owner password (min 12 chars when set) |
| `ADMIN_BOOTSTRAP_DISPLAY_NAME` | Optional | Backend | `Portfolio Owner` | Initial owner display name |
| `LOGIN_RATE_LIMIT_MAX_ATTEMPTS` | Optional | Backend | `5` | Max login attempts per window |
| `LOGIN_RATE_LIMIT_WINDOW` | Optional | Backend | `15m` | Login rate-limit window |
| `INQUIRY_RATE_LIMIT_MAX_ATTEMPTS` | Optional | Backend | `5` | Max contact inquiry submissions per window |
| `INQUIRY_RATE_LIMIT_WINDOW` | Optional | Backend | `15m` | Inquiry rate-limit window |

### D. Frontend (Next.js 16)

| Variable | Required? | Consumer | Default | Purpose |
| --- | --- | --- | --- | --- |
| `NEXT_PUBLIC_APP_NAME` | Optional | Frontend (Client & SSR) | `Developer Portfolio Platform` | Public site/brand name |
| `NEXT_PUBLIC_API_BASE_URL` | Required (`prod`) | Frontend (Client & SSR) | `http://localhost:8080/api/v1` | Backend API base URL (baked at build time in Docker) |
| `NEXT_PUBLIC_SITE_URL` | Required (`prod`) | Frontend (Metadata/SEO) | `http://localhost:3000` | Canonical public frontend URL |

> **Security Rule:** Only `NEXT_PUBLIC_*` variables are exposed to browser JavaScript. Never place database credentials, `S3_SECRET_KEY`, or `ADMIN_BOOTSTRAP_PASSWORD` in `NEXT_PUBLIC_*` variables.

### E. Object Storage (MinIO locally / S3-compatible e.g. Cloudflare R2 in prod)

| Variable | Required? | Consumer | Default | Purpose |
| --- | --- | --- | --- | --- |
| `MINIO_API_PORT` | Optional (Compose) | Docker Compose | `9000` | Local MinIO S3 API port |
| `MINIO_CONSOLE_PORT` | Optional (Compose) | Docker Compose | `9001` | Local MinIO web console port |
| `S3_ENDPOINT` | Optional (`prod` if S3 used) | Backend | `""` (`http://localhost:9000` in `local`) | S3-compatible endpoint URL (e.g., R2 endpoint) |
| `S3_REGION` | Optional | Backend | `us-east-1` | S3 region (`auto` for Cloudflare R2) |
| `S3_BUCKET` | Optional | Backend | `portfolio-media` | Target object storage bucket |
| `S3_ACCESS_KEY` | Optional (`prod` if S3 used) | Backend, Compose | `""` (`minio_local_user` in `local`) | S3 access key ID |
| `S3_SECRET_KEY` | Optional (`prod` if S3 used) | Backend, Compose | `""` (`change_me_minio_local_only` in `local`) | S3 secret access key |
| `S3_PATH_STYLE_ACCESS` | Optional | Backend | `true` | Enables path-style S3 URLs (required for MinIO) |
| `S3_PUBLIC_BASE_URL` | Optional | Backend & Frontend (`next.config.ts`) | `""` | Public CDN/bucket URL for media & `images.remotePatterns` |
| `MEDIA_MAX_IMAGE_SIZE_BYTES` | Optional | Backend | `5242880` (5 MB) | Max uploaded image size |
| `MEDIA_MAX_DOCUMENT_SIZE_BYTES` | Optional | Backend | `10485760` (10 MB) | Max uploaded document size |

### F. Monitoring & Logging

| Variable | Required? | Consumer | Default | Purpose |
| --- | --- | --- | --- | --- |
| `LOG_LEVEL_ROOT` | Optional (`prod`) | Backend (`prod` profile) | `INFO` | Root logger level |
| `LOG_LEVEL_APP` | Optional (`prod`) | Backend (`prod` profile) | `INFO` | `com.portfolio` package logger level |

Actuator exposes only `/actuator/health` (including `/actuator/health/liveness` and `/actuator/health/readiness`) and `/actuator/info`. `show-details` is `always` in `local` and `when_authorized` in `prod`.

---

## 3. Environment Separation Strategy

### Local Development
- Uses `SPRING_PROFILES_ACTIVE=local` ([application-local.yml](file:///c:/Users/user/Downloads/Thepak/backend/src/main/resources/application-local.yml)).
- PostgreSQL 16 and MinIO run via Docker Compose (`docker-compose.yml`) using root `.env`.
- `SESSION_COOKIE_SECURE=false` allows HTTP cookies on `http://localhost:3000` / `http://localhost:8080`.
- `CORS_ALLOWED_ORIGINS=http://localhost:3000`.

### Staging
- Uses `SPRING_PROFILES_ACTIVE=prod` ([application-prod.yml](file:///c:/Users/user/Downloads/Thepak/backend/src/main/resources/application-prod.yml)) with a dedicated staging PostgreSQL 16 database and dedicated staging S3/R2 bucket.
- `DB_SSL_MODE=require`, `SESSION_COOKIE_SECURE=true`, HTTPS URLs (`https://staging.example.com`, `https://api-staging.example.com/api/v1`), and restricted `CORS_ALLOWED_ORIGINS=https://staging.example.com`.

### Production
- Uses `SPRING_PROFILES_ACTIVE=prod` with managed PostgreSQL 16 (`DB_SSL_MODE=require` or `verify-full`).
- Strong, unique credentials stored in your cloud provider's secret manager (never committed to Git).
- PostgreSQL is not exposed publicly on the internet (private VPC/internal network).
- `SESSION_COOKIE_SECURE=true`, `CORS_ALLOWED_ORIGINS=https://yourdomain.com`, and `NEXT_PUBLIC_API_BASE_URL` / `NEXT_PUBLIC_SITE_URL` set at Docker build time and runtime.

---

## 4. Generating Secure Secrets (Windows PowerShell)

Generate cryptographically random secrets in PowerShell:

```powershell
# Generate a 32-byte URL-safe secret (for DB_PASSWORD or ADMIN_BOOTSTRAP_PASSWORD)
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes) -replace '\+','-' -replace '/','_' -replace '='
```

---

## 5. Local Setup & Startup (Windows PowerShell)

### Step 1: Create local env files (if not already present)
```powershell
Copy-Item .env.example .env
Copy-Item backend\.env.example backend\.env
Copy-Item frontend\.env.example frontend\.env.local
```

### Step 2: Start PostgreSQL 16 & Local Object Storage (SILO) via Docker Compose
```powershell
docker compose up -d postgres minio minio-init
docker compose ps
```

- **Implementation:** `pgsty/silo:RELEASE.2026-12-07T07-00-00Z` (community-maintained, S3-compatible MinIO fork) is used for both `minio` (server) and `minio-init` (bucket initialization via bundled `mc` / `mcli`).
- **Endpoints:** S3 API runs on `http://localhost:9000` (`MINIO_API_PORT`) and the Web Console runs on `http://localhost:9001` (`MINIO_CONSOLE_PORT`).
- **Bucket Initialization:** Once `minio` passes its `mc ready local` health check, `minio-init` runs `mc alias set` and `mc mb --ignore-existing` using `S3_ACCESS_KEY`, `S3_SECRET_KEY`, and `S3_BUCKET` from root `.env`, persisting objects in the `portfolio_minio_data` named volume.

### Step 3: Load Backend Environment Variables & Run Spring Boot
```powershell
Get-Content backend\.env | Where-Object { $_ -and $_ -notmatch '^\s*#' } | ForEach-Object {
  $name, $value = $_ -split '=', 2
  [Environment]::SetEnvironmentVariable($name.Trim(), $value.Trim(), 'Process')
}
cd backend
.\mvnw.cmd spring-boot:run
```

### Step 4: Start Frontend (Next.js automatically reads `frontend/.env.local`)
```powershell
cd frontend
npm run dev
```

---

## 6. Deployment Platform Configuration

- **Backend container (`backend/Dockerfile`):** Inject `SPRING_PROFILES_ACTIVE=prod`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `DB_SSL_MODE=require`, `SESSION_COOKIE_SECURE=true`, `CORS_ALLOWED_ORIGINS`, and `S3_*` via your platform's secret manager.
- **Frontend container (`frontend/Dockerfile`):** Pass `NEXT_PUBLIC_APP_NAME`, `NEXT_PUBLIC_API_BASE_URL`, and `NEXT_PUBLIC_SITE_URL` as Docker `--build-arg` values during image build, plus `S3_PUBLIC_BASE_URL` if using external S3/R2 images with `next/image`.

---

## 7. Common Configuration Errors & Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Could not resolve placeholder 'DB_USERNAME'` | `backend/.env` was not exported into the shell | Run the PowerShell `SetEnvironmentVariable` loop before `.\mvnw.cmd` |
| `Connection refused` to `localhost:5432` | Docker Compose uses `POSTGRES_PORT=5433` while `DB_PORT` defaulted to `5432` | Ensure `DB_PORT=5433` matches `POSTGRES_PORT=5433` in `.env` and `backend/.env` |
| Login succeeds but `/auth/me` returns `401` over HTTP | `SESSION_COOKIE_SECURE=true` on local HTTP | Set `SESSION_COOKIE_SECURE=false` and `SPRING_PROFILES_ACTIVE=local` locally |
| CORS error in browser | `CORS_ALLOWED_ORIGINS` doesn't match frontend origin | Set `CORS_ALLOWED_ORIGINS` to exact frontend origin (no trailing slash) |
| `next/image` throws hostname error for S3 URLs | `S3_PUBLIC_BASE_URL` missing at build/runtime | Set `S3_PUBLIC_BASE_URL` to your CDN/bucket origin |
| `pull access denied for minio/minio` | Legacy Docker Hub `minio/minio` / `minio/mc` images were removed | Ensure `docker-compose.yml` uses `pgsty/silo:RELEASE.2026-12-07T07-00-00Z` and run `docker compose pull minio minio-init` |
| `minio-init` fails or bucket is missing | Credentials mismatch or `minio` not yet healthy | Verify `S3_ACCESS_KEY`, `S3_SECRET_KEY`, and `S3_BUCKET` in `.env`, then inspect `docker compose logs minio minio-init` |
