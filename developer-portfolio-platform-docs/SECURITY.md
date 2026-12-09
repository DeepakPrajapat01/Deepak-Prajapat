# Security Requirements

Security is a release requirement, not a later enhancement.

## Threat model

-   Protect: - Admin account and content controls. - Private inquiries and
    internal notes. - Draft and unpublished content. - Private or unused
    media. - Resume versions not designated public (stored as `PRIVATE`
    `MediaAsset` PDFs and excluded from `/api/v1/public/resume` and
    `/api/v1/public/media/**`). - Storage credentials, database
    credentials, signing keys, and email provider secrets.

## Authentication

-   No public sign-up in MVP.
-   Create the initial owner account through a documented secure
    bootstrap process.
-   Never ship default credentials.
-   Hash passwords with BCrypt or Argon2 using a suitable work factor.
-   Use secure cookies for sessions/tokens: HttpOnly, Secure in
    production, and appropriate SameSite policy.
-   Avoid localStorage for long-lived authentication tokens.
-   Implement logout and session/token invalidation.
-   Apply login rate limits and generic failure messages.
-   Do not log credentials or tokens.

## Authorization

-   All admin APIs require authenticated admin access.
-   Backend is the authority for authorization.
-   Public API responses must be allowlisted and exclude private fields.
-   Draft and archived content must not be exposed by public routes.
-   Inquiry notes and audit logs are admin-only.
-   Protect against insecure direct object references.

## Input and output

-   Validate input on the backend.
-   Sanitize rich text/HTML using a maintained allowlist sanitizer.
-   Escape output appropriately.
-   Validate URLs and reject unsafe schemes.
-   Protect against XSS, SQL injection, CSRF, SSRF, and mass assignment.
-   Do not bind request bodies directly to persistence entities.

## Upload security

-   Enforce maximum size and allowed file types (JPEG, PNG, WebP for
    images; private PDF for documents).
-   Inspect actual file signatures (magic bytes) and image dimensions
    server-side.
-   Generate server-side object keys.
-   Reject executable and unexpected file formats.
-   Sanitize filenames for display; never use them as storage paths.
-   Apply image decoding/re-encoding where appropriate.
-   Keep private assets private.
-   Prevent deletion of media referenced by published content unless the
    references are safely updated.
-   Consider malware scanning if the platform's risk or deployment
    requires it.

## Abuse controls

-   Rate-limit login and public inquiry submission (bounded in-memory
    fixed-window rate limiting keyed by resolved `remoteAddr`, ignoring
    untrusted `X-Forwarded-For` headers, returning `429` with
    `Retry-After`). Because these limiters are process-local, a single
    backend replica provides consistent enforcement; multiple replicas
    require shared rate-limit state or distributed coordination (session
    affinity alone does not solve this).
-   Add a honeypot or CAPTCHA only when needed; do not create
    unnecessary friction.
-   Validate inquiry length and reject malformed payloads.
-   Avoid exposing whether an admin email exists.

## Secrets and configuration

-   Use environment variables locally and a secret manager in
    production.
-   Commit `.env.example`, never `.env`.
-   Rotate compromised credentials.
-   Restrict storage bucket permissions.
-   Use HTTPS in production.
-   Configure CORS narrowly; do not use wildcard origins with
    credentials.

## Operational security

-   Keep dependencies patched.
-   Run dependency and secret scanning in CI.
-   Back up PostgreSQL and test restoration.
-   Keep audit logs for sensitive admin actions.
-   Return safe errors to clients.
-   Apply security headers and a restrictive Content Security Policy
    where compatible.

## Release security checklist

-   [ ] Admin APIs reject anonymous requests.
-   [ ] Public APIs cannot retrieve drafts or private inquiries.
-   [ ] Cookie/CSRF strategy is tested.
-   [ ] Upload validation is tested.
-   [ ] Rate limits are active on abuse-prone endpoints.
-   [ ] No secrets are committed or exposed in frontend bundles.
-   [ ] Authorization tests cover object-level access.
