-- Discord configuration table
CREATE TABLE discord_configuration (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    bot_token TEXT NOT NULL,
    shadow_copy_channel_id TEXT,
    use_koog_classifier BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- LLM configuration table
CREATE TABLE llm_configuration (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    provider TEXT NOT NULL DEFAULT 'openrouter',
    model TEXT NOT NULL DEFAULT 'mistralai/mistral-nemo',
    api_key TEXT NOT NULL,
    base_url TEXT NOT NULL DEFAULT 'https://openrouter.ai/api/v1',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Logging configuration table
CREATE TABLE logging_configuration (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    dataset_path TEXT NOT NULL DEFAULT 'dataset',
    log_level TEXT NOT NULL DEFAULT 'INFO',
    enable_json_logging BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Database configuration table
CREATE TABLE database_configuration (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    jdbc_url TEXT NOT NULL DEFAULT 'jdbc:sqlite:reppo-guardian.db',
    maximum_pool_size INTEGER DEFAULT 10,
    connection_timeout INTEGER DEFAULT 30000,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Moderator public keys table (replaces JSON storage)
CREATE TABLE moderator_public_keys (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    discord_user_id TEXT NOT NULL UNIQUE,
    public_key TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Configuration audit log table
CREATE TABLE configuration_audit_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    table_name TEXT NOT NULL,
    operation TEXT NOT NULL CHECK (operation IN ('INSERT', 'UPDATE', 'DELETE')),
    old_values TEXT, -- JSON representation of old values
    new_values TEXT, -- JSON representation of new values
    changed_by TEXT, -- System or user who made the change
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert default configuration rows
INSERT INTO discord_configuration (id, bot_token, shadow_copy_channel_id, use_koog_classifier) 
VALUES (1, '', NULL, FALSE);

INSERT INTO llm_configuration (id, provider, model, api_key, base_url) 
VALUES (1, 'openrouter', 'mistralai/mistral-nemo', '', 'https://openrouter.ai/api/v1');

INSERT INTO logging_configuration (id, dataset_path, log_level, enable_json_logging) 
VALUES (1, 'dataset', 'INFO', TRUE);

INSERT INTO database_configuration (id, jdbc_url, maximum_pool_size, connection_timeout) 
VALUES (1, 'jdbc:sqlite:reppo-guardian.db', 10, 30000);

-- Create indexes for performance
CREATE INDEX idx_moderator_public_keys_discord_user_id ON moderator_public_keys(discord_user_id);
CREATE INDEX idx_configuration_audit_log_table_name ON configuration_audit_log(table_name);
CREATE INDEX idx_configuration_audit_log_created_at ON configuration_audit_log(created_at);

-- Create triggers for automatic updated_at timestamps
CREATE TRIGGER update_discord_configuration_updated_at 
    AFTER UPDATE ON discord_configuration
    FOR EACH ROW
BEGIN
    UPDATE discord_configuration SET updated_at = CURRENT_TIMESTAMP WHERE id = NEW.id;
END;

CREATE TRIGGER update_llm_configuration_updated_at 
    AFTER UPDATE ON llm_configuration
    FOR EACH ROW
BEGIN
    UPDATE llm_configuration SET updated_at = CURRENT_TIMESTAMP WHERE id = NEW.id;
END;

CREATE TRIGGER update_logging_configuration_updated_at 
    AFTER UPDATE ON logging_configuration
    FOR EACH ROW
BEGIN
    UPDATE logging_configuration SET updated_at = CURRENT_TIMESTAMP WHERE id = NEW.id;
END;

CREATE TRIGGER update_database_configuration_updated_at 
    AFTER UPDATE ON database_configuration
    FOR EACH ROW
BEGIN
    UPDATE database_configuration SET updated_at = CURRENT_TIMESTAMP WHERE id = NEW.id;
END;

CREATE TRIGGER update_moderator_public_keys_updated_at 
    AFTER UPDATE ON moderator_public_keys
    FOR EACH ROW
BEGIN
    UPDATE moderator_public_keys SET updated_at = CURRENT_TIMESTAMP WHERE id = NEW.id;
END;