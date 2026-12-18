-- AzadiClinet Central Telegram Config Management Schema (SQLite / ANSI-compatible)

CREATE TABLE IF NOT EXISTS admin_users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL DEFAULT 'admin',
    is_active INTEGER NOT NULL DEFAULT 1,
    last_login_at TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS telegram_channels (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    invite_link TEXT NOT NULL,
    title TEXT DEFAULT '',
    description TEXT DEFAULT '',
    channel_tg_id INTEGER,
    priority INTEGER NOT NULL DEFAULT 10,
    is_enabled INTEGER NOT NULL DEFAULT 1,
    messages_scanned INTEGER NOT NULL DEFAULT 0,
    extracted_count INTEGER NOT NULL DEFAULT 0,
    last_synced_at TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS channel_sync_state (
    channel_id INTEGER PRIMARY KEY,
    last_message_id INTEGER NOT NULL DEFAULT 0,
    oldest_message_id INTEGER NOT NULL DEFAULT 0,
    history_completed INTEGER NOT NULL DEFAULT 0,
    last_status TEXT NOT NULL DEFAULT 'pending',
    last_error TEXT DEFAULT '',
    last_run_at TEXT,
    FOREIGN KEY (channel_id) REFERENCES telegram_channels(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS telegram_messages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    channel_id INTEGER NOT NULL,
    message_id INTEGER NOT NULL,
    message_date TEXT,
    edit_date TEXT,
    text_hash TEXT NOT NULL,
    raw_excerpt TEXT DEFAULT '',
    extracted_count INTEGER NOT NULL DEFAULT 0,
    processed_at TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE(channel_id, message_id),
    FOREIGN KEY (channel_id) REFERENCES telegram_channels(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS config_sources (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    source_type TEXT NOT NULL DEFAULT 'telegram',
    identifier TEXT NOT NULL UNIQUE,
    is_active INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS configs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    normalized_hash TEXT NOT NULL UNIQUE,
    raw_config TEXT NOT NULL,
    protocol TEXT NOT NULL,
    name TEXT NOT NULL DEFAULT '',
    country TEXT NOT NULL DEFAULT 'UN',
    host TEXT DEFAULT '',
    port INTEGER DEFAULT 0,
    source_id INTEGER,
    channel_id INTEGER,
    message_id INTEGER,
    status TEXT NOT NULL DEFAULT 'pending', -- pending | approved | rejected
    is_valid INTEGER NOT NULL DEFAULT 1,
    validation_error TEXT DEFAULT '',
    expires_at TEXT,
    change_history TEXT NOT NULL DEFAULT '[]',
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now')),
    approved_at TEXT,
    FOREIGN KEY (source_id) REFERENCES config_sources(id) ON DELETE SET NULL,
    FOREIGN KEY (channel_id) REFERENCES telegram_channels(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS worker_jobs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    job_type TEXT NOT NULL DEFAULT 'sync_all', -- sync_all | sync_channel | history_backfill
    channel_id INTEGER,
    status TEXT NOT NULL DEFAULT 'queued', -- queued | running | completed | failed
    requested_by TEXT DEFAULT 'system',
    error_message TEXT DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    started_at TEXT,
    finished_at TEXT,
    FOREIGN KEY (channel_id) REFERENCES telegram_channels(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS worker_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    level TEXT NOT NULL DEFAULT 'INFO', -- INFO | WARN | ERROR
    channel_username TEXT DEFAULT '',
    message TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS app_settings (
    key TEXT PRIMARY KEY,
    value TEXT NOT NULL,
    updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS api_clients (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    client_name TEXT NOT NULL,
    api_key_hash TEXT NOT NULL UNIQUE,
    is_active INTEGER NOT NULL DEFAULT 1,
    rate_limit_per_min INTEGER NOT NULL DEFAULT 120,
    last_used_at TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);
