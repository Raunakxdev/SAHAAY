-- Firebase Cloud Messaging registration tokens, scoped to authenticated SAHAAY users.
BEGIN;
CREATE TABLE IF NOT EXISTS user_fcm_tokens (
  token_hash CHAR(64) PRIMARY KEY,
  token TEXT NOT NULL,
  user_id UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
  platform VARCHAR(16) NOT NULL DEFAULT 'ANDROID' CHECK (platform IN ('ANDROID','IOS','WEB')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_user_fcm_tokens_user ON user_fcm_tokens(user_id);
COMMIT;
