-- Apply once to an existing database before enabling authentication.
ALTER TABLE users ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);
