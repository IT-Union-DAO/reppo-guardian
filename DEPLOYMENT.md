# Deployment Guide

This guide covers deploying Reppo Guardian with the new SQLite-based configuration system, supporting both Docker and traditional deployment methods.

## Prerequisites

### System Requirements

**Minimum Requirements:**
- CPU: 2 cores
- Memory: 4GB RAM
- Storage: 10GB available space
- Network: Stable internet connection
- OS: Linux (Ubuntu 20.04+), macOS, or Windows

**Recommended Requirements:**
- CPU: 4+ cores
- Memory: 8GB+ RAM
- Storage: 50GB+ SSD
- Network: High-speed connection
- OS: Linux (Ubuntu 22.04+ LTS)

### Environment Variables
Required environment variables:

```bash
# Discord Configuration
DISCORD_BOT_TOKEN=your_discord_bot_token
SHADOW_COPY_CHANNEL_ID=your_shadow_copy_channel_id

# LLM Configuration  
OPENROUTER_API_KEY=your_openrouter_api_key
OPENROUTER_BASE_URL=https://openrouter.ai/api/v1

# Database Configuration (New)
DATABASE_URL=jdbc:sqlite:reppo-guardian.db
DB_MAX_POOL_SIZE=10
DB_ENABLE_WAL=true

# Data Storage
DATASET_PATH=dataset  # Optional, defaults to "dataset"

# Application Configuration (New)
APP_ENVIRONMENT=production
LOG_LEVEL=INFO
SECURITY_ENABLE_ENCRYPTION=false
BACKUP_ENABLED=true
```

### Discord Bot Setup
1. Create a Discord application at https://discord.com/developers/applications
2. Create a bot user and get the token
3. Create a private channel for shadow copies (moderator-only)
4. Get the channel ID for shadow copy storage
5. Invite bot to your server with required permissions:
   - Read Messages
   - Send Messages
   - Manage Messages
   - Read Message History

### OpenRouter Setup
1. Create account at https://openrouter.ai/
2. Get API key
3. Ensure MistralAI/Mistral-Nemo model is available

## Local Development

### Using Docker Compose
```bash
# Copy environment file
cp .env.example .env
# Edit .env with your values

# Start bot with SQLite database
docker-compose up -d

# View logs
docker-compose logs -f

# Access database for debugging
docker-compose exec reppo-guardian sqlite3 /app/data/reppo-guardian.db
```

### Using Gradle
```bash
# Set environment variables
export DISCORD_BOT_TOKEN=your_token
export SHADOW_COPY_CHANNEL_ID=your_channel_id
export OPENROUTER_API_KEY=your_api_key
export DATABASE_URL=jdbc:sqlite:dev-reppo-guardian.db

# Run bot
./gradlew run

# Database will be created automatically on first run
```

### Development Database Setup
The new SQLite-based configuration automatically:
- Creates database file on first startup
- Runs database migrations
- Validates configuration
- Sets up default values

### Using Gradle
```bash
# Set environment variables
export DISCORD_BOT_TOKEN=your_token
export SHADOW_COPY_CHANNEL_ID=your_channel_id
export OPENROUTER_API_KEY=your_api_key

# Run the bot
./gradlew run
```

## Production Deployment

### Docker Compose (Recommended)
```bash
# Production docker-compose.yml
version: '3.8'

services:
  reppo-guardian:
    build: .
    container_name: reppo-guardian
    restart: unless-stopped
    environment:
      - DISCORD_BOT_TOKEN=${DISCORD_BOT_TOKEN}
      - SHADOW_COPY_CHANNEL_ID=${SHADOW_COPY_CHANNEL_ID}
      - OPENROUTER_API_KEY=${OPENROUTER_API_KEY}
      - DATABASE_URL=jdbc:sqlite:/app/data/reppo-guardian.db
      - DATASET_PATH=/app/data/dataset
      - LOG_LEVEL=WARN
      - APP_ENVIRONMENT=production
      - DB_MAX_POOL_SIZE=20
      - DB_ENABLE_WAL=true
      - BACKUP_ENABLED=true
      - SECURITY_ENABLE_ENCRYPTION=true
    volumes:
      - ./data:/app/data
      - ./logs:/app/logs
      - ./backups:/app/backups
    ports:
      - "8080:8080"
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/health"]
      interval: 30s
      timeout: 10s
      retries: 3

# Deploy
docker-compose -f docker-compose.prod.yml up -d
```

