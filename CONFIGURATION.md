# Configuration Guide

This comprehensive guide covers all aspects of configuring Reppo Guardian with the new SQLite-based configuration system.

## Table of Contents

1. [Configuration Architecture](#configuration-architecture)
2. [Core Configuration Sections](#core-configuration-sections)
3. [Environment Variables](#environment-variables)
4. [Configuration Examples](#configuration-examples)
5. [Best Practices](#best-practices)
6. [Advanced Configuration](#advanced-configuration)
7. [Runtime Configuration Management](#runtime-configuration-management)
8. [Configuration Validation](#configuration-validation)
9. [Security Considerations](#security-considerations)

## Configuration Architecture

### Design Principles

The new configuration system is built on these principles:

- **Type Safety**: All configuration values are strongly typed
- **Validation**: Automatic validation at startup and runtime
- **Persistence**: Configuration stored in SQLite database
- **Hot Reload**: Runtime configuration updates without restart
- **Migration**: Automatic migration from previous versions
- **Security**: Optional encryption for sensitive values

### Configuration Layers

Configuration is loaded in this order (later layers override earlier ones):

1. **Default Values**: Built-in defaults in configuration classes
2. **YAML Configuration**: Values from `application.yaml`
3. **Environment Variables**: Runtime environment overrides
4. **Database Values**: Runtime configuration changes
5. **Command Line Arguments**: Runtime overrides (for testing)

### Configuration Classes

```kotlin
// Core configuration structure
data class ApplicationConfiguration(
    val discord: DiscordConfiguration,
    val llm: LLMConfiguration,
    val database: DatabaseConfiguration,
    val logging: LoggingConfiguration,
    val application: ApplicationSettings,
    val moderation: ModerationConfiguration
)

// Type-safe configuration with validation
data class DiscordConfiguration(
    @field:NotBlank val bot: BotConfiguration,
    @field:Valid val koogClassifier: KoogClassifierConfiguration
)
```

## Core Configuration Sections

### 1. Discord Bot Configuration

```yaml
discord:
    bot:
        token: "${DISCORD_BOT_TOKEN}"
        shadow_copy_channel_id: "${SHADOW_COPY_CHANNEL_ID}"
        use_koog_classifier: "${USE_KOOG_CLASSIFIER:false}"
        max_message_length: 2000
        command_prefix: "!"
        admin_role_id: "${DISCORD_ADMIN_ROLE_ID:}"
        moderator_role_id: "${DISCORD_MODERATOR_ROLE_ID:}"
    koog_classifier:
        enabled: "${USE_KOOG_CLASSIFIER:false}"
        provider: "openrouter"
        model: "mistralai/mistral-nemo"
        confidence_threshold: 0.7
        timeout_ms: 30000
```

#### Key Settings

| Setting | Type | Required | Default | Description |
|---------|------|----------|---------|-------------|
| `token` | String | Yes | - | Discord bot token |
| `shadow_copy_channel_id` | String | Yes | - | Channel for shadow copies |
| `use_koog_classifier` | Boolean | No | false | Use Koog classifier |
| `max_message_length` | Int | No | 2000 | Maximum message length to process |
| `command_prefix` | String | No | "!" | Prefix for bot commands |

#### Best Practices

- Use environment variables for sensitive values like tokens
- Set appropriate role IDs for moderation features
- Adjust `max_message_length` based on your server's needs
- Enable Koog classifier for better accuracy

### 2. LLM Configuration

```yaml
llm:
    provider: "${LLM_PROVIDER:openrouter}"
    model: "${LLM_MODEL:mistralai/mistral-nemo}"
    api_key: "${OPENROUTER_API_KEY}"
    base_url: "${OPENROUTER_BASE_URL:https://openrouter.ai/api/v1}"
    temperature: "${LLM_TEMPERATURE:0.7}"
    max_tokens: "${LLM_MAX_TOKENS:1000}"
    timeout_ms: "${LLM_TIMEOUT_MS:30000}"
    retry_attempts: "${LLM_RETRY_ATTEMPTS:3}"
    retry_delay_ms: "${LLM_RETRY_DELAY_MS:1000}"
```

#### Provider-Specific Settings

**OpenRouter Configuration:**
```yaml
llm:
    provider: "openrouter"
    model: "mistralai/mistral-nemo"
    base_url: "https://openrouter.ai/api/v1"
    api_key: "your-openrouter-api-key"
```

**OpenAI Configuration:**
```yaml
llm:
    provider: "openai"
    model: "gpt-4"
    base_url: "https://api.openai.com/v1"
    api_key: "your-openai-api-key"
```

**Custom Provider:**
```yaml
llm:
    provider: "custom"
    model: "custom-model"
    base_url: "https://your-provider.com/api/v1"
    api_key: "your-api-key"
    custom_headers:
        Authorization: "Bearer your-token"
        X-Custom-Header: "value"
```

#### Performance Tuning

| Setting | Recommended Range | Impact |
|---------|-------------------|--------|
| `temperature` | 0.1-1.0 | Response creativity |
| `max_tokens` | 100-2000 | Response length |
| `timeout_ms` | 10000-60000 | Request timeout |
| `retry_attempts` | 1-5 | Error resilience |

### 3. Database Configuration

```yaml
database:
    jdbc_url: "${DATABASE_URL:jdbc:sqlite:reppo-guardian.db}"
    connection_pool:
        maximum_pool_size: "${DB_MAX_POOL_SIZE:10}"
        minimum_idle: "${DB_MIN_IDLE:2}"
        connection_timeout_ms: "${DB_CONNECTION_TIMEOUT:30000}"
        idle_timeout_ms: "${DB_IDLE_TIMEOUT:600000}"
        max_lifetime_ms: "${DB_MAX_LIFETIME:1800000}"
    sqlite:
        enable_wal_mode: "${DB_ENABLE_WAL:true}"
        enable_foreign_keys: "${DB_ENABLE_FK:true}"
        synchronous_mode: "${DB_SYNC_MODE:NORMAL}"
        cache_size_kb: "${DB_CACHE_SIZE:2000}"
        temp_store: "${DB_TEMP_STORE:MEMORY}"
```

#### Connection Pool Optimization

```yaml
# High-traffic server
database:
    connection_pool:
        maximum_pool_size: 20
        minimum_idle: 5
        connection_timeout_ms: 10000
        idle_timeout_ms: 300000
        max_lifetime_ms: 900000

# Low-resource server
database:
    connection_pool:
        maximum_pool_size: 5
        minimum_idle: 1
        connection_timeout_ms: 60000
        idle_timeout_ms: 1200000
        max_lifetime_ms: 3600000
```

#### SQLite Performance Tuning

```yaml
# Maximum performance
database:
    sqlite:
        enable_wal_mode: true
        enable_foreign_keys: true
        synchronous_mode: "OFF"  # Faster but less safe
        cache_size_kb: 10000
        temp_store: "MEMORY"

# Balanced performance
database:
    sqlite:
        enable_wal_mode: true
        enable_foreign_keys: true
        synchronous_mode: "NORMAL"
        cache_size_kb: 2000
        temp_store: "MEMORY"

# Maximum safety
database:
    sqlite:
        enable_wal_mode: false
        enable_foreign_keys: true
        synchronous_mode: "FULL"
        cache_size_kb: 1000
        temp_store: "FILE"
```

### 4. Logging Configuration

```yaml
logging:
    dataset_path: "${DATASET_PATH:dataset}"
    log_level: "${LOG_LEVEL:INFO}"
    enable_json_logging: "${ENABLE_JSON_LOGGING:true}"
    max_file_size_mb: "${LOG_MAX_FILE_SIZE:100}"
    max_files: "${LOG_MAX_FILES:10}"
    enable_console_logging: "${LOG_ENABLE_CONSOLE:true}"
    enable_file_logging: "${LOG_ENABLE_FILE:true}"
    log_sql_queries: "${LOG_SQL_QUERIES:false}"
    log_slow_queries_ms: "${LOG_SLOW_QUERIES_MS:1000}"
```

#### Log Level Configuration

| Level | Use Case | When to Use |
|-------|----------|-------------|
| `ERROR` | Production | Minimal logging, errors only |
| `WARN` | Production | Important warnings |
| `INFO` | Production | General operational info |
| `DEBUG` | Development | Detailed debugging |
| `TRACE` | Development | Very detailed tracing |

#### File Rotation Strategy

```yaml
# High-volume logging
logging:
    max_file_size_mb: 50
    max_files: 20

# Low-volume logging
logging:
    max_file_size_mb: 200
    max_files: 5

# Archive strategy
logging:
    max_file_size_mb: 100
    max_files: 30
    archive_format: "gzip"
```

## Environment Variables

### Required Variables

These variables must be set for the bot to function:

```bash
# Core functionality
DISCORD_BOT_TOKEN=your_bot_token_here
SHADOW_COPY_CHANNEL_ID=your_channel_id_here
OPENROUTER_API_KEY=your_api_key_here
```

### Optional Variables

Enhance functionality with these optional variables:

```bash
# Database optimization
DATABASE_URL=jdbc:sqlite:reppo-guardian.db
DB_MAX_POOL_SIZE=10
DB_ENABLE_WAL=true

# LLM customization
LLM_PROVIDER=openrouter
LLM_MODEL=mistralai/mistral-nemo
LLM_TEMPERATURE=0.7

# Feature toggles
USE_KOOG_CLASSIFIER=true
SECURITY_ENABLE_ENCRYPTION=true
BACKUP_ENABLED=true

# Performance tuning
LOG_LEVEL=INFO
HEALTH_CHECK_ENABLED=true
METRICS_ENABLED=true
```

### Variable Naming Convention

Follow this naming convention for consistency:

```bash
# Section_Subsection_Property
DISCORD_BOT_TOKEN
DISCORD_ADMIN_ROLE_ID
LLM_PROVIDER
LLM_MODEL
DB_MAX_POOL_SIZE
LOG_LEVEL
```

## Configuration Examples

### Development Environment

```yaml
# application.yaml
ktor:
    application:
        modules:
            - su.dunkan.ApplicationKt.module
    deployment:
        port: 8080
        host: "localhost"

discord:
    bot:
        token: "${DISCORD_BOT_TOKEN}"
        shadow_copy_channel_id: "${SHADOW_COPY_CHANNEL_ID}"
        use_koog_classifier: true
        max_message_length: 500  # Shorter for testing

llm:
    provider: "openrouter"
    model: "mistralai/mistral-nemo"
    temperature: 0.5  # More consistent for testing
    timeout_ms: 10000  # Faster feedback

database:
    jdbc_url: "jdbc:sqlite:dev-reppo-guardian.db"
    sqlite:
        synchronous_mode: "OFF"  # Faster for development

logging:
    log_level: "DEBUG"
    log_sql_queries: true
    enable_console_logging: true
    max_file_size_mb: 10  # Smaller files for testing

application:
    environment: "development"
    debug: true
    health_check:
        enabled: true
        interval_seconds: 30  # More frequent checks
```

### Production Environment

```yaml
# application.yaml
ktor:
    deployment:
        port: 8080
        host: "0.0.0.0"

discord:
    bot:
        token: "${DISCORD_BOT_TOKEN}"
        shadow_copy_channel_id: "${SHADOW_COPY_CHANNEL_ID}"
        use_koog_classifier: true
        max_message_length: 2000
        admin_role_id: "${DISCORD_ADMIN_ROLE_ID}"
        moderator_role_id: "${DISCORD_MODERATOR_ROLE_ID}"

llm:
    provider: "${LLM_PROVIDER:openrouter}"
    model: "${LLM_MODEL:mistralai/mistral-nemo}"
    temperature: "${LLM_TEMPERATURE:0.7}"
    timeout_ms: 30000
    retry_attempts: 3

database:
    jdbc_url: "${DATABASE_URL:jdbc:sqlite:reppo-guardian.db}"
    connection_pool:
        maximum_pool_size: 20
        minimum_idle: 5
        connection_timeout_ms: 10000
    sqlite:
        enable_wal_mode: true
        synchronous_mode: "NORMAL"
        cache_size_kb: 5000

logging:
    log_level: "INFO"
    enable_json_logging: true
    max_file_size_mb: 100
    max_files: 10
    log_sql_queries: false

application:
    environment: "production"
    debug: false
    health_check:
        enabled: true
        interval_seconds: 60
    security:
        enable_encryption: true
    backup:
        enabled: true
        interval_hours: 24
        retention_days: 30
```

### High-Traffic Environment

```yaml
# Optimized for high message volume
database:
    connection_pool:
        maximum_pool_size: 50
        minimum_idle: 10
        connection_timeout_ms: 5000
        idle_timeout_ms: 180000
        max_lifetime_ms: 600000
    sqlite:
        enable_wal_mode: true
        synchronous_mode: "OFF"  # Maximum performance
        cache_size_kb: 20000
        temp_store: "MEMORY"

logging:
    log_level: "WARN"  # Reduce log volume
    max_file_size_mb: 500
    max_files: 50
    enable_file_logging: true
    enable_console_logging: false

llm:
    timeout_ms: 10000  # Faster timeouts
    retry_attempts: 2  # Fewer retries
    max_tokens: 500  # Shorter responses

application:
    health_check:
        interval_seconds: 30  # More frequent monitoring
    metrics:
        enabled: true
        collection_interval_seconds: 15
```

## Best Practices

### 1. Security

```yaml
# Enable encryption for production
security:
    enable_encryption: true
    encryption_key: "${SECURITY_ENCRYPTION_KEY}"

# Use environment variables for secrets
discord:
    bot:
        token: "${DISCORD_BOT_TOKEN}"  # Never hardcode
llm:
    api_key: "${OPENROUTER_API_KEY}"  # Never hardcode
```

### 2. Performance

```yaml
# Optimize connection pool for your load
database:
    connection_pool:
        maximum_pool_size: ${DB_MAX_POOL_SIZE:10}
        minimum_idle: ${DB_MIN_IDLE:2}

# Enable WAL mode for better concurrency
database:
    sqlite:
        enable_wal_mode: true
```

### 3. Reliability

```yaml
# Configure retries and timeouts
llm:
    timeout_ms: 30000
    retry_attempts: 3
    retry_delay_ms: 1000

# Enable health checks
application:
    health_check:
        enabled: true
        interval_seconds: 60
```

### 4. Monitoring

```yaml
# Enable comprehensive logging
logging:
    log_level: "INFO"
    enable_json_logging: true
    log_sql_queries: false  # Enable for debugging only

# Enable metrics collection
application:
    metrics:
        enabled: true
        collection_interval_seconds: 30
```

## Advanced Configuration

### Custom Configuration Classes

Create custom configuration for your specific needs:

```kotlin
@Serializable
data class CustomConfiguration(
    @field:Min(1) @field:Max(1000)
    val custom_threshold: Int = 50,
    
    @field:NotBlank
    val custom_api_endpoint: String,
    
    @field:Valid
    val nested_config: NestedConfiguration
)

@Serializable
data class NestedConfiguration(
    val enabled: Boolean = true,
    val timeout_ms: Long = 5000
)
```

### Configuration Validation

Implement custom validation logic:

```kotlin
@ConfigurationValidator
class CustomConfigurationValidator {
    fun validate(config: CustomConfiguration): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()
        
        if (config.custom_threshold > 100) {
            errors.add(ValidationError("threshold", "Must be <= 100"))
        }
        
        return errors
    }
}
```

### Dynamic Configuration

Update configuration at runtime:

```kotlin
// Update single value
configurationRepository.update("llm.temperature", 0.8)

// Update nested value
configurationRepository.update("discord.bot.max_message_length", 3000)

// Bulk update
configurationRepository.updateAll(mapOf(
    "llm.temperature" to 0.8,
    "llm.max_tokens" to 1500,
    "logging.log_level" to "DEBUG"
))
```

## Runtime Configuration Management

### Discord Commands

Manage configuration through Discord commands:

```bash
# View configuration
/config get llm.model
/config get discord.bot.max_message_length

# Update configuration
/config set llm.temperature 0.8
/config set logging.log_level DEBUG

# List all configuration
/config list

# Validate configuration
/config validate

# Reload configuration
/config reload
```

### REST API

Manage configuration via REST API:

```bash
# Get configuration
GET /api/config
GET /api/config/llm.model

# Update configuration
PUT /api/config/llm.temperature
Content-Type: application/json
{"value": 0.8}

# Validate configuration
POST /api/config/validate

# Export/Import configuration
GET /api/config/export
POST /api/config/import
```

### Configuration Events

Listen for configuration changes:

```kotlin
@ConfigurationListener
class ConfigurationChangeListener {
    @EventListener
    fun onConfigurationChanged(event: ConfigurationChangedEvent) {
        logger.info("Configuration changed: ${event.key} = ${event.newValue}")
        
        // React to specific changes
        if (event.key == "logging.log_level") {
            updateLogLevel(event.newValue as String)
        }
    }
}
```

## Configuration Validation

### Built-in Validators

The system includes several built-in validators:

```kotlin
// Type validation
@field:Min(1) @field:Max(1000)
val max_message_length: Int

// String validation
@field:NotBlank @field:Size(max = 255)
val token: String

// Pattern validation
@field:Pattern(regex = "^[a-zA-Z0-9._-]+$")
val model: String

// Nested validation
@field:Valid
val database: DatabaseConfiguration
```

### Custom Validation Rules

Add custom validation logic:

```kotlin
@ConfigurationValidator
class LLMConfigurationValidator {
    fun validate(config: LLMConfiguration): ValidationResult {
        return when {
            config.temperature < 0 || config.temperature > 2 -> 
                ValidationResult.invalid("Temperature must be between 0 and 2")
            config.max_tokens < 1 || config.max_tokens > 4000 -> 
                ValidationResult.invalid("Max tokens must be between 1 and 4000")
            else -> ValidationResult.valid()
        }
    }
}
```

### Validation Reports

Generate detailed validation reports:

```kotlin
val report = configurationValidator.validateAll()
report.errors.forEach { error ->
    logger.error("Configuration error: ${error.path} - ${error.message}")
}

report.warnings.forEach { warning ->
    logger.warn("Configuration warning: ${warning.path} - ${warning.message}")
}
```

## Security Considerations

### Sensitive Data Protection

```yaml
# Enable encryption for sensitive values
security:
    enable_encryption: true
    encryption_key: "${SECURITY_ENCRYPTION_KEY}"
    encrypted_fields:
        - "discord.bot.token"
        - "llm.api_key"
        - "security.encryption_key"
```

### Access Control

Implement role-based access control:

```kotlin
@ConfigurationAccessControl
class ConfigurationAccessControl {
    fun canUpdate(userId: String, key: String): Boolean {
        val userRole = getUserRole(userId)
        val requiredRole = getRequiredRoleForConfig(key)
        
        return hasPermission(userRole, requiredRole)
    }
    
    private fun getRequiredRoleForConfig(key: String): String {
        return when {
            key.startsWith("security.") -> "ADMIN"
            key.startsWith("discord.bot.token") -> "ADMIN"
            key.startsWith("llm.api_key") -> "ADMIN"
            else -> "MODERATOR"
        }
    }
}
```

### Audit Logging

Track all configuration changes:

```kotlin
@ConfigurationAuditor
class ConfigurationAuditor {
    fun auditChange(
        userId: String,
        key: String,
        oldValue: Any?,
        newValue: Any?,
        timestamp: Instant = Instant.now()
    ) {
        val auditEntry = ConfigurationAuditEntry(
            userId = userId,
            key = key,
            oldValue = oldValue,
            newValue = newValue,
            timestamp = timestamp,
            ipAddress = getCurrentIpAddress(),
            userAgent = getCurrentUserAgent()
        )
        
        auditRepository.save(auditEntry)
    }
}
```

### Backup and Recovery

Implement secure backup procedures:

```yaml
backup:
    enabled: true
    interval_hours: 24
    retention_days: 30
    path: "backups"
    encryption: true
    compression: true
    remote_backup:
        enabled: false
        endpoint: "${BACKUP_ENDPOINT}"
        credentials: "${BACKUP_CREDENTIALS}"
```

This comprehensive configuration guide provides all the information needed to effectively configure and manage Reppo Guardian in any environment.