# Deployment and Operations

## 1. Environments

Keep configuration, databases, object-storage buckets, and credentials strictly separated across environments:

| Environment | Purpose | Spring Profile | `SESSION_COOKIE_SECURE` | Object Storage |
| :--- | :--- | :--- | :--- | :--- |
| **Local development** | Developer workstation iteration | `local` | `false` (HTTP `localhost`) | Local MinIO (`docker-compose.yml`) |
| **Staging / preview** | Pre-production release verification | `prod` (or unset) | `true` (HTTPS required) | Dedicated staging S3-compatible bucket |
| **Production** | Live public portfolio & admin CMS | `prod` (or unset) | `true` (HTTPS required) | Dedicated production S3-compatible bucket |

Never reuse production secrets or buckets in local or staging environments, and never bake secrets into Docker images.

---

## 2. Prerequisites

- **Java JDK 23** (with Maven Wrapper `backend/mvnw` / `backend/mvnw.cmd`)
- **Node.js 22 LTS** and **npm** (with `frontend/package-lock.json`)
- **PostgreSQL 16**
- **S3-compatible object storage** (MinIO for local development; managed S3-compatible provider in staging/production)
- **Docker** and **Docker Compose** (v2+)

---

## 3. Local Development

Use `docker-compose.yml` for local PostgreSQL 16 (`portfolio-postgres` on port `5433` by default) and MinIO (`portfolio-minio` on ports `9000`/`9001` with automatic `portfolio-media` bucket creation via `minio-init`).

1. Copy `.env.example` to `.env` at the repository root.
2. Start local dependencies:
   ```powershell
   docker compose up -d postgres minio minio-init
   docker compose config -q
   ```
3. Export `.env` variables into your shell (Spring Boot does not auto-load `.env`) and start the backend from `backend/`:
   ```powershell
   .\mvnw.cmd test
   .\mvnw.cmd spring-boot:run
   ```
4. Start the frontend from `frontend/`:
   ```powershell
   npm ci
   npm run lint
   npm run typecheck
   npm test
   npm run build
   npm run dev
   ```

---

## 4. Production Containerization

Multi-stage Dockerfiles are provided for both services:

- **Backend (`backend/Dockerfile`)**:
  - Build stage: `eclipse-temurin:23-jdk-alpine`, builds the Spring Boot executable JAR via `./mvnw -B -DskipTests package`.
  - Runtime stage: `eclipse-temurin:23-jre-alpine`, runs as non-root `appuser:appgroup`, exposes `8080`, enables container-aware JVM memory limits (`-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0`), and uses `server.shutdown: graceful` (`SHUTDOWN_TIMEOUT=20s`).
- **Frontend (`frontend/Dockerfile`)**:
  - Build stage: `node:22-alpine`, installs dependencies with `npm ci` and builds Next.js 16 with `output: "standalone"`.
  - Runtime stage: `node:22-alpine`, runs as non-root `nextjs:nextjs` (UID/GID `1001`), copies only `.next/standalone`, `.next/static`, and `public/`, and exposes `3000`.

### Build Commands (PowerShell / Bash)

```powershell
# Backend image
docker build -t portfolio-backend:latest ./backend

# Frontend image (NEXT_PUBLIC_* values are inlined at build time; never pass secrets here)
docker build `
  --build-arg NEXT_PUBLIC_APP_NAME="Developer Portfolio Platform" `
  --build-arg NEXT_PUBLIC_API_BASE_URL="https://api.example.com/api/v1" `
  --build-arg NEXT_PUBLIC_SITE_URL="https://example.com" `
  -t portfolio-frontend:latest ./frontend
```

---

## 5. Production Environment Configuration

### Backend Variables (Runtime)
- `SPRING_PROFILES_ACTIVE=prod` (must **not** be `local` in staging/production so `application-local.yml` dev defaults are not active)
- `SERVER_PORT=8080`, `SHUTDOWN_TIMEOUT=20s`
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `DB_SSL_MODE=require`
- `DB_POOL_MAX_SIZE=10`, `DB_POOL_MIN_IDLE=0`, `DB_POOL_MAX_LIFETIME=240000`, `DB_POOL_CONNECTION_TIMEOUT=30000`
- `SESSION_TIMEOUT=30m`, `SESSION_COOKIE_SECURE=true`
- `CORS_ALLOWED_ORIGINS=https://example.com` (comma-separated exact origins for `/api/v1/**`)
- `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD` (min 12 chars, required only on initial empty-DB bootstrap; remove or rotate after first bootstrap if desired), `ADMIN_BOOTSTRAP_DISPLAY_NAME`
- `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_PATH_STYLE_ACCESS`, `S3_PUBLIC_BASE_URL`
- `LOGIN_RATE_LIMIT_MAX_ATTEMPTS=5`, `LOGIN_RATE_LIMIT_WINDOW=15m`
- `INQUIRY_RATE_LIMIT_MAX_ATTEMPTS=5`, `INQUIRY_RATE_LIMIT_WINDOW=15m`

