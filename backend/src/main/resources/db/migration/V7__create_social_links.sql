CREATE TABLE social_links (
    id UUID PRIMARY KEY,
    platform VARCHAR(60) NOT NULL,
    label VARCHAR(120) NOT NULL,
    url VARCHAR(500) NOT NULL,
    display_order INTEGER NOT NULL DEFAULT 0,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_social_links_public_order ON social_links (visible, display_order, platform, label);
