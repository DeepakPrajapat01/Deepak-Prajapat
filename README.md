# Developer Portfolio Platform

A full-stack personal branding, portfolio, publishing, and inquiry management platform built with **Java 23, Spring Boot 3.5, Next.js 16, and PostgreSQL 16**.

The application follows a **modular monolith architecture** with a secure backend, modern frontend, session-based authentication, version-controlled database migrations, and S3-compatible media storage.

---

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Repository Structure](#repository-structure)
- [Prerequisites](#prerequisites)
- [Local Development](#local-development)
- [Environment Configuration](#environment-configuration)
- [Database Management](#database-management)
- [Security Architecture](#security-architecture)
- [Media Storage](#media-storage)
- [Testing](#testing)
- [Production Deployment](#production-deployment)
- [Security Guidelines](#security-guidelines)
- [Documentation](#documentation)
- [License](#license)

---

## Overview

Developer Portfolio Platform is a centralized platform for managing a professional developer identity and publishing technical content.

It combines:

1. A public-facing portfolio website.
2. A protected administrative dashboard.
3. A Spring Boot REST API.
4. A PostgreSQL database.
5. S3-compatible media storage.

The platform allows its owner to manage professional information, showcase projects, organize technical skills, publish articles, and manage portfolio content through an administrative interface.

---

## Features

### Public Portfolio

- Professional profile and biography.
- Technical skills and proficiency categories.
- Project showcase.
- Published technical articles.
- Media and image delivery.
- Professional contact and inquiry functionality.

### Administrative Dashboard

- Secure administrator authentication.
- Profile management.
- Skills management.
- Project management.
- Blog content management.
- Media upload and management.
- Content publishing lifecycle.
- Administrative access controls.

### Backend Capabilities

- RESTful API architecture.
- Versioned API endpoints.
- Modular business domains.
- PostgreSQL persistence.
- Flyway database migrations.
- Structured API error responses using RFC 9457.
- Health and readiness monitoring.

---

## Technology Stack

### Backend

| Technology | Purpose |
|---|---|
| Java 23 | Programming language |
| Spring Boot 3.5.x | Backend framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Data persistence |
| Hibernate | ORM |
| PostgreSQL 16 | Relational database |
| Flyway | Database migrations |
| Maven | Build automation |
| Spring Boot Actuator | Application monitoring |
| AWS SDK for Java v2 | S3-compatible storage integration |

### Frontend

| Technology | Purpose |
|---|---|
| Next.js 16 | React framework |
| React 19 | UI development |
| TypeScript | Type safety |
| Tailwind CSS 4 | Styling |
| Next.js App Router | Routing and rendering |

### Infrastructure

| Technology | Purpose |
|---|---|
| Docker | Containerization |
| Docker Compose | Local infrastructure |
| MinIO | Local object storage |
| Neon PostgreSQL | Production database |
| Backblaze B2 | Production object storage |
| Vercel | Frontend hosting |
| Render | Backend hosting |
| GitHub Actions | CI workflows |

---

## Architecture

The application follows a modular monolith architecture.

### Backend

- Modular business-domain organization.
- Separation of controllers, services, repositories, and entities.
- REST API versioning under `/api/v1`.
- Centralized exception handling.
- PostgreSQL persistence using Spring Data JPA.
- Database schema management using Flyway.
- Session-based authentication.
- Role-based authorization.

### Frontend

- Next.js App Router.
- TypeScript strict mode.
- Server-side rendering where appropriate.
- Public and administrative application routes.
- Centralized API client.
- Same-origin API proxy for backend communication.
- Protected administrative workflows.

### Deployment Architecture

```text
             Visitors
                |
                v
        Next.js Frontend
             Vercel
                |
                v
       Spring Boot Backend
             Render
           /       \
          v         v
    PostgreSQL    Object Storage
      Neon         Backblaze B2
```

---

## Repository Structure

```text
developer-portfolio-platform/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   │       └── db/migration/
│   │   └── test/
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── app/
│   │   ├── components/
│   │   └── lib/
│   ├── Dockerfile
│   ├── next.config.ts
│   └── package.json
│
├── developer-portfolio-platform-docs/
│
├── .github/
│   └── workflows/
│
├── docker-compose.yml
├── .env.example
└── README.md
```

---

## Prerequisites

| Requirement | Version |
|---|---|
| Java JDK | 23 |
| Node.js | 20.9+ |
| npm | Compatible version |
| Docker Desktop | Latest stable |
| Docker Compose | Included with Docker Desktop |
| Git | Latest stable |

Verify Java:

```powershell
java -version
```

Verify Maven:

```powershell
cd backend
.\mvnw.cmd -v
```

---

## Local Development

### 1. Clone the Repository

```bash
git clone <YOUR_REPOSITORY_URL>
cd <YOUR_REPOSITORY_DIRECTORY>
```

### 2. Configure Local Environment

Create your local environment file:

```powershell
Copy-Item .env.example .env
```

Configure the required local development variables.

**Important:** `.env` is a local configuration file and must never be committed to Git.

### 3. Start Infrastructure

Start the local PostgreSQL and MinIO services:

```bash
docker compose up -d postgres minio minio-init
```

Verify the containers:

```bash
docker compose ps
```

Local services:

| Service | Address |
|---|---|
| PostgreSQL | `localhost:5433` |
| MinIO API | `localhost:9000` |
| MinIO Console | `localhost:9001` |

### 4. Start Backend

```powershell
cd backend

.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Backend API base path:

```text
/api/v1
```

The local Spring profile imports the supported local environment files.

Production configuration must be provided through the deployment platform's environment-variable management system.

### 5. Start Frontend

Open another terminal:

```bash
cd frontend

npm install
npm run dev
```

Access the local application:

```text
http://localhost:3000
```

---

## Environment Configuration

The application uses environment-specific configuration.

### Backend Configuration

The backend requires configuration for:

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | Spring environment |
| `DB_HOST` | Database hostname |
| `DB_PORT` | Database port |
| `DB_NAME` | Database name |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `DB_SSL_MODE` | Database SSL configuration |
| `S3_ENDPOINT` | Object storage endpoint |
| `S3_REGION` | Storage region |
| `S3_BUCKET` | Storage bucket |
| `S3_ACCESS_KEY` | Storage access credential |
| `S3_SECRET_KEY` | Storage secret credential |
| `S3_PATH_STYLE_ACCESS` | S3 path-style configuration |
| `SESSION_COOKIE_SECURE` | Secure session cookie configuration |
| `CORS_ALLOWED_ORIGINS` | Permitted frontend origins |

### Frontend Configuration

| Variable | Purpose |
|---|---|
| `NEXT_PUBLIC_APP_NAME` | Public application name |
| `NEXT_PUBLIC_API_BASE_URL` | Public API base path |
| `NEXT_PUBLIC_SITE_URL` | Public website URL |
| `BACKEND_API_BASE_URL` | Server-side backend API address |

**Important security distinction:**

Variables prefixed with `NEXT_PUBLIC_` may be exposed to browser-side code.

Never place passwords, access keys, secret tokens, or private backend credentials in `NEXT_PUBLIC_` variables.

`BACKEND_API_BASE_URL` must remain server-side.

---

## Database Management

The application uses PostgreSQL 16 with Spring Data JPA and Flyway.

Database migrations are maintained under:

```text
backend/src/main/resources/db/migration/
```

Migration naming convention:

```text
V1__description.sql
V2__description.sql
V3__description.sql
```

Flyway applies versioned migrations during application startup.

### Database Security Practices

- Use separate credentials for local and production environments.
- Require encrypted database connections in production.
- Restrict database access to trusted application services.
- Never expose database credentials in source code.
- Use least-privilege database accounts.
- Maintain backups before production schema changes.
- Introduce schema modifications through new migration files.

---

## Security Architecture

Security is implemented using Spring Security and server-managed HTTP sessions.

### Authentication

The application uses session-based authentication rather than storing authentication tokens in browser local storage.

| Component | Configuration |
|---|---|
| Authentication | Server-managed HTTP sessions |
| Session cookie | `PORTFOLIO_SESSION` |
| HttpOnly | Enabled |
| Secure | Enabled in production |
| SameSite | Lax |
| Password hashing | BCrypt |
| CSRF protection | Enabled |
| CSRF cookie | `XSRF-TOKEN` |
| CSRF header | `X-XSRF-TOKEN` |

### CSRF Protection

State-changing requests require a valid CSRF token.

The authentication flow uses:

```http
GET /api/v1/auth/csrf
```

The returned CSRF token must be included in the `X-XSRF-TOKEN` request header when performing protected state-changing operations.

Authentication endpoints:

```http
POST /api/v1/auth/login
POST /api/v1/auth/logout
```

Administrative operations require the appropriate authenticated authorization.

### Initial Administrator Provisioning

The application does not contain default administrator credentials.

Initial owner provisioning uses environment-based configuration:

```text
ADMIN_BOOTSTRAP_EMAIL
ADMIN_BOOTSTRAP_PASSWORD
ADMIN_BOOTSTRAP_DISPLAY_NAME
```

The bootstrap password must satisfy the application's configured minimum password length.

The provisioning process is idempotent: an existing administrator account is not overwritten during subsequent application startups.

**Never publish bootstrap credentials or commit them to the repository.**

### Session Security

Production deployments must use HTTPS.

Recommended production settings:

- Secure session cookies.
- HttpOnly session cookies.
- CSRF protection.
- Appropriate session expiration.
- Restricted CORS origins.
- Protected administrative endpoints.
- Strong administrator passwords.

---

## Media Storage

The application uses an S3-compatible object storage abstraction.

### Local Development

MinIO provides local object storage.

### Production

Backblaze B2 provides production object storage.

The media module supports:

- Media asset management.
- Public and private visibility.
- Upload status tracking.
- Media purpose classification.
- File extension validation.
- MIME type validation.
- File signature validation.
- File size restrictions.
- S3-compatible object storage integration.

### Media Security

Uploaded files are validated before storage.

The application applies restrictions to file types, content signatures, and upload sizes.

Storage credentials must remain server-side and must never be exposed through public frontend configuration.

---

## Health and Readiness

Spring Boot Actuator provides application monitoring endpoints.

```http
GET /actuator/health
GET /actuator/health/readiness
```

These endpoints support application health checks and deployment readiness monitoring.

Only the intended health information should be publicly accessible. Do not expose sensitive actuator endpoints or environment information.

---

## Testing

### Backend

```powershell
cd backend
.\mvnw.cmd test
```

### Frontend

```bash
cd frontend

npm run lint
npm run typecheck
npm test
npm run build
```

Run the relevant automated tests and quality checks before deploying changes.

---

## Production Deployment

The production environment separates the frontend, backend, database, and object storage.

| Component | Platform |
|---|---|
| Frontend | Vercel |
| Backend | Render |
| Database | Neon PostgreSQL |
| Object Storage | Backblaze B2 |
| Source Control | GitHub |

### Production Requirements

Before deployment:

1. Configure production environment variables through the hosting platform.
2. Enable HTTPS.
3. Require encrypted database connections.
4. Configure the correct frontend origin in backend CORS settings.
5. Keep database and object-storage credentials private.
6. Enable secure session cookies.
7. Verify authentication and CSRF protection.
8. Confirm database migrations complete successfully.
9. Verify health and readiness endpoints.
10. Test public and administrative application workflows.

### Environment Separation

The production Spring profile must not rely on local `.env` files.

All production secrets must be injected through the deployment platform or an approved secrets manager.

Never include real production credentials in Docker build arguments, frontend bundles, Git commits, or public documentation.

---

## Security Guidelines

Contributions and deployments must follow these practices.

### Secrets Management

- Never commit `.env` files.
- Never publish passwords, API keys, tokens, or private keys.
- Keep production credentials outside source control.
- Use separate credentials for development and production.
- Rotate credentials immediately if they are exposed.

### Application Security

- Validate all incoming user input.
- Protect administrative endpoints.
- Preserve CSRF protection.
- Use secure session configuration.
- Restrict cross-origin requests.
- Avoid exposing sensitive error details.
- Keep dependencies updated.
- Review changes to authentication and authorization carefully.

### Infrastructure Security

- Use HTTPS in production.
- Restrict database access.
- Apply least-privilege storage permissions.
- Keep storage buckets private unless public delivery is explicitly required.
- Back up production data.
- Avoid exposing internal management interfaces.

### Reporting Security Issues

If you discover a security vulnerability, please report it privately to the repository owner rather than publishing sensitive exploit details in a public issue.

Do not include passwords, access tokens, private keys, personal data, or production credentials in vulnerability reports.

---

## Documentation

Additional project documentation is maintained in:

```text
developer-portfolio-platform-docs/
```

The documentation covers:

- Product requirements.
- System architecture.
- Backend and frontend design.
- Security architecture.
- Database schema.
- API contracts.
- Deployment and operations.
- Development roadmap.

---

## Engineering Principles

- Modular and maintainable architecture.
- Secure authentication and authorization.
- Type-safe frontend development.
- Version-controlled database migrations.
- Environment-based configuration.
- Input validation and secure media handling.
- Automated testing.
- Production-oriented deployment practices.

---

## License

A license has not yet been specified.

Until a license is added, no additional permissions to use, modify, or distribute this project's source code are granted beyond applicable legal exceptions. on port `5433`) and `application-local.yml` remain unaffected.
