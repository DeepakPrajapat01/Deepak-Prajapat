# Media Management

## Purpose

Provide a central library for images and files that can be uploaded
independently of blog posts and projects, then reused across content.

## Supported MVP media

-   Images: JPEG, PNG, WebP (GIF omitted in MVP; default max size 5 MB via
    `MEDIA_MAX_IMAGE_SIZE_BYTES`).
-   Resume/Documents: PDF only (`DOCUMENT` purpose, enforced `PRIVATE`
    visibility; default max size 10 MB via `MEDIA_MAX_DOCUMENT_SIZE_BYTES`).
-   Add other formats only after defining validation and safe delivery
    behavior.

## Core behavior

-   Upload one or multiple files.
-   Store binary objects in S3-compatible storage.
-   Store metadata and ownership/reference information in PostgreSQL.
-   Generate opaque storage keys server-side.
-   Record original filename only as metadata.
-   Support title, alt text, caption, visibility, and upload status.
-   Provide search/filter and preview.
-   Support reuse in blog posts and projects.
-   Display where an asset is used.
-   Provide safe deletion behavior.

## Upload lifecycle

1.  Validate request and file limits.
2.  Persist a `PENDING` media record in an independent
    (`REQUIRES_NEW`) transaction.
3.  Validate actual content type and file signature.
4.  Upload to object storage outside any active database transaction
    (`NOT_SUPPORTED`).
5.  Extract image dimensions for supported image formats.
6.  Mark asset `READY` in an independent (`REQUIRES_NEW`) transaction
    only after successful storage.
7.  On storage failure, mark the record `FAILED` in an independent
    (`REQUIRES_NEW`) transaction; on DB finalization failure, attempt
    object-storage cleanup.

## Public and private assets

-   Public assets may be delivered through a public bucket or controlled
    CDN.
-   Private assets must use authenticated access or short-lived signed
    URLs.
-   Never make every uploaded file public by default.
-   Resume exposure must be controlled by the current-public-resume
    designation (`GET /api/v1/public/resume`); underlying resume
    `MediaAsset` records remain `PRIVATE` so historical/unselected
    versions are never exposed via `/api/v1/public/media/{id}`.

## Deletion rules

-   Do not delete an asset referenced by published content.
-   If an asset is referenced by drafts, warn the admin and require a
    deliberate decision.
-   Prefer soft deletion or an archive state where auditability is
    needed.
-   Handle storage deletion failures and retry safely (database deletion
    is flushed under a `PESSIMISTIC_WRITE` row lock before S3 deletion;
    if S3 deletion fails, the DB transaction rolls back and retains
    metadata; if S3 deletion succeeds and DB commit fails, the asset is
    marked `FAILED` so no `READY` record points to a missing object, and
    an admin can retry `DELETE`).
-   Never leave a published page pointing to a deleted image.

## Performance

-   Optimize images and serve responsive sizes.
-   Set width and height to reduce layout shift.
-   Use CDN delivery when available.
-   Avoid loading full-resolution images in thumbnails.
-   Consider lazy loading below-the-fold images.

## Acceptance criteria

-   Independent upload works without creating a blog or project.
-   One media asset can be reused in multiple content records.
-   Alt text and visibility are manageable.
-   Public API does not expose private asset URLs.
-   Referenced assets cannot be accidentally removed.
