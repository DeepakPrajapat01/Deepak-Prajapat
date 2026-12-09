# Product Requirements Document

## 1. Global requirements

-   Public pages must be responsive and accessible.
-   Public content must be fetched from backend APIs, not duplicated as
    hard-coded production content.
-   Admin routes and APIs must require authentication and authorization.
-   All user-controlled inputs must be validated server-side.
-   Destructive actions must require confirmation in the UI.
-   Loading, empty, success, and error states must be designed for all
    major screens.
-   Use pagination for potentially unbounded lists.
-   Store timestamps in UTC and display them in the visitor's or
    configured locale where appropriate.

## 2. Public website

### Home

Must display configurable hero content, primary calls to action,
featured projects, selected skills, recent published articles,
availability status, and social links.

Acceptance: - Content is managed from admin settings or relevant content
modules. - Only published/visible items appear. - Missing optional
content does not break layout. - Primary contact and project actions
work.

### Profile / About

Must support biography, professional headline, skills, education,
experience, achievements, and social links.

Acceptance: - Sections can be enabled, disabled, reordered, and edited
from admin. - Dates and descriptions are validated. - Do not display
private admin data.

### Projects

Project fields include title, slug, summary, problem, solution,
description/case study, technologies, thumbnail, gallery, repository
URL, live URL, status, featured flag, display order, SEO fields, and
timestamps.

Acceptance: - Public listing includes only published projects. - Project
slug is unique. - Draft projects are inaccessible publicly. - Admin can
create, update, publish, unpublish, feature, reorder, and archive/delete
according to retention rules.

### Blog

Article fields include title, slug, excerpt, body, cover image, author
display, category, tags, status, publish time, reading time, canonical
URL, SEO metadata, and timestamps.

Acceptance: - Drafts are visible only to authorized admins. - Preview
does not publish the article. - Published articles have stable, unique
slugs. - Scheduled publishing is not required for MVP unless explicitly
approved. - Rich content is sanitized before rendering. - Code blocks
and images are supported.

### Contact

Public form fields: name, email, inquiry type, subject, message, and
optional company/project context.

Acceptance: - Server-side validation and spam/rate controls are
applied. - Successful submission creates an inquiry. - Public response
does not expose internal IDs, notes, or admin details. - Clear success
and failure messages are shown.

### Resume

-   Owner can upload a replacement resume.
-   Public download exposes only the currently designated public resume.
-   Previous versions remain private or are retained according to the
    approved retention policy.

## 3. Admin platform

### Authentication

-   Single owner account for MVP.
-   No public sign-up.
-   Passwords stored using a modern adaptive password hash.
-   Login, logout, and session/token lifecycle are secure.
-   Account recovery is handled through a deliberately designed
    owner-only process; do not add insecure default credentials.

### Dashboard

Show useful summaries: content counts, inquiry counts by status, recent
admin activity, and high-level traffic metrics if analytics is
integrated. Do not fabricate analytics when no provider/data exists.

### Profile and site settings

Admin can manage hero text, biography, availability, contact details
intended for public display, social links, navigation labels, footer
content, and selected homepage sections.

### Projects

Admin can create, edit, preview, publish/unpublish, feature/unfeature,
reorder, and archive/delete projects.

### Blog management

Admin can create and edit drafts, preview, publish, unpublish, manage
categories/tags, and delete/archive articles. Autosave is desirable;
implement only with clear conflict/error handling.

### Media library

Admin can upload one or multiple files, search/filter, edit metadata,
copy a public URL where applicable, view usage references, and delete
only when safe.

### Inquiry inbox

Admin can view, search, filter, update status, mark priority, add
private notes, archive, and export inquiries. Private notes must never
be returned by public APIs.

### Audit log

Record actor, action, entity type/id, timestamp, and safe change summary
for security-relevant or destructive operations. Never log passwords,
tokens, or secret values.

## 4. Future enhancements (not MVP)

-   Newsletter subscriptions and double opt-in.
-   RSS feed.
-   GitHub repository/activity integration.
-   AI portfolio assistant grounded only in approved public content.
-   Article reactions.
-   Advanced traffic analytics.
-   Multi-user roles.
-   Multi-tenant portfolio builder.

## 5. Definition of done

A feature is done only when: - Requirements and edge cases are
implemented. - Server-side validation and authorization exist. - UI
includes loading, empty, success, and error states. - Tests cover normal
and security-critical paths. - API and setup documentation are
updated. - No placeholder behavior is presented as production-ready.
