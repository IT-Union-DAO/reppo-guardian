-- Create scam logs table for storing scam validation data
CREATE TABLE IF NOT EXISTS scam_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    message_id VARCHAR(255) NOT NULL,
    channel_id VARCHAR(255) NOT NULL,
    user_hash VARCHAR(64) NOT NULL,
    timestamp DATETIME NOT NULL,
    text TEXT NOT NULL,
    attachments TEXT NOT NULL,
    llm_prompt TEXT NOT NULL,
    llm_raw_response TEXT NOT NULL,
    llm_verdict VARCHAR(20) NOT NULL,
    action_taken VARCHAR(50) NOT NULL,
    action_timestamp DATETIME NOT NULL,
    model_name VARCHAR(255) NOT NULL,
    latency_ms BIGINT NOT NULL,
    human_verdict VARCHAR(20),
    human_comment TEXT,
    moderator_public_key TEXT,
    moderator_discord_id VARCHAR(255),
    moderation_timestamp DATETIME
);

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_scam_logs_timestamp ON scam_logs(timestamp);
CREATE INDEX IF NOT EXISTS idx_scam_logs_verdict ON scam_logs(llm_verdict);
CREATE INDEX IF NOT EXISTS idx_scam_logs_channel ON scam_logs(channel_id);
CREATE INDEX IF NOT EXISTS idx_scam_logs_message_id ON scam_logs(message_id);