CREATE TABLE profiles (
    id UUID PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    headline VARCHAR(200) NOT NULL,
    short_bio VARCHAR(500) NOT NULL,
    long_bio TEXT NOT NULL,
    location_display VARCHAR(120),
    availability_status VARCHAR(40) NOT NULL,
    availability_message VARCHAR(255),
    public_email VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uk_profiles_singleton ON profiles ((1));
