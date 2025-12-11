# Migrate to SQLite with Discord Dump Command

## Summary

This change migrates application settings and annotated data from JSON files to SQLite database using Expose ORM, adds Flyway for database migrations, includes SQLite in Docker Compose, and implements a Discord command to dump scam validation content to JSONL files sent to moderation chat.

## Problem Statement

Currently, the application uses JSON files for settings persistence and JSONL files for scam validation logs. This approach has several limitations:

- **Scalability**: JSON files become inefficient with large datasets
- **Querying**: Limited ability to query and filter scam validation data
- **Concurrency**: File-based storage has concurrency limitations
- **Data Integrity**: No transaction support for complex operations
- **Moderation Access**: No easy way for moderators to access filtered scam data

## Proposed Solution

1. **Migrate to SQLite**: Replace JSON settings with SQLite database using Expose ORM
2. **Add Flyway**: Implement database schema migrations with Flyway
3. **Docker Integration**: Add SQLite service to docker-compose.yml
4. **Discord Dump Command**: Create command to dump scam validation data to JSONL files
5. **Database Schema**: Design schema for settings and scam validation data

## Benefits

- **Performance**: Better query performance with indexed database
- **Scalability**: Handle larger datasets efficiently
- **Querying**: Complex queries and filtering capabilities
- **Transactions**: ACID compliance for data integrity
- **Moderation**: Easy access to scam data through Discord commands
- **Migration**: Version-controlled database schema changes

## Files to be Modified

- `build.gradle.kts` - Add Expose, Flyway, and SQLite dependencies
- `docker-compose.yml` - Add SQLite service
- `SettingsManager.kt` - Replace JSON with database operations
- `JsonlLogger.kt` - Update to use database for logging
- `Application.kt` - Initialize database and migrations

## New Files to be Created

- `database/DatabaseManager.kt` - Expose database configuration
- `database/tables/SettingsTable.kt` - Settings table definition
- `database/tables/ScamLogTable.kt` - Scam validation log table definition
- `database/migrations/` - Flyway migration files
- `commands/DumpScamDataCommand.kt` - Discord dump command
- `model/DatabaseSettings.kt` - Database entity models

## Implementation Strategy

1. Add database dependencies and configure Expose
2. Create database schema with Flyway migrations
3. Implement database entities and table definitions
4. Migrate SettingsManager to use database
5. Update JsonlLogger to store data in database
6. Create Discord dump command for JSONL export
7. Update Docker Compose with SQLite service
8. Remove JSON file dependencies

## Backward Compatibility

- Existing JSON settings will be migrated to database on first startup
- JSONL logging format preserved for dump command output
- No breaking changes to public APIs
- Environment variables continue to work