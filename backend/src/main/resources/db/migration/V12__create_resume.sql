CREATE TABLE resume_assets (
    id UUID PRIMARY KEY,
    media_asset_id UUID NOT NULL REFERENCES media_assets(id) ON DELETE RESTRICT,
    version_label VARCHAR(80),
    is_current_public BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uk_resume_assets_media ON resume_assets (media_asset_id);
CREATE UNIQUE INDEX uk_resume_assets_single_current_public
    ON resume_assets ((1))
    WHERE is_current_public = TRUE;
CREATE INDEX idx_resume_assets_created ON resume_assets (created_at DESC);
