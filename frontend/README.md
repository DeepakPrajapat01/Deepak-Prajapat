# Developer Portfolio Platform — Frontend

Next.js 16 (App Router) + React 19 + TypeScript (strict) + Tailwind CSS 4 frontend for the Developer Portfolio Platform, backed by the Spring Boot 3.5.16 REST API, PostgreSQL 16, S3/MinIO media storage, and server-managed HTTP session + CSRF authentication.

## Routes

### Public Portfolio (`src/app/(public)`)
- `/` — Hero, availability & stats, engineering bio, skills by category, featured projects, experience timeline, latest articles, and contact CTA.
- `/about` — Full biography, live portfolio snapshot, categorized skills, experience timeline, education, and resume download.
- `/projects` & `/projects/[slug]` — Searchable/filterable project showcase and detailed case studies.
- `/blog` & `/blog/[slug]` — Searchable/filterable technical articles with category/tag filtering and sanitized HTML rendering.
- `/contact` — Direct contact channels and CSRF-protected inquiry form (`POST /api/v1/public/inquiries`).

### Admin Console (`src/app/admin`)
- `/admin/login` — Session-based admin login (`GET /api/v1/auth/csrf`, `POST /api/v1/auth/login`) with password visibility toggle and rate-limit error handling.
- `/admin` — Live overview metrics (projects, blog posts, new inquiries).
- `/admin/profile` — Developer profile, social links CRUD, and PDF resume upload/activation.
- `/admin/projects` — Project CRUD, publish/unpublish/archive, feature toggle, and cover image picker.
- `/admin/experience` — Experience and Education CRUD.
- `/admin/skills` — Categorized skills CRUD.
- `/admin/blog` — Markdown blog editor with live preview, publish/unpublish/archive, and category/tag management.
- `/admin/media` — S3-backed media upload, preview, metadata editing, and deletion.
- `/admin/inquiries` — Inquiry inbox, status/priority updates, and private admin notes.
- `/admin/settings` — Runtime configuration & theme preferences (persistent backend settings endpoint pending).

## Verification Commands

```bash
npm run lint
npm run typecheck
npm run test
npm run build
```