### CI/CD Pipeline
The GitHub Actions workflow automatically:
1. Builds application with new configuration system
2. Creates Docker image with SQLite support
3. Pushes to Docker registry
4. Deploys to production server
5. Runs database migrations automatically

### Manual Deployment
```bash
# Build Docker image
docker build -t reppo-guardian:latest .

# Run with persistent data volume
docker run -d \
  --env-file .env \
  -v reppo-data:/app/data \
  -v reppo-logs:/app/logs \
  --name reppo-guardian \
  reppo-guardian:latest

# Database migrations run automatically on startup
```

## Configuration

### New SQLite-Based Configuration
The application now uses a comprehensive SQLite-based configuration system. Edit `src/main/resources/application.yaml`:

```yaml
# Discord Bot Configuration
discord:
    bot:
        token: "${DISCORD_BOT_TOKEN}"
        shadow_copy_channel_id: "${SHADOW_COPY_CHANNEL_ID}"
        use_koog_classifier: "${USE_KOOG_CLASSIFIER:false}"
        max_message_length: 2000
        command_prefix: "!"
        admin_role_id: "${DISCORD_ADMIN_ROLE_ID:}"
        moderator_role_id: "${DISCORD_MODERATOR_ROLE_ID:}"

# LLM Configuration
llm:
    provider: "${LLM_PROVIDER:openrouter}"
    model: "${LLM_MODEL:mistralai/mistral-nemo}"
    api_key: "${OPENROUTER_API_KEY}"
    base_url: "${OPENROUTER_BASE_URL:https://openrouter.ai/api/v1}"
    temperature: "${LLM_TEMPERATURE:0.7}"
    max_tokens: "${LLM_MAX_TOKENS:1000}"
    timeout_ms: "${LLM_TIMEOUT_MS:30000}"
    retry_attempts: "${LLM_RETRY_ATTEMPTS:3}"

# Database Configuration (New)
database:
    jdbc_url: "${DATABASE_URL:jdbc:sqlite:reppo-guardian.db}"
    connection_pool:
        maximum_pool_size: "${DB_MAX_POOL_SIZE:10}"
        minimum_idle: "${DB_MIN_IDLE:2}"
        connection_timeout_ms: "${DB_CONNECTION_TIMEOUT:30000}"
    sqlite:
        enable_wal_mode: "${DB_ENABLE_WAL:true}"
        enable_foreign_keys: "${DB_ENABLE_FK:true}"
        synchronous_mode: "${DB_SYNC_MODE:NORMAL}"
        cache_size_kb: "${DB_CACHE_SIZE:2000}"

# Logging Configuration
logging:
    dataset_path: "${DATASET_PATH:dataset}"
    log_level: "${LOG_LEVEL:INFO}"
    enable_json_logging: "${ENABLE_JSON_LOGGING:true}"
    max_file_size_mb: "${LOG_MAX_FILE_SIZE:100}"
    max_files: "${LOG_MAX_FILES:10}"

# Application Configuration (New)
application:
    name: "Reppo Guardian"
    version: "1.0.0"
    environment: "${APP_ENVIRONMENT:development}"
    debug: "${APP_DEBUG:false}"
    health_check:
        enabled: "${HEALTH_CHECK_ENABLED:true}"
        interval_seconds: "${HEALTH_CHECK_INTERVAL:60}"
    security:
        enable_encryption: "${SECURITY_ENABLE_ENCRYPTION:false}"
        encryption_key: "${SECURITY_ENCRYPTION_KEY:}"
    backup:
        enabled: "${BACKUP_ENABLED:true}"
        interval_hours: "${BACKUP_INTERVAL_HOURS:24}"
        retention_days: "${BACKUP_RETENTION_DAYS:30}"
```

### Configuration Management
- **Database Storage**: All configuration stored in SQLite database
- **Runtime Updates**: Configuration can be updated without restart
- **Validation**: Automatic validation of all configuration values
- **Migration**: Automatic migration from JSON to SQLite on first startup
- **Backup**: Automatic configuration backups with encryption support

## Monitoring

### Health Checks
- HTTP endpoint: `http://localhost:8080/health`
- Database health: Automatic SQLite connection checks
- Configuration validation: Runtime configuration monitoring
- Docker health check runs every 30 seconds
- Container restarts on health check failure

### Logs
- Application logs: `docker-compose logs`
- Dataset logs: `dataset/logs-YYYY-MM-DD.jsonl`
- Database logs: SQLite query logging (configurable)
- Configuration changes: Audit trail in database
- Error logs: Check container logs for exceptions

