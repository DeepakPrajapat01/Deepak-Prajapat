# UI / UX Guidelines

## Design direction

Use a hybrid visual direction: - Public site: premium, editorial,
minimal, professional, with restrained developer-oriented details. -
Admin: efficient, modern SaaS dashboard with clear navigation and
dense-but-readable content tools.

Avoid a generic template appearance, excessive gradients, noisy
animations, and decorative terminal gimmicks that reduce readability.

## Public website priorities

1.  Visitors understand role, strengths, and value quickly.
2.  Projects and technical writing are easy to discover.
3.  Contact and resume actions are obvious.
4.  Content is readable and trustworthy.
5.  Mobile experience is first-class.

## Public information architecture

-   Home
-   About
-   Projects
-   Project detail
-   Blog
-   Blog detail
-   Contact
-   Resume download
-   Not found

## Admin information architecture

-   Overview
-   Profile
-   Projects
-   Blog posts
-   Categories and tags
-   Media library
-   Inquiries
-   Resume
-   Site settings
-   Audit log

## Interaction requirements

Every data-driven screen needs: - Loading state. - Empty state with a
useful next action. - Error state with retry or recovery guidance. -
Success feedback. - Form validation and field-level errors. -
Confirmation for destructive actions. - Keyboard-accessible controls and
visible focus states.

## Visual system

-   Define design tokens for colors, typography, spacing, radii,
    borders, shadows, and breakpoints.
-   Use a consistent type scale and readable line lengths.
-   Maintain contrast suitable for WCAG 2.2 AA-informed design.
-   Do not communicate status by color alone.
-   Use consistent button hierarchy and form patterns.
-   Use responsive tables or card layouts for narrow screens.
-   Respect reduced-motion preferences.

## Admin usability

-   Keep navigation predictable.
-   Preserve unsaved work warnings.
-   Provide search, filtering, sorting, and pagination where useful.
-   Support preview before publishing.
-   Make draft/published/archived status visually unambiguous.
-   Show media usage before deletion.
-   Keep private notes visually distinct from public content.

## Content presentation

-   Article typography must support long-form reading.
-   Code blocks need language labels, copy action, and horizontal
    overflow handling.
-   Images need responsive sizing, captions where relevant, and alt
    text.
-   Avoid layout shifts by reserving image dimensions.
-   Use consistent project case-study structure.

## Implementation rule

Do not generate the entire UI in one giant component. Build reusable,
accessible components and feature-oriented page modules.
