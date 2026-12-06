-- Enforce case-insensitive email uniqueness

CREATE UNIQUE INDEX IF NOT EXISTS
    idx_users_email_lower
ON users (LOWER(email));