CREATE TABLE site_branding (
    id UUID PRIMARY KEY,
    favicon_media_id UUID,
    favicon_version BIGINT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uk_site_branding_singleton ON site_branding ((1));
