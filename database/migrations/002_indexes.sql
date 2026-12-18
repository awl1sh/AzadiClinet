-- Performance and integrity indexes for AzadiClinet central database

CREATE INDEX IF NOT EXISTS idx_channels_enabled_priority
    ON telegram_channels(is_enabled, priority DESC);

CREATE INDEX IF NOT EXISTS idx_messages_channel_msg
    ON telegram_messages(channel_id, message_id DESC);

CREATE INDEX IF NOT EXISTS idx_configs_status_updated
    ON configs(status, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_configs_protocol_country
    ON configs(protocol, country);

CREATE INDEX IF NOT EXISTS idx_configs_channel_msg
    ON configs(channel_id, message_id);

CREATE INDEX IF NOT EXISTS idx_configs_source
    ON configs(source_id);

CREATE INDEX IF NOT EXISTS idx_worker_jobs_status
    ON worker_jobs(status, created_at ASC);

CREATE INDEX IF NOT EXISTS idx_worker_logs_level_time
    ON worker_logs(level, created_at DESC);
