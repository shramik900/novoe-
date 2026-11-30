CREATE TABLE IF NOT EXISTS families (
  id TEXT PRIMARY KEY,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS devices (
  id TEXT PRIMARY KEY,
  token_hash TEXT NOT NULL UNIQUE,
  role TEXT NOT NULL CHECK (role IN ('child','parent')),
  family_id TEXT REFERENCES families(id),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_seen_at TEXT
);
CREATE TABLE IF NOT EXISTS pair_codes (
  code_hash TEXT PRIMARY KEY,
  child_device_id TEXT NOT NULL REFERENCES devices(id),
  expires_at TEXT NOT NULL,
  used_at TEXT
);
CREATE TABLE IF NOT EXISTS sync_events (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  family_id TEXT NOT NULL REFERENCES families(id),
  device_id TEXT NOT NULL REFERENCES devices(id),
  event_id TEXT NOT NULL,
  event_type TEXT NOT NULL,
  payload TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(device_id,event_id)
);
CREATE INDEX IF NOT EXISTS sync_events_family_id_idx ON sync_events(family_id,id);
CREATE TABLE IF NOT EXISTS chat_messages (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  family_id TEXT NOT NULL REFERENCES families(id),
  sender_device_id TEXT NOT NULL REFERENCES devices(id),
  sender_role TEXT NOT NULL CHECK (sender_role IN ('child','parent')),
  message_id TEXT NOT NULL,
  body TEXT NOT NULL CHECK (length(body) BETWEEN 1 AND 4000),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  read_at TEXT,
  UNIQUE(sender_device_id, message_id)
);
CREATE INDEX IF NOT EXISTS chat_messages_family_id_idx ON chat_messages(family_id,id);

CREATE TABLE IF NOT EXISTS family_settings (
  family_id TEXT PRIMARY KEY REFERENCES families(id),
  allow_learning INTEGER NOT NULL DEFAULT 1 CHECK (allow_learning IN (0,1)),
  allow_games INTEGER NOT NULL DEFAULT 1 CHECK (allow_games IN (0,1)),
  allow_olympiads INTEGER NOT NULL DEFAULT 1 CHECK (allow_olympiads IN (0,1)),
  daily_limit_minutes INTEGER NOT NULL DEFAULT 0 CHECK (daily_limit_minutes BETWEEN 0 AND 1440),
  updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