### Neon PostgreSQL Production Setup
1. **Create Neon Project:** Provision a PostgreSQL 16 project in Neon in the same cloud region as your Render backend service.
2. **Use the Direct Connection Endpoint:** From the Neon connection details, copy the **direct** hostname (`ep-<id>.<region>.aws.neon.tech`) rather than the `-pooler` (PgBouncer transaction-pooling) hostname. Flyway acquires session-level PostgreSQL advisory locks during migrations, which require a direct session connection, and HikariCP already manages application-side pooling.
3. **Configure Render Environment Variables:** Split the Neon connection string into individual variables (never hardcode or commit credentials):
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DB_HOST=<neon-direct-endpoint>`
   - `DB_PORT=5432`
   - `DB_NAME=<database-name>`
   - `DB_USERNAME=<neon-username>`
   - `DB_PASSWORD=<neon-password>`
   - `DB_SSL_MODE=require`
   - `DB_POOL_MAX_SIZE=10`
   - `DB_POOL_MIN_IDLE=0`
   - `DB_POOL_MAX_LIFETIME=240000`
4. **SSL Requirements:** `application-prod.yml` builds `jdbc:postgresql://${DB_HOST}:${DB_PORT:5432}/${DB_NAME}?sslmode=${DB_SSL_MODE:require}` so TLS is always enforced in production.
5. **HikariCP Tuning for Neon Auto-Suspend:** `minimum-idle: 0` allows Neon's Free Tier compute to scale to zero during inactivity, `max-lifetime: 240000` (4 minutes) recycles connections before Neon's ~5-minute idle suspension, and `connection-timeout: 30000` (30s) accommodates cold compute wake-up latency (~0.5–2s).
6. **Flyway & Hibernate Validation:** On startup, Flyway automatically validates and executes migrations `V1`–`V14` (`baseline-on-migrate: false`, `validate-on-migrate: true`), followed by Hibernate schema validation (`ddl-auto: validate`).
7. **Verify Connectivity:** Confirm `GET /actuator/health/readiness` returns HTTP `200` (`{"status":"UP"}`) and startup logs show Flyway migrating cleanly with zero failed checksums.
8. **Security Considerations:** Never disable `DB_SSL_MODE=require`, never commit `.env` files, and never expose database credentials in `NEXT_PUBLIC_*` frontend variables.

### Frontend Variables
- **Build-time public variables** (`NEXT_PUBLIC_APP_NAME`, `NEXT_PUBLIC_API_BASE_URL`, `NEXT_PUBLIC_SITE_URL`): exposed to browser code; never store credentials here.
- **Server-only optional variable**: `S3_PUBLIC_BASE_URL` (used in `next.config.ts` image remote patterns if configured).

---

## 6. Health, Readiness, and Observability

Spring Boot Actuator exposes only `health` and `info` over HTTP (`management.endpoints.web.exposure.include: health,info`):

| Probe / Endpoint | Purpose | Checks Included | Unauthenticated Response |
| :--- | :--- | :--- | :--- |
| `GET /actuator/health` | Aggregate health | Default groups | `200 OK` `{"status":"UP"}` |
| `GET /actuator/health/liveness` | Container liveness | `livenessState` only | `200 OK` `{"status":"UP"}` |
| `GET /actuator/health/readiness` | Traffic readiness | `readinessState`, `db` (PostgreSQL) | `200 OK` `{"status":"UP"}` |

- `management.endpoint.health.show-details: when_authorized` ensures anonymous callers never see database details, internal hostnames, or stack traces.
- Object storage (S3) is intentionally excluded from readiness/liveness so transient S3 outages do not trigger unnecessary container restarts.
- Container health checks:
  - Backend: `wget` against `/actuator/health/readiness` every `30s` (`--start-period=45s`, `--timeout=5s`, `--retries=3`).
  - Frontend: `node` `fetch` against `/robots.txt` every `30s` (`--start-period=30s`, `--timeout=5s`, `--retries=3`).
