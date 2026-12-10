# Developer Portfolio Platform

A full-stack personal branding, portfolio, publishing, and inquiry management platform built as a Spring Boot modular monolith with a Next.js (App Router) frontend.

## Repository Structure

- `backend/` — Spring Boot 3.5.x (Java 23, Maven, PostgreSQL, Flyway, Actuator)
- `frontend/` — Next.js 16 (App Router, TypeScript strict mode, Tailwind CSS)
- `developer-portfolio-platform-docs/` — Product, architecture, security, data model, and roadmap documentation
- `docker-compose.yml` — Local PostgreSQL 16 and MinIO (S3-compatible object storage) services

## Prerequisites

- **Java JDK 23** (with `JAVA_HOME` set to your JDK 23 directory and `%JAVA_HOME%\bin` ahead of any `Oracle\Java\javapath` entry in `PATH`)
- **Node.js** (v20+ / v24 LTS) and **npm**
- **Docker Desktop** (running) and **Docker Compose**

Verify Java 23 and the Maven Wrapper before starting (from `backend/`):

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
.\mvnw.cmd -v
```

## Local Setup

### 1. Environment configuration

Copy the example environment file at the repository root:

```powershell
Copy-Item .env.example .env
```

`.env.example` configures `POSTGRES_PORT=5433` and `DB_PORT=5433` by default to avoid conflicts if a local PostgreSQL service is already using `5432`.

### 2. Start Docker Desktop and PostgreSQL 16

Ensure **Docker Desktop** is running, then start the PostgreSQL 16 container from the repository root (Docker Compose reads `.env` automatically):

```powershell
docker compose up -d postgres minio minio-init
docker compose ps
```

MinIO API runs on `http://localhost:9000` (console on `http://localhost:9001`), and `minio-init` automatically creates the `portfolio-media` bucket using credentials from `.env`.

### 3. Run the backend (automatic `.env` loading in `local` profile)

The `local` Spring profile ([application-local.yml](backend/src/main/resources/application-local.yml)) automatically imports `backend/.env` and root `.env` via `spring.config.import`, and defaults `DB_PORT` to `5433` so it connects to `portfolio-postgres` rather than any other PostgreSQL service on port `5432`.

From `backend/` in any fresh PowerShell terminal:

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

> **Note:** In `prod` (`SPRING_PROFILES_ACTIVE=prod`), `.env` files are **never** imported; all `DB_*` and `S3_*` variables must be injected by your deployment platform or secret manager.

#### Troubleshooting PostgreSQL Authentication

If you ever see `FATAL: password authentication failed for user "portfolio_user"`:
1. Confirm `portfolio-postgres` is running on port `5433` (`docker ps`).
2. Confirm `DB_PORT=5433` and `DB_PASSWORD` in `.env` (and `backend/.env` if present) match `POSTGRES_PASSWORD` used when `portfolio_postgres_data` was initialized — **do not delete the Docker volume**.
3. Ensure no stale `DB_PORT` or `DB_PASSWORD` environment variable is exported in your current shell overriding `.env`.

#### Initial Owner Provisioning (No Default Credentials)

No default admin credentials exist in source code. To provision the single owner account on first startup, set `ADMIN_BOOTSTRAP_EMAIL` and `ADMIN_BOOTSTRAP_PASSWORD` (minimum 12 characters) in `.env` and export them into your shell before starting the backend:

- `ADMIN_BOOTSTRAP_EMAIL=owner@example.com`
- `ADMIN_BOOTSTRAP_PASSWORD=<strong-password-min-12-chars>`
- `ADMIN_BOOTSTRAP_DISPLAY_NAME=Portfolio Owner`

Provisioning is idempotent: once an owner account exists in `admin_users`, subsequent startups skip bootstrap without overwriting or duplicating the account.

#### Authentication, Cookies, and CSRF

- Session cookie: `PORTFOLIO_SESSION` (`HttpOnly`, `SameSite=Lax`, `Secure` controlled by `SESSION_COOKIE_SECURE`, default `false` for local HTTP and `true` for production HTTPS).
- CSRF protection: enabled via `XSRF-TOKEN` cookie and `X-XSRF-TOKEN` header. Call `GET /api/v1/auth/csrf` to obtain the CSRF token before `POST /api/v1/auth/login`, `POST /api/v1/auth/logout`, or state-changing `/api/v1/admin/**` requests.

On startup, Flyway automatically runs migrations from `classpath:db/migration` against PostgreSQL.

Health & readiness endpoints:

- `http://localhost:8080/actuator/health`
- `http://localhost:8080/actuator/health/readiness`

### 4. Run the frontend

From `frontend/`:

```powershell
npm install
npm run lint
npm run typecheck
npm run build
npm run dev
```

Frontend URL:

- `http://localhost:3000`

## Production Docker Builds & Deployment

Production multi-stage Dockerfiles are provided at `backend/Dockerfile` and `frontend/Dockerfile` (running as non-root users with container health checks).

```powershell
# Build backend image
docker build -t portfolio-backend:latest ./backend

# Build frontend standalone image
docker build `
  --build-arg NEXT_PUBLIC_APP_NAME="Developer Portfolio Platform" `
  --build-arg NEXT_PUBLIC_API_BASE_URL="https://api.example.com/api/v1" `
  --build-arg NEXT_PUBLIC_SITE_URL="https://example.com" `
  -t portfolio-frontend:latest ./frontend
```

For production environment separation (`SPRING_PROFILES_ACTIVE=prod`, `SESSION_COOKIE_SECURE=true`, `CORS_ALLOWED_ORIGINS`), Neon PostgreSQL setup (direct endpoint, SSL, HikariCP pool tuning), CI workflow details (`.github/workflows/ci.yml`), database migration/rollback strategy, backup/restore procedures, and the staging smoke-test checklist, see [DEPLOYMENT_AND_OPERATIONS.md](developer-portfolio-platform-docs/DEPLOYMENT_AND_OPERATIONS.md).

### Production Database (Neon PostgreSQL)

Set `SPRING_PROFILES_ACTIVE=prod` and configure Neon's **direct** endpoint (not the `-pooler` endpoint, so Flyway session advisory locks work reliably) with SSL enabled:

```text
SPRING_PROFILES_ACTIVE=prod
DB_HOST=<neon-direct-endpoint>
DB_PORT=5432
DB_NAME=<database-name>
DB_USERNAME=<neon-username>
DB_PASSWORD=<neon-password>
DB_SSL_MODE=require
DB_POOL_MAX_SIZE=10
DB_POOL_MIN_IDLE=0
DB_POOL_MAX_LIFETIME=240000
```

Local Docker Compose PostgreSQL (`portfolio-postgres` on port `5433`) and `application-local.yml` remain unaffected.
