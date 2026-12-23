CREATE TABLE auth_login_attempt (
  key_hash CHAR(64) PRIMARY KEY,
  failure_count INT NOT NULL DEFAULT 0,
  window_started_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX auth_login_attempt_window_idx ON auth_login_attempt(window_started_at);
