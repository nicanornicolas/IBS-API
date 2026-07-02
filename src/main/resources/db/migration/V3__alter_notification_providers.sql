CREATE TABLE IF NOT EXISTS notification_providers (
    idxno BIGSERIAL PRIMARY KEY,
    channel VARCHAR(20) NOT NULL,
    provider_name VARCHAR(100) NOT NULL,
    api_url TEXT,
    api_key TEXT,
    api_secret TEXT,
    sender_id VARCHAR(100),
    from_email VARCHAR(150),
    from_name VARCHAR(150) UNIQUE,
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'uq_notification_providers_from_email'
    ) THEN
        ALTER TABLE notification_providers
        ADD CONSTRAINT uq_notification_providers_from_email UNIQUE (from_email);
    END IF;
END
$$;
