# API Contract

This document defines conventions and an initial endpoint inventory.
Exact request/response DTOs should be documented in OpenAPI as
implementation proceeds.

## Conventions

-   Base path: `/api/v1`.
-   JSON request/response bodies unless a file upload is being
    transferred.
-   UUIDs for resource identifiers.
-   ISO-8601 timestamps in UTC.
-   Consistent pagination: `page`, `size`, `sort`; response includes
    content, page, size, totalElements, totalPages.
-   Use DTOs, never return JPA entities.
-   Validate every write request server-side.
-   Use appropriate HTTP status codes.
-   Never expose internal exception messages.

## Error format

Use a consistent problem response, preferably RFC 9457 Problem
Details: - type - title - status - detail (safe, user-facing) -
instance - fieldErrors (optional validation extension) Do not include
stack traces or secrets.

## Public endpoints (initial inventory)

-   `GET /public/profile`
-   `GET /public/site-settings`
-   `GET /public/projects`
-   `GET /public/projects/{slug}`
-   `GET /public/blog-posts`
-   `GET /public/blog-posts/{slug}`
-   `GET /public/blog-categories`
-   `GET /public/blog-tags`
-   `POST /public/inquiries`
-   `GET /public/resume` (streams only the single `is_current_public`
    PDF whose `MediaAsset` is `READY`; returns `404` if none is selected)
-   `GET /public/media/{id}` (delivers only `READY` and `PUBLIC` media
    assets)

Public endpoints must return only published and explicitly public data.

## Authentication endpoints

-   `POST /auth/login`
-   `POST /auth/logout`
-   `GET /auth/me`
-   Optional owner recovery endpoints only after a secure recovery
    design is approved.

Choose one authentication mechanism and document it before
implementation. Prefer a secure server-managed session or short-lived
access token in an HttpOnly, Secure, SameSite cookie. Do not store
long-lived bearer tokens in localStorage. If cookies are used, implement
CSRF protections appropriate to the deployment.

## Admin endpoints (all protected)

-   `GET|PUT /admin/profile`
-   CRUD `/admin/skills`
-   CRUD `/admin/experience`
-   CRUD `/admin/education`
-   CRUD `/admin/social-links`
-   CRUD `/admin/projects`
-   `POST /admin/projects/{id}/publish`
-   `POST /admin/projects/{id}/unpublish`
-   CRUD `/admin/blog-posts`
-   `POST /admin/blog-posts/{id}/publish`
-   `POST /admin/blog-posts/{id}/unpublish`
-   `POST /admin/blog-posts/{id}/archive`
-   CRUD `/admin/blog-categories`
-   CRUD `/admin/blog-tags`
-   `GET /admin/media`
-   `POST /admin/media/upload`
-   `GET|PATCH|DELETE /admin/media/{id}` subject to usage rules
-   `GET /admin/media/{id}/content` (authenticated delivery of `READY`
    assets, including `PRIVATE`)
-   `GET /admin/inquiries` (paginated, filterable by `status`,
    `inquiryType`, `priority`, and `search`)
-   `GET /admin/inquiries/{id}` (includes private `notes`)
-   `PATCH /admin/inquiries/{id}` (updates `status` with lifecycle
    validation and/or `priority`)
-   `POST /admin/inquiries/{id}/notes` (adds private administrative note)
-   `GET /admin/resume` (lists all uploaded resume versions)
-   `GET /admin/resume/{id}` (retrieves metadata for a resume version)
-   `POST /admin/resume` (multipart PDF upload; creates a private version)
-   `POST /admin/resume/{id}/select` (atomically designates `{id}` as the
    single current public resume)
-   `GET|PUT /admin/site-settings`
-   `GET /admin/audit-logs`

## Authorization requirements

-   Every `/admin/**` endpoint requires an authenticated admin
    principal.
-   Authorization must be enforced in backend security configuration
    and/or service methods, not just frontend navigation.
-   Public endpoints must never return draft content, inquiry notes,
    audit logs, or private media metadata.
-   Enforce object-level checks for every resource identifier.

## File upload contract

-   Restrict MIME types and file sizes by purpose.
-   Verify file content rather than trusting filename or browser MIME
    header.
-   Generate storage keys server-side.
-   Never accept arbitrary storage keys from clients.
-   Consider direct-to-object-storage presigned uploads only if upload
    size/performance warrants the extra complexity.
-   Do not expose private object URLs as public links.

## API documentation

Maintain OpenAPI descriptions, request/response examples, authentication
requirements, and error cases. Update this file when endpoint behavior
changes.
