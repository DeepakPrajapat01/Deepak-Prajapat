CREATE TABLE skills (
    id UUID PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    category VARCHAR(80) NOT NULL,
    proficiency_label VARCHAR(40),
    display_order INTEGER NOT NULL DEFAULT 0,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uk_skills_name ON skills (LOWER(name));
CREATE INDEX idx_skills_public_order ON skills (visible, display_order, name);
