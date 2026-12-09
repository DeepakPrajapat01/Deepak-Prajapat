# System Architecture

## Architectural style

Use a **modular monolith** for the MVP. One Spring Boot application
exposes versioned REST APIs. The frontend is a Next.js application.
Modules have clear boundaries and communicate through explicit service
interfaces. Do not split into microservices without measured operational
or scaling reasons.

## High-level components

1.  **Next.js public application** --- server-rendered public pages, SEO
    metadata, responsive UI.
2.  **Next.js admin application area** --- authenticated
    content-management experience.
3.  **Spring Boot API** --- business rules, validation, authorization,
    persistence, media orchestration, and integrations.
4.  **PostgreSQL** --- authoritative relational data store.
5.  **S3-compatible object storage** --- binary assets such as images
    and resume files.
6.  **Redis (optional initially)** --- cache and rate-limit support
    where justified.
7.  **Email provider** --- inquiry acknowledgement and owner
    notifications, behind an abstraction.

## Backend module boundaries

-   `identity`: admin identity, authentication, authorization.
-   `profile`: owner profile, skills, education, experience, social
    links.
-   `projects`: project content and publishing state.
-   `blog`: articles, categories, tags, publishing.
-   `media`: asset metadata, upload lifecycle, storage adapter, usage
    references.
-   `inquiries`: public contact intake and private admin workflow.
-   `resume`: current public resume and version handling.
-   `settings`: public site configuration.
-   `analytics`: aggregate events and reporting, only when implemented.
-   `audit`: administrative audit records.
-   `shared`: cross-cutting utilities; keep this small.

## Frontend boundaries

-   Public routes and layouts are separate from admin routes.
-   Shared design primitives belong in a shared UI layer.
-   API access is centralized in typed clients/services.
-   Do not put authorization decisions only in client-side route guards.
-   Server-side rendering and metadata generation should be used for
    public SEO-sensitive pages.
-   Admin-only data must never be serialized into public page payloads.

## Data flow

-   Browser requests public content from Next.js; Next.js obtains
    published content from the backend.
-   Admin signs in through the backend and receives the selected secure
    session mechanism.
-   Admin actions call protected backend endpoints.
-   Backend validates, authorizes, applies business rules, persists
    metadata in PostgreSQL, and writes binaries to object storage.
-   Contact submissions are validated and persisted before optional
    email notifications are attempted.
-   Email failure must not silently erase a successfully stored inquiry.

## API principles

-   Prefix APIs with `/api/v1`.
-   Use resource-oriented REST conventions.
-   Use DTOs; never expose persistence entities directly.
-   Use consistent error responses.
-   Validate input on the server.
-   Enforce object-level authorization and publishing visibility in the
    service layer.
-   Use pagination and stable sorting for collections.

## Caching

Start without distributed caching unless a measured need exists. If
Redis is added: - Cache only public, published, non-sensitive data. -
Define TTL and invalidation behavior. - Never cache admin inquiry data
or secrets. - Ensure content updates invalidate affected cache keys. -
Avoid caching as a substitute for correct database queries.

## Failure handling

-   Storage, email, and analytics integrations must be behind
    interfaces.
-   An email provider outage must not prevent inquiry persistence.
-   Object upload failures must clean up incomplete records or mark
    uploads failed.
-   API errors must not leak stack traces or internal infrastructure
    details.
-   Add timeouts to external network calls.

## Scalability principles

Optimize the simple architecture first: indexes, pagination, image
optimization, caching of high-read public data, and CDN delivery. No
Kafka, service mesh, or microservices in MVP.
