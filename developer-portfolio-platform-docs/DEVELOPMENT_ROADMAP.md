# Development Roadmap

Implement in gated phases. Do not begin a later phase until the current
phase passes its exit criteria.

## Phase 0 --- Repository discovery and technical plan

-   Inspect existing repository, files, dependencies, and git state.
-   Identify existing work that must be preserved.
-   Confirm frontend/backend structure and version compatibility.
-   Produce implementation plan and list unresolved decisions. Exit:
    owner approves plan; no destructive changes.

## Phase 1 --- Foundation

-   Repository structure and coding conventions.
-   Next.js app foundation and Spring Boot foundation.
-   Local PostgreSQL setup and Flyway.
-   Environment configuration and health checks.
-   Docker Compose for local dependencies. Exit: both applications run
    locally; migrations and health checks work.

## Phase 2 --- Identity and security foundation

-   Secure single-admin bootstrap.
-   Authentication/session strategy.
-   Admin route and API protection.
-   Validation, error handling, CORS, CSRF strategy, and rate limits.
    Exit: automated tests prove anonymous access is denied and owner
    access works.

## Phase 3 --- Public website shell

-   Design tokens and reusable components.
-   Public layout, navigation, footer, responsive behavior.
-   Home, About, Contact, Projects, and Blog page shells. Exit: polished
    responsive shell using API-backed data contracts or clearly marked
    temporary fixtures.

## Phase 4 --- Profile and site settings CMS

-   Profile, skills, education, experience, social links.
-   Homepage hero and availability configuration.
-   Admin forms and public rendering. Exit: owner can update profile
    without source edits.

## Phase 5 --- Project CMS

-   Project data model and APIs.
-   Admin CRUD, preview, publishing, featuring, ordering.
-   Public listing and project detail. Exit: draft/published access
    rules pass tests.

## Phase 6 --- Media library

-   Object storage adapter.
-   Upload validation and lifecycle.
-   Media library UI, metadata, reuse, and usage tracking. Exit:
    independent uploads and safe reuse/deletion work.

## Phase 7 --- Blog CMS

-   Categories/tags and post model.
-   Editor, draft save, preview, publish/unpublish.
-   Public listing/detail and SEO metadata. Exit: end-to-end article
    workflow passes.

## Phase 8 --- Inquiry and resume management

-   Public contact intake.
-   Admin inbox, status, priority, private notes.
-   Email acknowledgement/notification behind provider abstraction.
-   Resume upload and current-public selection. Exit: inquiry persists
    even if email provider fails; private fields remain protected.

## Phase 9 --- SEO, analytics, and polish

-   Sitemap, robots, canonical URLs, Open Graph.
-   Performance and accessibility audit.
-   Basic analytics only after privacy and consent requirements are
    decided. Exit: production readiness checklist passes.

## Phase 10 --- Deployment and release

-   CI/CD.
-   Staging deployment.
-   Production configuration.
-   Backups, monitoring, restore test.
-   Security and smoke tests. Exit: production release is repeatable and
    documented.

## Later enhancements

AI portfolio assistant, GitHub integration, newsletter, RSS, richer
analytics, and multi-tenant evolution are separate proposals. Reassess
value before implementation.
