# Technology Stack and Constraints

## Selected stack

### Frontend

-   Next.js 16 (App Router; verify exact stable version at project
    setup).
-   TypeScript with strict mode.
-   Tailwind CSS.
-   shadcn/ui or equivalent accessible component primitives.
-   React Hook Form and Zod for client-side form ergonomics; backend
    validation remains authoritative.
-   Tiptap for rich-text editing, subject to editor requirements.
-   A maintained syntax-highlighting solution for code blocks.

### Backend

-   Java 23 (non-LTS), compiler target 23.
-   Spring Boot 3.5.x (3.5.16 selected at project initialization).
-   Maven with Maven Wrapper.
-   Spring Security.
-   Spring Data JPA / Hibernate.
-   Bean Validation.
-   Flyway for database migrations.
-   springdoc-openapi for API documentation.
-   JUnit 5, Mockito, and Testcontainers where appropriate.

### Data and infrastructure

-   PostgreSQL as primary database.
-   Redis only for justified caching/rate-limiting use cases.
-   AWS S3 or compatible object storage for media.
-   Docker and Docker Compose for local dependencies.
-   GitHub Actions for CI.
-   Nginx or platform-native routing/reverse proxy depending on
    deployment target.

### Integrations

-   Email provider behind an interface; select provider after evaluating
    cost, domain verification, and deliverability.
-   Optional GitHub API integration in a later phase.
-   Optional analytics provider or privacy-conscious first-party
    analytics in a later phase.

## Engineering constraints

-   Use dependency versions compatible with the selected Java and Spring
    Boot versions.
-   Commit dependency lockfiles where supported.
-   Do not use deprecated APIs when a maintained alternative exists.
-   Keep secrets in environment variables or a secret manager.
-   Do not hard-code production URLs, credentials, or bucket names.
-   Use UTC for persisted timestamps.
-   Prefer explicit DTOs and service-layer business rules.
-   Keep controllers thin.
-   Avoid overengineering and unnecessary dependencies.

## Version selection rule

Before generating build files, inspect current repository state and
verify stable compatible versions. Record exact versions in build files
and document any deviation from this stack. Do not blindly assume a
future or unreleased version is available.
