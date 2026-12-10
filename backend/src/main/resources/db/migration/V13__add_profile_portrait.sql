ALTER TABLE profiles
    ADD COLUMN portrait_media_id UUID,
    ADD COLUMN portrait_mode VARCHAR(20) NOT NULL DEFAULT 'STOCK',
    ADD CONSTRAINT chk_profiles_portrait_mode CHECK (portrait_mode IN ('STOCK', 'UPLOADED', 'NONE'));
