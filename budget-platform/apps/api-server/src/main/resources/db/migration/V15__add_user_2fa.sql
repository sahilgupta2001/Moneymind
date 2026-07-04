-- Two-factor authentication (TOTP, RFC 6238).
-- totp_secret holds the per-user base32 secret (null until the user starts setup).
-- totp_enabled flips true only after the user confirms a code, so a half-finished
-- setup never blocks login. Existing users default to disabled.
ALTER TABLE users ADD COLUMN totp_secret VARCHAR(64);
ALTER TABLE users ADD COLUMN totp_enabled BOOLEAN NOT NULL DEFAULT FALSE;
