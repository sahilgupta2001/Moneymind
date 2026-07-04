-- Allow OAuth users who have no password.
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

-- Store Google subject ID so we can match returning Google users by sub, not just email.
ALTER TABLE users ADD COLUMN IF NOT EXISTS google_id VARCHAR(255);
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_google_id ON users(google_id);
