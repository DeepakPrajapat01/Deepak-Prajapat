CREATE TABLE projects (
    id UUID PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    problem_statement TEXT,
    solution TEXT,
    content TEXT NOT NULL,
    thumbnail_media_id UUID,
    repository_url VARCHAR(500),
    live_url VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INTEGER NOT NULL DEFAULT 0,
    published_at TIMESTAMPTZ,
    seo_title VARCHAR(160),
    seo_description VARCHAR(320),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_projects_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE UNIQUE INDEX uk_projects_slug ON projects (LOWER(slug));
CREATE INDEX idx_projects_public_order ON projects (status, featured DESC, display_order ASC, published_at DESC);

CREATE TABLE project_technologies (
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    technology_name VARCHAR(80) NOT NULL,
    PRIMARY KEY (project_id, technology_name)
);
