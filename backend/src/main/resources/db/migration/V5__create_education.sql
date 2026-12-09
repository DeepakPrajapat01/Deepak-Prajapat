CREATE TABLE education (
    id UUID PRIMARY KEY,
    institution VARCHAR(160) NOT NULL,
    qualification VARCHAR(160) NOT NULL,
    field_of_study VARCHAR(160) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    description TEXT,
    display_order INTEGER NOT NULL DEFAULT 0,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_education_dates CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_education_public_order ON education (visible, display_order, start_date DESC, institution);
