# Antigravity Prompt Roadmap

Run these prompts **one at a time**. Do not paste the entire roadmap
into the agent as one implementation request. After each prompt, review
the agent's report and verify the result before proceeding.

## Prompt 1 --- Repository audit and implementation plan

Read the project documentation, inspect the complete repository and git
status, identify existing code and configuration, and produce a
no-code-change audit. Report current structure, technology versions,
missing prerequisites, conflicts with documentation, risks, and a
proposed implementation plan for Phase 0 and Phase 1. Do not create,
edit, delete, install, or reformat files. Ask for approval before
implementation.

## Prompt 2 --- Foundation implementation

After approval, implement only the approved Phase 1 foundation. Preserve
existing work. Set up the agreed frontend/backend structure, environment
examples, local PostgreSQL and optional Redis services, Flyway baseline,
health checks, and clear local run instructions. Do not implement
authentication or product features yet. Run and report verification
commands.

## Prompt 3 --- Backend conventions and API foundation

Establish API versioning, DTO conventions, validation, consistent error
responses, OpenAPI, logging, health/readiness behavior, and backend test
setup. Do not add business modules beyond the foundation.

## Prompt 4 --- Frontend foundation and design system

Create the responsive public/admin application shell, design tokens,
typography, layout primitives, accessible navigation, and shared
components. Use realistic placeholder content only where needed and
clearly isolate it from production data. Do not build full CMS
workflows.

## Prompt 5 --- Authentication and authorization

Implement the approved single-admin authentication strategy, secure
bootstrap, protected admin routes and APIs, logout, session lifecycle,
CSRF/CORS controls as applicable, and rate limiting. Add security tests.
Do not create public registration.

## Prompt 6 --- Profile and site settings

Implement profile, skills, education, experience, social links, homepage
hero, availability, and public site settings. Include migrations, APIs,
admin forms, public rendering, validation, and tests.

## Prompt 7 --- Project management CMS

Implement project CRUD, draft/published/archived lifecycle, slug
uniqueness, featured ordering, project media references, admin preview,
public listing/detail, SEO fields, and authorization tests.

## Prompt 8 --- Media library

Implement S3-compatible storage abstraction, upload validation,
metadata, independent uploads, media library UI, asset usage tracking,
reuse, and safe deletion. Include failure cleanup and tests. Do not make
every asset public by default.

## Prompt 9 --- Blog CMS

Implement categories, tags, blog editor, draft autosave only if robust,
preview, publishing workflow, sanitized rich content, reading-time
estimate, public listing/detail, and SEO metadata. Verify drafts cannot
be accessed publicly.

## Prompt 10 --- Contact and inquiry management

Implement public inquiry submission, validation and abuse controls,
admin inbox, statuses, priority, private notes, search/filtering, and
optional email provider abstraction. Ensure persistence succeeds even
when email delivery fails.

## Prompt 11 --- Resume management

Implement secure resume upload/version handling and a single current
public resume. Ensure older/private versions are not exposed.

## Prompt 12 --- SEO and performance

Implement sitemap, robots, canonical metadata, Open Graph, structured
data only where accurate, image optimization, caching only where
justified, and performance/accessibility checks.

## Prompt 13 --- End-to-end quality and security review

Run a full review against PRD and SECURITY docs. Add/fix tests for
public/private boundaries, uploads, publishing, inquiry privacy, and
admin authorization. Report unresolved risks; do not hide failing tests.

## Prompt 14 --- Deployment readiness

Prepare production Dockerfiles, CI workflow, deployment documentation,
health checks, backup/restore guidance, and staging verification. Do not
deploy or change DNS/secrets without explicit approval.

## Prompt 15 --- Optional enhancements proposal

Evaluate AI portfolio assistant, GitHub integration, newsletter, RSS,
and analytics. Provide value, cost, privacy, complexity, and maintenance
analysis. Do not implement any enhancement until one is selected and
approved.

## Execution rule

At the end of every prompt, the agent must stop and wait for review. Do
not automatically continue to the next prompt.
