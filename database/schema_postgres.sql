-- PostgreSQL compatibility schema for production VPS deployments

CREATE TABLE IF NOT EXISTS admin_users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(120) NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'admin',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telegram_channels (
    id SERIAL PRIMARY KEY,
    username VARCHAR(128) NOT NULL UNIQUE,
    invite_link TEXT NOT NULL,
    title TEXT NOT NULL DEFAULT '',
    description TEXT NOT NULL DEFAULT '',
    channel_tg_id BIGINT,
    priority INTEGER NOT NULL DEFAULT 10,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    messages_scanned INTEGER NOT NULL DEFAULT 0,
    extracted_count INTEGER NOT NULL DEFAULT 0,
    last_synced_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS channel_sync_state (
    channel_id INTEGER PRIMARY KEY REFERENCES telegram_channels(id) ON DELETE CASCADE,
    last_message_id BIGINT NOT NULL DEFAULT 0,
    oldest_message_id BIGINT NOT NULL DEFAULT 0,
    history_completed BOOLEAN NOT NULL DEFAULT FALSE,
    last_status VARCHAR(64) NOT NULL DEFAULT 'pending',
    last_error TEXT NOT NULL DEFAULT '',
    last_run_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS telegram_messages (
    id SERIAL PRIMARY KEY,
    channel_id INTEGER NOT NULL REFERENCES telegram_channels(id) ON DELETE CASCADE,
    message_id BIGINT NOT NULL,
    message_date TIMESTAMPTZ,
    edit_date TIMESTAMPTZ,
    text_hash CHAR(64) NOT NULL,
    raw_excerpt TEXT NOT NULL DEFAULT '',
    extracted_count INTEGER NOT NULL DEFAULT 0,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(channel_id, message_id)
);

CREATE TABLE IF NOT EXISTS config_sources (
    id SERIAL PRIMARY KEY,
    name TEXT NOT NULL,
    source_type VARCHAR(32) NOT NULL DEFAULT 'telegram',
    identifier TEXT NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS configs (
    id SERIAL PRIMARY KEY,
    normalized_hash CHAR(64) NOT NULL UNIQUE,
    raw_config TEXT NOT NULL,
    protocol VARCHAR(32) NOT NULL,
    name TEXT NOT NULL DEFAULT '',
    country VARCHAR(16) NOT NULL DEFAULT 'UN',
    host TEXT NOT NULL DEFAULT '',
    port INTEGER NOT NULL DEFAULT 0,
    source_id INTEGER REFERENCES config_sources(id) ON DELETE SET NULL,
    channel_id INTEGER REFERENCES telegram_channels(id) ON DELETE SET NULL,
    message_id BIGINT,
    status VARCHAR(24) NOT NULL DEFAULT 'pending',
    is_valid BOOLEAN NOT NULL DEFAULT TRUE,
    validation_error TEXT NOT NULL DEFAULT '',
    expires_at TIMESTAMPTZ,
    change_history JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS worker_jobs (
    id SERIAL PRIMARY KEY,
    job_type VARCHAR(32) NOT NULL DEFAULT 'sync_all',
    channel_id INTEGER REFERENCES telegram_channels(id) ON DELETE CASCADE,
    status VARCHAR(24) NOT NULL DEFAULT 'queued',
    requested_by TEXT NOT NULL DEFAULT 'system',
    error_message TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    started_at TIMESTAMPTZ,
    finished_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS worker_logs (
    id SERIAL PRIMARY KEY,
    level VARCHAR(16) NOT NULL DEFAULT 'INFO',
    channel_username VARCHAR(128) NOT NULL DEFAULT '',
    message TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS app_settings (
    key VARCHAR(128) PRIMARY KEY,
    value TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS api_clients (
    id SERIAL PRIMARY KEY,
    client_name TEXT NOT NULL,
    api_key_hash CHAR(64) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    rate_limit_per_min INTEGER NOT NULL DEFAULT 120,
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_pg_configs_status_updated ON configs(status, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_pg_configs_protocol_country ON configs(protocol, country);
