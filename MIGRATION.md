# Migration Guide: JSON to SQLite Configuration

This guide helps you migrate from the old JSON-based configuration to the new SQLite-based configuration system.

## Overview of Changes

### Before (JSON + Environment Variables)
- Configuration stored in JSON files
- Settings managed through `SettingsManager.kt`
- Environment variables for sensitive data
- Manual configuration updates

### After (SQLite + Type-safe Configuration)
- Configuration stored in SQLite database
- Type-safe configuration classes
- Runtime configuration updates
- Automatic migration and backup
- Hot reload support

## Migration Process

### Step 1: Pre-Migration Preparation

1. **Backup Current Configuration**
   ```bash
   # Backup your existing configuration
   cp settings.json settings.json.backup
   cp .env .env.backup
   ```

2. **Stop the Bot**
   ```bash
   # Stop any running instances
   docker-compose down
   # or
   pkill -f reppo-guardian
   ```

3. **Update Dependencies**
   ```bash
   # Ensure you have the latest version
   git pull origin main
   ./gradlew build
   ```

### Step 2: Environment Variable Updates

Update your `.env` file with the new variables:

```bash
# Required (same as before)
DISCORD_BOT_TOKEN=your_discord_bot_token_here
SHADOW_COPY_CHANNEL_ID=your_shadow_copy_channel_id_here
OPENROUTER_API_KEY=your_openrouter_api_key_here

# New database configuration
DATABASE_URL=jdbc:sqlite:reppo-guardian.db
DB_MAX_POOL_SIZE=10
DB_MIN_IDLE=2
DB_CONNECTION_TIMEOUT=30000
DB_IDLE_TIMEOUT=600000
DB_MAX_LIFETIME=1800000

# New SQLite optimization
DB_ENABLE_WAL=true
DB_ENABLE_FK=true
DB_SYNC_MODE=NORMAL
DB_CACHE_SIZE=2000
DB_TEMP_STORE=MEMORY

# Enhanced logging configuration
DATASET_PATH=dataset
LOG_LEVEL=INFO
ENABLE_JSON_LOGGING=true
LOG_MAX_FILE_SIZE=100
LOG_MAX_FILES=10
LOG_ENABLE_CONSOLE=true
LOG_ENABLE_FILE=true

# Application configuration
APP_ENVIRONMENT=production
APP_DEBUG=false
HEALTH_CHECK_ENABLED=true
METRICS_ENABLED=true

# Security features (optional)
SECURITY_ENABLE_ENCRYPTION=false
BACKUP_ENABLED=true
BACKUP_INTERVAL_HOURS=24
BACKUP_RETENTION_DAYS=30
```

### Step 3: Automatic Migration

The migration process runs automatically on first startup:

1. **Start the Application**
   ```bash
   ./gradlew run
   # or
   docker-compose up -d
   ```

2. **Monitor Migration Logs**
   Look for these log messages:
   ```
   [INFO] Starting configuration migration...
   [INFO] Backing up existing configuration...
   [INFO] Migrating JSON settings to SQLite...
   [INFO] Migration completed successfully
   ```

### Step 4: Post-Migration Verification

1. **Check Database Creation**
   ```bash
   # Verify database file exists
   ls -la reppo-guardian.db
   
   # Check database structure
   sqlite3 reppo-guardian.db ".tables"
   ```

2. **Verify Configuration Values**
   ```bash
   # Use Discord commands to verify configuration
   /config get discord.bot.token
   /config get llm.model
   /config get logging.dataset_path
   ```

3. **Test Bot Functionality**
   - Send test messages to verify classification
   - Check shadow copy creation
   - Verify logging functionality

## Migration Details

### What Gets Migrated

| Old Setting | New Location | Notes |
|-------------|--------------|-------|
| `DISCORD_BOT_TOKEN` | `discord.bot.token` | Direct mapping |
| `SHADOW_COPY_CHANNEL_ID` | `discord.bot.shadow_copy_channel_id` | Direct mapping |
| `OPENROUTER_API_KEY` | `llm.api_key` | Direct mapping |
| `DATASET_PATH` | `logging.dataset_path` | Direct mapping |
| `USE_KOOG_CLASSIFIER` | `discord.bot.use_koog_classifier` | Direct mapping |

### New Configuration Options

The migration adds several new configuration options:

#### Database Optimization
- WAL mode for better concurrency
- Connection pooling with HikariCP
- Foreign key constraints
- Optimized cache settings

#### Enhanced Logging
- Structured JSON logging
- File rotation with size limits
- Configurable log levels
- SQL query logging (optional)

#### Health Monitoring
- Database health checks
- Configuration validation
- System resource monitoring
- Metrics collection

#### Security Features
- Configuration encryption
- Automatic backups
- Audit logging
- Access controls

### Configuration Validation

The new system validates all configuration values:

```kotlin
// Example validation rules
@Min(1) @Max(100)
val max_message_length: Int = 2000

@NotBlank
val token: String

@Pattern(regex = "^[a-zA-Z0-9_-]+$")
val model: String
```

## Rollback Plan

If you need to rollback:

1. **Stop the Application**
   ```bash
   docker-compose down
   ```

2. **Restore Backup**
   ```bash
   cp settings.json.backup settings.json
   cp .env.backup .env
   ```

3. **Remove SQLite Database**
   ```bash
   rm reppo-guardian.db
   ```

4. **Revert to Previous Version**
   ```bash
   git checkout previous-version-tag
   ./gradlew build
   ```

5. **Start Previous Version**
   ```bash
   ./gradlew run
   ```

## Troubleshooting

### Common Migration Issues

#### 1. Database Connection Failed
**Error**: `java.sql.SQLException: No suitable driver found`

**Solution**: Ensure SQLite JDBC driver is in classpath
```bash
./gradlew dependencies | grep sqlite
```

#### 2. Migration Timeout
**Error**: `Migration timeout after 30 seconds`

**Solution**: Increase migration timeout
```bash
DB_MIGRATION_TIMEOUT=60000
```

#### 3. Configuration Validation Errors
**Error**: `Configuration validation failed: token is required`

**Solution**: Check environment variables
```bash
echo $DISCORD_BOT_TOKEN
```

#### 4. Permission Denied
**Error**: `Permission denied: reppo-guardian.db`

**Solution**: Check file permissions
```bash
chmod 664 reppo-guardian.db
chown appuser:appgroup reppo-guardian.db
```

### Debug Mode

Enable debug mode for detailed migration logs:

```bash
APP_DEBUG=true
LOG_LEVEL=DEBUG
LOG_SQL_QUERIES=true
```

### Manual Migration

If automatic migration fails, you can migrate manually:

1. **Export JSON Configuration**
   ```kotlin
   // Use the old SettingsManager to export
   val settings = SettingsManager.load()
   val json = Json.encodeToString(settings)
   ```

2. **Import to SQLite**
   ```kotlin
   // Use the new ConfigurationRepository
   val repository = ConfigurationRepository(database)
   repository.importFromJson(json)
   ```

## Performance Considerations

### Database Performance

The SQLite configuration is optimized for production:

- **WAL Mode**: Allows concurrent reads/writes
- **Connection Pooling**: Reuses connections efficiently
- **Prepared Statements**: Caches SQL execution plans
- **Indexing**: Optimizes configuration lookups

### Migration Performance

- **Batch Operations**: Migrates settings in batches
- **Transaction Safety**: Ensures data consistency
- **Progress Tracking**: Shows migration progress
- **Error Recovery**: Handles partial failures

## Security Considerations

### Sensitive Data

- **Encryption**: Optional encryption for sensitive values
- **Access Controls**: Database file permissions
- **Audit Logging**: Tracks configuration changes
- **Backup Security**: Encrypted backup files

### Migration Security

- **Validation**: Input sanitization during migration
- **Rollback Safety**: Safe rollback procedures
- **Data Integrity**: Checksums for migrated data
- **Access Logging**: Audit trail for migration

## Next Steps

After migration:

1. **Update Monitoring**: Monitor database performance
2. **Configure Backups**: Set up automated backups
3. **Update Documentation**: Update internal documentation
4. **Train Team**: Train team on new configuration system
5. **Plan Upgrades**: Plan future upgrade procedures

## Support

If you encounter issues during migration:

1. Check the application logs for detailed error messages
2. Verify all environment variables are set correctly
3. Ensure file permissions are correct
4. Review this troubleshooting guide
5. Create an issue with detailed error information

For additional support, see the [Troubleshooting Guide](TROUBLESHOOTING.md).