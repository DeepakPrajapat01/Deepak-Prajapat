# AI Coding Agent Guidelines

These instructions apply to Antigravity and any other coding agent
working in this repository.

## 1. Read before acting

Before making changes, read: - `README.md` - `PROJECT_BRIEF.md` -
`PRD.md` - `ARCHITECTURE.md` - `TECH_STACK.md` - `SECURITY.md` -
`DEVELOPMENT_ROADMAP.md`

Then inspect the actual repository. Documentation is intent; the
repository is the implementation truth.

## 2. Work in small approved steps

-   Follow `PROMPT_ROADMAP.md` in order.
-   Execute only the current prompt's scope.
-   Do not jump ahead or implement future features.
-   Before a large change, explain the plan and files affected.
-   Ask for approval when a decision changes product scope,
    architecture, security, data model, or deployment assumptions.
-   Prefer small, reviewable commits/changes.

## 3. Preserve existing work

-   Never delete, overwrite, rename, or reformat unrelated files without
    approval.
-   Inspect `git status` before changes.
-   Do not reset, force-push, or discard user changes.
-   Do not replace an existing project structure without explaining why
    and obtaining approval.
-   If repository contents conflict with these docs, report the conflict
    and recommend a resolution.

## 4. Engineering standards

-   Follow existing conventions where sound.
-   Keep controllers thin and business logic in services.
-   Use DTOs, validation, and explicit mapping.
-   Use database migrations; do not rely on automatic schema mutation in
    production.
-   Keep frontend components modular and typed.
-   Handle loading, empty, error, and success states.
-   Avoid `any` in TypeScript unless justified.
-   Avoid duplicated business logic.
-   Add tests for new behavior.
-   Update docs and OpenAPI when contracts change.
-   Do not add dependencies without explaining their purpose.

## 5. Security standards

-   Never hard-code secrets or credentials.
-   Never expose admin data in public responses.
-   Never trust frontend authorization.
-   Validate all backend inputs.
-   Sanitize rich text before rendering.
-   Enforce upload restrictions and safe storage keys.
-   Do not store long-lived auth tokens in localStorage.
-   Do not create default production passwords.
-   Do not log secrets or sensitive personal inquiry data.

## 6. Verification

After implementation: - Run relevant tests. - Run lint/typecheck/build
for changed applications. - Report exact commands and outcomes. -
Distinguish passed, failed, skipped, and not-run checks. - Do not claim
a feature works if it was not verified. - If a command cannot run, state
the reason and provide the next diagnostic step.

## 7. Communication format

For each task, report: 1. Scope completed. 2. Important design
decisions. 3. Files created/modified. 4. Commands and tests run. 5.
Known limitations or risks. 6. Recommended next prompt.

## 8. Stop conditions

Stop and ask before: - Changing selected core technologies. - Adding
multi-tenancy or microservices. - Introducing Kafka or other major
infrastructure. - Changing authentication strategy. - Making
public/private media policy changes. - Deleting or migrating existing
user data. - Deploying to production or changing DNS/secrets.
