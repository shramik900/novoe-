-- Expand the family daily usage limit from 300 minutes to 1440 minutes.
-- Rebuild the table because SQLite CHECK constraints cannot be altered in place.
CREATE TABLE family_settings_new (
  family_id TEXT PRIMARY KEY REFERENCES families(id),
  allow_learning INTEGER NOT NULL DEFAULT 1 CHECK (allow_learning IN (0,1)),
  allow_games INTEGER NOT NULL DEFAULT 1 CHECK (allow_games IN (0,1)),
  allow_olympiads INTEGER NOT NULL DEFAULT 1 CHECK (allow_olympiads IN (0,1)),
  daily_limit_minutes INTEGER NOT NULL DEFAULT 0 CHECK (daily_limit_minutes BETWEEN 0 AND 1440),
  updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO family_settings_new (
  family_id, allow_learning, allow_games, allow_olympiads, daily_limit_minutes, updated_at
)
SELECT
  family_id, allow_learning, allow_games, allow_olympiads, daily_limit_minutes, updated_at
FROM family_settings;

DROP TABLE family_settings;
ALTER TABLE family_settings_new RENAME TO family_settings;
