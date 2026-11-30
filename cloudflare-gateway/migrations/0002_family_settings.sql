CREATE TABLE IF NOT EXISTS family_settings (
  family_id TEXT PRIMARY KEY REFERENCES families(id),
  allow_learning INTEGER NOT NULL DEFAULT 1 CHECK (allow_learning IN (0,1)),
  allow_games INTEGER NOT NULL DEFAULT 1 CHECK (allow_games IN (0,1)),
  allow_olympiads INTEGER NOT NULL DEFAULT 1 CHECK (allow_olympiads IN (0,1)),
  daily_limit_minutes INTEGER NOT NULL DEFAULT 0 CHECK (daily_limit_minutes BETWEEN 0 AND 300),
  updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
