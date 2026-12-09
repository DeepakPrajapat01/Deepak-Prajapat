CREATE TABLE inquiries (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    company VARCHAR(160),
    inquiry_type VARCHAR(30) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'NEW',
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    submitted_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_inquiries_type CHECK (inquiry_type IN ('FULL_TIME', 'INTERNSHIP', 'FREELANCE', 'COLLABORATION', 'GENERAL')),
    CONSTRAINT chk_inquiries_status CHECK (status IN ('NEW', 'CONTACTED', 'IN_DISCUSSION', 'CONVERTED', 'REJECTED', 'ARCHIVED')),
    CONSTRAINT chk_inquiries_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH'))
);

CREATE INDEX idx_inquiries_status_submitted ON inquiries (status, submitted_at DESC);
CREATE INDEX idx_inquiries_type_submitted ON inquiries (inquiry_type, submitted_at DESC);

CREATE TABLE inquiry_notes (
    id UUID PRIMARY KEY,
    inquiry_id UUID NOT NULL REFERENCES inquiries(id) ON DELETE CASCADE,
    admin_user_id UUID REFERENCES admin_users(id) ON DELETE SET NULL,
    note TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_inquiry_notes_inquiry ON inquiry_notes (inquiry_id, created_at ASC);
