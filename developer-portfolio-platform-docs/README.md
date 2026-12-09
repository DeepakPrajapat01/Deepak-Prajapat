# Developer Portfolio Platform

A full-stack personal branding, portfolio, publishing, and
lead-management platform.

## Product vision

Build a professional public website backed by a private admin CMS. The
owner must be able to manage all public-facing content without editing
source code.

## Core outcomes

-   Present the owner as a credible software engineer.
-   Showcase projects, skills, experience, education, and resume.
-   Publish technical articles and manage reusable media.
-   Convert recruiter, client, and collaboration interest into
    manageable inquiries.
-   Provide a secure admin control plane for all content.

## Documentation map

-   `PROJECT_BRIEF.md` --- product goals, users, scope, and success
    criteria.
-   `PRD.md` --- functional requirements and acceptance criteria.
-   `ARCHITECTURE.md` --- system boundaries and architectural decisions.
-   `TECH_STACK.md` --- selected technologies and implementation
    constraints.
-   `DATA_MODEL.md` --- entities, relationships, and data rules.
-   `API_CONTRACT.md` --- API conventions and endpoint expectations.
-   `SECURITY.md` --- security requirements and threat controls.
-   `UI_UX_GUIDELINES.md` --- visual system and interaction principles.
-   `CONTENT_AND_SEO.md` --- content structure, metadata, and
    discoverability.
-   `MEDIA_MANAGEMENT.md` --- upload, storage, reuse, and deletion
    behavior.
-   `TESTING_STRATEGY.md` --- test levels and quality gates.
-   `DEPLOYMENT_AND_OPERATIONS.md` --- environments, deployment,
    observability, backups.
-   `DEVELOPMENT_ROADMAP.md` --- phased implementation sequence.
-   `AI_AGENT_GUIDELINES.md` --- working agreement for Antigravity and
    other coding agents.
-   `PROMPT_ROADMAP.md` --- ordered prompts to run one at a time.
-   `DECISIONS/ADR-0001-modular-monolith.md` --- initial architecture
    decision.

## Initial product decisions

-   Public site and admin dashboard are parts of one product.
-   Backend is a Java Spring Boot modular monolith.
-   Frontend is Next.js with TypeScript.
-   PostgreSQL is the system of record.
-   Redis is introduced for measured caching and rate-limiting needs,
    not as a default dependency for every operation.
-   Media is stored in S3-compatible object storage; metadata and
    references are stored in PostgreSQL.
-   Initial deployment is single-owner / single-tenant. Do not implement
    multi-tenancy in the MVP.

## How to use these docs

1.  Put this documentation folder's contents in the repository root.
2.  Ask the coding agent to read `README.md` and
    `AI_AGENT_GUIDELINES.md` first.
3.  Run prompts in `PROMPT_ROADMAP.md` sequentially.
4.  Do not skip approval gates or allow the agent to implement later
    phases early.
5.  Update documentation whenever an approved architectural or product
    decision changes.

## Important

The documents define intended behavior, not proof that a feature exists.
The implementation and tests must establish what is actually complete.
