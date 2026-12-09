# ADR-0001: Use a Modular Monolith for the MVP

-   Status: Accepted
-   Date: 2026-12-09

## Context

The product is a single-owner portfolio and CMS with related domains:
profile, projects, blog, media, inquiries, resume, settings, and audit.
The initial expected scale and team size do not justify distributed
services.

## Decision

Use one Spring Boot backend organized into explicit business modules,
one Next.js frontend, PostgreSQL as the system of record, and
S3-compatible object storage for files. Redis may be introduced for
specific measured needs.

## Consequences

### Positive

-   Simpler local development and deployment.
-   Easier transactions across related domains.
-   Lower operational overhead.
-   Clear module boundaries preserve future extraction options.

### Negative

-   Modules share a deployment lifecycle.
-   Requires discipline to avoid tightly coupled packages.
-   Scaling individual modules independently is not available initially.

## Revisit when

-   Independent scaling requirements are demonstrated.
-   Separate teams need independent ownership and deployment.
-   A module has distinct reliability or compliance requirements that
    justify extraction.
