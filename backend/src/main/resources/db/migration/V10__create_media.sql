CREATE TABLE media_assets (
    id UUID PRIMARY KEY,
    storage_key VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    width INTEGER,
    height INTEGER,
    alt_text VARCHAR(255),
    title VARCHAR(160),
    caption VARCHAR(500),
    visibility VARCHAR(20) NOT NULL DEFAULT 'PRIVATE',
    upload_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_media_assets_size CHECK (file_size_bytes > 0),
    CONSTRAINT chk_media_assets_visibility CHECK (visibility IN ('PUBLIC', 'PRIVATE')),
    CONSTRAINT chk_media_assets_status CHECK (upload_status IN ('PENDING', 'READY', 'FAILED'))
);

CREATE UNIQUE INDEX uk_media_assets_storage_key ON media_assets (storage_key);
CREATE INDEX idx_media_assets_filter ON media_assets (upload_status, visibility, mime_type, created_at DESC);

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_thumbnail_media
    FOREIGN KEY (thumbnail_media_id) REFERENCES media_assets(id) ON DELETE RESTRICT;

ALTER TABLE blog_posts
    ADD CONSTRAINT fk_blog_posts_cover_media
    FOREIGN KEY (cover_media_id) REFERENCES media_assets(id) ON DELETE RESTRICT;

CREATE TABLE project_media (
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    media_asset_id UUID NOT NULL REFERENCES media_assets(id) ON DELETE RESTRICT,
    display_order INTEGER NOT NULL DEFAULT 0,
    caption VARCHAR(500),
    PRIMARY KEY (project_id, media_asset_id)
);

CREATE INDEX idx_project_media_asset ON project_media (media_asset_id);
