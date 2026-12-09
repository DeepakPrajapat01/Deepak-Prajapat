# Data Model

This is a conceptual MVP model. The implementation agent must validate
field types, constraints, indexing, and migration details before
creating schema migrations.

## Identity

### AdminUser

-   id (UUID)
-   email (unique, normalized)
-   password_hash
-   display_name
-   enabled
-   created_at, updated_at, last_login_at

MVP has one owner account. No public registration.

## Profile

### Profile

-   id
-   full_name
-   headline
-   short_bio
-   long_bio
-   location_display (optional, owner-approved public text)
-   availability_status
-   availability_message
-   public_email (optional)
-   created_at, updated_at

### Skill

-   id, name, category, proficiency_label (optional), display_order,
    visible

### Experience

-   id, organization, role, location (optional), start_date, end_date
    (nullable), description, display_order, visible

### Education

-   id, institution, qualification, field_of_study, start_date,
    end_date, description (optional), display_order, visible

### SocialLink

-   id, platform, label, url, display_order, visible

## Projects

### Project

-   id
-   title
-   slug (unique)
-   summary
-   problem_statement
-   solution
-   body/content
-   thumbnail_media_id (nullable)
-   repository_url (nullable)
-   live_url (nullable)
-   status: DRAFT \| PUBLISHED \| ARCHIVED
-   featured
-   display_order
-   published_at (nullable)
-   seo_title, seo_description
-   created_at, updated_at

### ProjectTechnology

-   project_id, technology_name

### ProjectMedia

-   project_id, media_asset_id, display_order, caption (optional)

## Blog

### BlogPost

-   id
-   title
-   slug (unique)
-   excerpt
-   body (sanitized Markdown; raw HTML/script constructs and unsafe URL
    schemes rejected server-side)
-   cover_media_id (nullable)
-   status: DRAFT \| PUBLISHED \| ARCHIVED
-   published_at (nullable)
-   reading_time_minutes
-   seo_title, seo_description
-   canonical_url (nullable)
-   created_at, updated_at

### BlogCategory

-   id, name, slug, description (optional)

### BlogTag

-   id, name, slug

### BlogPostCategory / BlogPostTag

-   join tables with unique constraints

## Media

### MediaAsset

-   id
-   storage_key (unique)
-   original_filename
-   mime_type
-   file_size_bytes
-   width, height (nullable)
-   alt_text
-   title (optional)
-   caption (optional)
-   visibility: PUBLIC \| PRIVATE
-   upload_status: PENDING \| READY \| FAILED
-   created_at, updated_at

Use explicit media-reference relationships or a usage table to know
where assets are used. Do not rely only on searching HTML/JSON blobs to
determine usage.

## Inquiries

### Inquiry

-   id
-   name
-   email
-   company (nullable)
-   inquiry_type: FULL_TIME \| INTERNSHIP \| FREELANCE \| COLLABORATION \|
    GENERAL
-   subject
-   message
-   status: NEW \| CONTACTED \| IN_DISCUSSION \| CONVERTED \| REJECTED
    \| ARCHIVED
-   priority: LOW \| NORMAL \| HIGH (default NORMAL)
-   submitted_at
-   updated_at

### InquiryNote

-   id, inquiry_id, admin_user_id, note, created_at

Notes are private and never returned by public endpoints.

## Resume

### ResumeAsset

-   id (UUID)
-   media_asset_id (unique FK to `media_assets.id`, `ON DELETE RESTRICT`)
-   version_label (optional, max 80 chars)
-   is_current_public (boolean, default `false`)
-   created_at (UTC `TIMESTAMPTZ`)

Enforce at most one current public resume via PostgreSQL partial unique
index `uk_resume_assets_single_current_public` (`WHERE is_current_public = TRUE`).

## Settings

### SiteSetting

-   key (unique)
-   value (typed JSON or constrained value)
-   is_public
-   updated_at

Do not store secrets in public settings.

## Audit

### AuditLog

-   id
-   actor_admin_id
-   action
-   entity_type
-   entity_id
-   summary
-   created_at

Never record passwords, tokens, or secret values.

## Data rules

-   Use UUID primary keys unless there is a documented reason not to.
-   Add indexes for unique slugs, status + publish time, inquiry
    status + submitted time, and common search/filter fields.
-   Use foreign keys and deliberate delete behavior.
-   Prefer archive/soft-delete where preserving references or
    auditability matters.
-   Store timestamps in UTC.
-   Normalize email addresses for comparison.
-   Public queries must explicitly filter to published/visible records.
