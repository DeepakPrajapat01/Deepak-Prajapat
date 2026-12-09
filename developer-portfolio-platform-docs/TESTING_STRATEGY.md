# Testing Strategy

## Quality principle

Tests must verify behavior, especially authorization, publishing
visibility, data integrity, and failure handling. A successful build
alone is not proof of correctness.

## Backend tests

### Unit tests

-   Service business rules.
-   Slug generation and uniqueness handling.
-   Publishing transitions.
-   Inquiry status transitions.
-   Media deletion/reference rules.
-   Validation and mapping logic.

### Integration tests

Use PostgreSQL Testcontainers where practical to test: - Repositories
and migrations. - Transaction boundaries. - Unique constraints and
foreign keys. - Public filtering of published content. - Admin endpoint
authorization. - Inquiry persistence when email delivery fails.

### Security tests

-   Anonymous requests cannot access admin endpoints.
-   Public users cannot retrieve drafts.
-   Public users cannot read inquiries or private notes.
-   Admin cannot access resources outside the authorized scope (if scope
    is introduced).
-   Invalid/expired authentication is rejected.
-   Upload type/size restrictions are enforced.

## Frontend tests

-   Component tests for forms and stateful UI.
-   Route-level tests for key public/admin experiences.
-   Form validation and error states.
-   Admin workflows for create/edit/publish.
-   Responsive and keyboard interaction checks.

## End-to-end tests

Prioritize: 1. Owner login and logout. 2. Create project draft, preview,
publish, and verify public visibility. 3. Create blog draft, add image,
publish, and verify detail page. 4. Upload independent media and reuse
it in content. 5. Submit public inquiry and manage it in admin. 6.
Verify drafts and private inquiry details are inaccessible publicly.

## Non-functional checks

-   Accessibility checks on key routes.
-   Performance checks on homepage, project detail, and blog detail.
-   Basic load/rate-limit testing for public inquiry and login
    endpoints.
-   Backup restore test before production launch.

## CI quality gates

-   Frontend lint, typecheck, tests, and production build.
-   Backend tests and package build.
-   Migration validation.
-   Dependency/secret scanning where available.
-   No merge when critical tests fail.

## Definition of done

A feature is complete only when its acceptance criteria, tests, error
states, and documentation are complete.
