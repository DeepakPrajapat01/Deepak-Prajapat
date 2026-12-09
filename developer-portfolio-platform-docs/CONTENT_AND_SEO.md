# Content Model, Editorial Workflow, and SEO

## Editorial workflow

MVP states: - DRAFT: editable by admin; never public. - PUBLISHED:
visible on public pages and eligible for indexing. - ARCHIVED: removed
from normal public discovery; retain only if the product explicitly
supports an archive view.

Publishing must be an explicit admin action. Saving a draft must never
publish it accidentally.

## Blog content

Storage format: **Sanitized Markdown** (CommonMark). Embedded unsafe
HTML (`<script>`, `<iframe>`, inline event handlers) and dangerous URL
schemes (`javascript:`, `data:`) are rejected server-side; rendered HTML
for public detail responses is further filtered through an OWASP
allowlist HTML sanitizer.

Required: - Title - Unique slug - Excerpt - Body - Status

Optional: - Cover image - Categories - Tags - Publish date - SEO title -
SEO description - Canonical URL

Reading time is calculated server-side from plain text extracted from
the Markdown AST using a configurable reading speed (default 200 WPM,
minimum 1 minute for non-empty content) and recalculated whenever the
body changes.

## Project content

Required: - Title - Unique slug - Summary - Description/case study -
Status

Optional: - Problem and solution - Technology list - Thumbnail and
gallery - Repository and live URLs - Featured flag - SEO metadata

## SEO requirements

-   Unique title and meta description per public page (`layout.tsx`,
    `metadata.ts`, and `generateMetadata` on dynamic routes).
-   Canonical URLs derived from `NEXT_PUBLIC_SITE_URL` (or `canonicalUrl`
    override on blog posts).
-   Open Graph and Twitter/X social sharing metadata.
-   XML sitemap (`src/app/sitemap.ts`) paginates through all published
    projects and blog posts (`fetchAllPages` up to 1,000 pages / 50,000
    URL protocol cap) alongside canonical static public routes, excludes
    drafts, archived content, admin, auth, and private resume versions,
    and falls back gracefully when the backend is unavailable.
-   `robots.txt` (`src/app/robots.ts`) allowing `/` and disallowing
    `/admin`, `/admin/`, `/login`, `/auth/`, `/api/`, `/preview/`, with
    sitemap reference.
-   Semantic headings, skip-to-content link, reduced-motion support, and
    descriptive link text.
-   Descriptive image alt text via `OptimizedImage` (`next/image` with
    aspect-ratio reservation, `avif`/`webp` formats, and lazy loading).
-   Structured data (`WebSite`, `Person`, `CreativeWork`, `BlogPosting`)
    rendered safely via `serializeJsonLd` (`<`, `>`, `&` escaped) using
    only verified API fields.
-   Public API reads in `public-client.ts` use Next.js 16 `"use cache"`
    with `cacheLife({ stale: 60, revalidate: 60, expire: 3600 })` and
    `cacheTag(...)` under `cacheComponents: true`; admin, authenticated,
    and private resume/media endpoints are excluded and never cached
    publicly.
-   Correct 404 and redirect behavior when slugs change.

## Slug changes

When a published slug changes: - Preserve a redirect from the old slug
where feasible (deferred to a future SEO enhancement; no slug redirect
table is in the MVP schema). - Avoid broken internal links. - Update sitemap and
canonical metadata. - Confirm that duplicate slugs cannot be created.

## Editorial integrity

-   Never fabricate project metrics, employers, clients, testimonials,
    awards, or experience.
-   Clearly distinguish personal projects from professional employment.
-   Do not publish private contact details unless explicitly configured
    as public.