- Structured console logs include ISO-8601 UTC timestamps, log level, and `[correlationId]` (`X-Correlation-Id`). Never log passwords, session cookies, CSRF tokens, or private inquiry message bodies.

---

## 7. CI Workflow (`.github/workflows/ci.yml`)

Triggered on `pull_request` and `push` to `main` with least-privilege `contents: read` permissions:

1. **`backend`**: Sets up Temurin JDK 23, starts a PostgreSQL 16 service container, and runs `./mvnw -B clean package` (executing all unit tests, PostgreSQL integration tests, and Flyway `V1`–`V12` migrations against a clean database).
2. **`frontend`**: Sets up Node.js 22, runs `npm ci`, `npm run lint`, `npm run typecheck`, `npm test`, and `npm run build`.
3. **`docker`**: Validates multi-stage Docker builds for both `backend/Dockerfile` and `frontend/Dockerfile` (`push: false`).
4. **`security-scan`**: Runs `npm audit --omit=dev --audit-level=high` and `aquasecurity/trivy-action` (`vuln,secret`, `HIGH,CRITICAL`).

CI never deploys to staging/production or pushes production images automatically.

---

## 8. Database Migration and Deployment Strategy

Existing Flyway migrations (`V1` through `V12`) run automatically on backend startup (`spring.flyway.enabled: true`, `baseline-on-migrate: false`, `spring.jpa.hibernate.ddl-auto: validate`).

### Recommended Release Sequence
1. **Build immutable artifacts** (backend JAR/image and frontend standalone image) from the verified commit.
2. **Verify CI** passes all tests, lint, typecheck, Docker build, and security scans.
3. **Take a pre-release PostgreSQL backup** before applying schema changes.
4. **Ensure backward-compatible migrations**: Flyway migrations are **not** automatically reversible. Follow expand-and-contract practices (additive columns/tables first; defer destructive drops to a later release after old application instances are retired).
5. **Deploy backend and frontend**; wait for `/actuator/health/readiness` (`200 OK`) and frontend `/robots.txt` (`200 OK`).
6. **Run the Staging Smoke-Test Checklist** and monitor logs for errors.
7. **Rollback / Recovery**:
   - If the new release has an application bug and the migration was backward-compatible, roll back the container image tag to the previous release.
   - If a migration introduced an incompatible schema change, prefer a **forward-fix migration** (`V13__...`) or restore the pre-release `pg_dump` backup into a clean/restored database. Never run `flyway:clean` or `flyway:repair` blindly on production data.

---

## 9. Backup and Restore Procedures

### PostgreSQL
- **Automated Backup Strategy**: Schedule daily automated logical backups (`pg_dump` custom format) plus point-in-time WAL archiving if supported by your managed PostgreSQL host.
- **Backup Command**:
  ```bash
  pg_dump -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d "$DB_NAME" -Fc -f "portfolio_db_$(date -u +%Y%m%dT%H%M%SZ).dump"
  ```
- **Retention & Storage**: Store encrypted backups off-host with restricted IAM access (e.g., 30 days daily, 12 weeks weekly).
- **Restore Procedure (into a separate verification/recovery database)**:
  ```bash
  createdb -h "$RESTORE_HOST" -p "$RESTORE_PORT" -U "$RESTORE_USER" portfolio_restore_db
  pg_restore -h "$RESTORE_HOST" -p "$RESTORE_PORT" -U "$RESTORE_USER" -d portfolio_restore_db --no-owner --role="$RESTORE_USER" portfolio_db_backup.dump
  ```
- **Post-Restore Verification**: Confirm `flyway_schema_history` shows `V12` `success = true`, verify row counts across `admin_users`, `projects`, `blog_posts`, `media_assets`, `resume_assets`, and `inquiries`, and run the backend against the restored database in read-only/staging mode.
- **Proposed Operational Targets** *(proposals only, not SLA guarantees)*:
  - **Proposed RPO**: <= 24 hours (with daily `pg_dump`) or <= 15 minutes (with managed WAL/PITR).
  - **Proposed RTO**: <= 1 hour for restoring database + redeploying immutable containers.

