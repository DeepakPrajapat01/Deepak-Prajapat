CREATE TABLE experience (
    id UUID PRIMARY KEY,
    organization VARCHAR(160) NOT NULL,
    role VARCHAR(160) NOT NULL,
    location VARCHAR(120),
    start_date DATE NOT NULL,
    end_date DATE,
    description TEXT NOT NULL,
    display_order INTEGER NOT NULL DEFAULT 0,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_experience_dates CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_experience_public_order ON experience (visible, display_order, start_date DESC, organization);
