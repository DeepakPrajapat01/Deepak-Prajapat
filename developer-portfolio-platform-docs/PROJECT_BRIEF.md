# Project Brief

## Working product name

Developer Portfolio Platform

The product name is provisional. Keep branding, domain, logo, and visual
identity configurable until explicitly finalized.

## Vision

A polished professional website and owner-operated content platform that
helps a software engineer communicate expertise, publish technical
knowledge, showcase work, and manage professional opportunities.

## Problem

A conventional static portfolio becomes stale because every content
change requires code edits or redeployment. It also treats contact as a
simple form rather than a manageable professional pipeline.

## Product principles

1.  **Owner-controlled:** public content is editable through the admin
    panel.
2.  **Professional first:** the public experience prioritizes
    credibility, clarity, and conversion.
3.  **Secure by default:** administrative operations and private
    inquiries are never public.
4.  **Content-centric:** projects, articles, media, and profile content
    are structured and reusable.
5.  **Maintainable:** prefer a modular monolith over premature
    microservices.
6.  **Accessible and fast:** responsive, keyboard-friendly, semantic,
    and performance-conscious.
7.  **Evidence-based claims:** never invent experience, metrics, client
    names, or project outcomes.

## User groups

### Public visitor

Recruiter, hiring manager, founder, client, developer, or collaborator
exploring the owner's profile and work.

### Owner / administrator

The sole authorized person who manages content, media, settings, and
inquiries.

## Primary user journeys

-   Visitor lands on the homepage and understands the owner's role and
    strengths.
-   Visitor explores projects and reads a detailed case study.
-   Visitor reads a technical article and discovers related content.
-   Visitor downloads the current public resume.
-   Visitor submits a professional inquiry.
-   Owner signs in, reviews an inquiry, changes its status, and records
    private notes.
-   Owner creates a blog draft, adds media, previews it, and publishes
    it.
-   Owner uploads an image independently and reuses it in a project or
    article.
-   Owner edits profile or availability settings and sees the public
    site update.

## MVP scope

-   Public home, about/profile, projects, project detail, blog listing,
    blog detail, contact, and resume access.
-   Admin sign-in and protected admin shell.
-   Profile and site settings management.
-   Project CRUD and publishing/visibility controls.
-   Blog CRUD, draft/published state, preview, categories/tags, and
    rich-text or Markdown content.
-   Media library with independent uploads, metadata, reuse, and safe
    deletion rules.
-   Contact inquiry intake and admin inbox.
-   Resume upload/replacement.
-   Basic SEO metadata and sitemap/robots behavior.
-   Audit trail for important admin actions.

## Explicitly out of scope for MVP

-   Multi-tenancy or a portfolio-builder SaaS.
-   Public user accounts.
-   Public comments or direct messaging.
-   Payments, subscriptions, or e-commerce.
-   Kafka or microservices.
-   AI-generated public content without owner review.
-   Complex CRM automation.
-   Real-time chat.
-   Public upload endpoints.

## Success criteria

-   Owner can update every agreed public content area without
    source-code edits.
-   Published content appears publicly; drafts and private records
    remain inaccessible.
-   A visitor can submit an inquiry and the owner can manage it
    end-to-end.
-   Images can be uploaded independently and reused safely.
-   Core public pages work on mobile, tablet, and desktop.
-   Admin and public APIs have automated tests for critical
    access-control rules.
-   A clean setup guide allows a developer to run the project locally.

## Product quality targets

Treat these as goals to validate, not claims: - Good Core Web Vitals on
key public pages. - WCAG 2.2 AA-informed accessibility practices. -
Meaningful automated test coverage for security-sensitive and
business-critical behavior. - No secrets committed to version control.