### Database Monitoring
```bash
# Check database status
docker-compose exec reppo-guardian sqlite3 /app/data/reppo-guardian.db ".tables"

# Monitor database size
docker-compose exec reppo-guardian ls -lh /app/data/reppo-guardian.db

# Check configuration values
docker-compose exec reppo-guardian sqlite3 /app/data/reppo-guardian.db "SELECT * FROM configuration;"
```

## Security

### Secrets Management
- Use environment variables for all sensitive data
- Never commit secrets to version control
- Use GitHub Secrets for CI/CD
- Rotate API keys regularly
- **New**: Configuration encryption support for sensitive values

### Database Security
- SQLite database with file permissions
- Optional encryption for configuration values
- Automatic backup with encryption
- Audit logging for configuration changes

### Network Security
- Bot runs in Docker container
- Only necessary ports exposed
- Non-root user for execution
- Private shadow copy channels
- **New**: Database access controls and validation

### Configuration Security
```bash
# Enable configuration encryption
SECURITY_ENABLE_ENCRYPTION=true
SECURITY_ENCRYPTION_KEY=your_32_character_key

# Secure database file
chmod 600 reppo-guardian.db
chown appuser:appgroup reppo-guardian.db
```

## Troubleshooting

### Common Issues

1. **Bot doesn't start**
   - Check DISCORD_BOT_TOKEN is set correctly
   - Verify bot has proper permissions
   - Check network connectivity
   - **New**: Check database initialization logs

2. **LLM classification fails**
   - Verify OPENROUTER_API_KEY is valid
   - Check OpenRouter service status
   - Ensure model is available
   - **New**: Check LLM configuration in database

3. **Shadow copies not created**
   - Verify SHADOW_COPY_CHANNEL_ID is correct
   - Check bot has permission to post in channel
   - Ensure channel is accessible
   - **New**: Check Discord configuration in database

4. **Dataset not logging**
   - Check DATASET_PATH permissions
   - Verify disk space available
   - Check file system permissions
   - **New**: Check logging configuration in database

5. **Database Issues (New)**
   - Check DATABASE_URL is correct
   - Verify file permissions for database
   - Check SQLite WAL mode settings
   - Monitor database file size

6. **Configuration Issues (New)**
   - Check configuration validation logs
   - Verify environment variable names
   - Check database migration status
   - Review configuration audit trail

### Debug Mode
Set log level to DEBUG in application.yaml:

```yaml
logging:
  log_level: "DEBUG"
  log_sql_queries: true  # New: Enable SQL query logging
```

### Database Debugging
```bash
# Check database tables
docker-compose exec reppo-guardian sqlite3 /app/data/reppo-guardian.db ".schema"

# Check configuration values
docker-compose exec reppo-guardian sqlite3 /app/data/reppo-guardian.db "SELECT key, value FROM configuration;"

# Check migration status
docker-compose exec reppo-guardian sqlite3 /app/data/reppo-guardian.db "SELECT * FROM flyway_schema_history;"
```

## Maintenance

### Log Rotation
- Daily log file rotation at midnight
- Automatic cleanup of old logs (configure as needed)
- Monitor disk space usage
- **New**: Database backup and rotation

### Database Maintenance
- Automatic SQLite VACUUM operations
- Configuration backup every 24 hours
- Database integrity checks
- Migration history tracking

### Updates
- CI/CD pipeline handles automatic updates
- Manual updates: pull latest code and redeploy
- Backup configuration before updates
- **New**: Automatic configuration migration on updates

### Configuration Management
- Runtime configuration updates via Discord commands
- Configuration audit trail
- Automatic validation of changes
- Rollback support for configuration changes

## Migration from Previous Versions

### Automatic Migration
On first startup, the system automatically:
1. Detects existing JSON configuration
2. Creates backup of current settings
3. Migrates settings to SQLite database
4. Validates migrated configuration
5. Starts with new configuration system

### Manual Migration
If automatic migration fails:
```bash
# Export old configuration
java -jar reppo-guardian.jar --export-config > old-config.json

# Import to new system
java -jar reppo-guardian.jar --import-config old-config.json
```

## Support

Refer to tg-admin bot repository for additional infrastructure patterns:
https://github.com/IT-Union-DAO/tg-admin

For configuration-specific issues, see:
- [Configuration Guide](CONFIGURATION.md)
- [Migration Guide](MIGRATION.md)
- [Troubleshooting Guide](TROUBLESHOOTING.md)