### Object Storage (S3-Compatible)
- **Versioning & Backups**: Enable bucket versioning and server-side encryption (SSE-S3 or KMS) on the production bucket. Configure lifecycle rules to retain non-current object versions for at least 30 days.
- **Access & Isolation**: Keep the bucket private by default (`Block Public Access` enabled). The backend serves public media through `/api/v1/public/media/{id}/content` and current public resume through `/api/v1/public/resume` while enforcing `PUBLIC` / `is_current_public` checks in PostgreSQL. Private media and non-current resumes are never exposed publicly.
- **DB-Object Consistency During Recovery**: Always restore PostgreSQL and object storage to matching timestamps where possible. Because `media_assets` stores `storage_key` references, verify that all `READY` `media_assets` rows have corresponding objects in the bucket before serving traffic.

---

## 10. Staging Verification & Smoke-Test Checklist

Track verification status explicitly: **Locally verified**, **Container-build verified**, **CI verified**, **Staging verified**, or **Not yet verified**.

| # | Check | How to Verify | Expected Result |
| :- | :--- | :--- | :--- |
| 1 | Backend liveness & readiness | `GET /actuator/health/liveness`, `GET /actuator/health/readiness` | `200 OK` with `{"status":"UP"}` and no `components` leaked anonymously |
| 2 | Frontend availability | `GET /` on frontend URL | `200 OK` rendered portfolio homepage |
| 3 | DB connectivity & migrations | Inspect startup logs / `flyway_schema_history` | All `V1`–`V12` migrations applied, `ddl-auto: validate` passes |
| 4 | Public profile & homepage | `GET /api/v1/public/profile`, visit `/` & `/about` | `200 OK`, public profile/skills/education/experience/social links rendered |
| 5 | Published projects & blog | Visit `/projects`, `/projects/{slug}`, `/blog`, `/blog/{slug}` | Only `PUBLISHED` items visible; drafts/archived return `404` |
| 6 | Sitemap & robots.txt | `GET /sitemap.xml`, `GET /robots.txt` | Valid XML with canonical URLs; `/admin` & `/login` disallowed |
| 7 | Public media delivery | `GET /api/v1/public/media/{id}/content` | `200 OK` with `PUBLIC` `READY` image bytes |
| 8 | Current public resume | `GET /api/v1/public/resume` | `200 OK` PDF download (or `404` if none set) |
| 9 | Contact inquiry submission | `POST /api/v1/public/inquiries` (and test >5 requests) | `201 Created` safe confirmation; 6th rapid request returns `429` + `Retry-After` |
| 10 | Admin login & logout | `GET /api/v1/auth/csrf`, `POST /api/v1/auth/login`, `POST /api/v1/auth/logout` | `200 OK` login sets `PORTFOLIO_SESSION`; logout invalidates session |
| 11 | CSRF protection | `POST /api/v1/admin/**` without `X-XSRF-TOKEN` | `403 Forbidden` ProblemDetail |
| 12 | Admin authorization | Unauthenticated `GET /api/v1/admin/inquiries` | `401 Unauthorized` ProblemDetail |
| 13 | Private asset isolation | `GET /api/v1/public/media/{privateId}/content` | `404 Not Found` |
| 14 | Secure cookie attributes | Inspect `Set-Cookie` on login over HTTPS | `HttpOnly; SameSite=Lax; Secure` present on `PORTFOLIO_SESSION` |
| 15 | HTTPS & CORS | Browser request from allowed vs disallowed `Origin` | Allowed origin succeeds; disallowed origin blocked (`403`) |
| 16 | Logs & error monitoring | Inspect container stdout logs | JSON/structured format with `[correlationId]`, zero secrets/passwords logged |

---

## 11. Troubleshooting & Known Limitations

- **Flyway / `ddl-auto: validate` startup failure**: Verify PostgreSQL 16 is reachable (`DB_HOST`, `DB_PORT`, `DB_NAME`, credentials) and no manual out-of-band schema changes conflict with `V1`–`V12`.
- **`NEXT_PUBLIC_*` changes not reflected**: Rebuild the frontend Docker image with updated `--build-arg` values because Next.js inlines `NEXT_PUBLIC_*` at build time.
- **403 on admin POST/PUT/DELETE**: Ensure `GET /api/v1/auth/csrf` was called and `X-XSRF-TOKEN` matches the `XSRF-TOKEN` cookie, and `CORS_ALLOWED_ORIGINS` matches the frontend origin.
- **Known Limitations**:
  - Current in-memory login and inquiry rate limiters are process-local. A single backend replica provides consistent enforcement; running multiple backend replicas requires shared rate-limit state or distributed coordination. Session affinity (sticky sessions) does not solve rate-limiter consistency across replicas.
  - Automated backend media/resume tests mock `ObjectStorageService`; live S3/MinIO upload/download must be verified during staging smoke testing.
