# Implementation Tasks

## Phase 1: Database Infrastructure Setup

### 1. Add Database Dependencies
- [ ] Add Expose ORM dependency to build.gradle.kts
- [ ] Add SQLite JDBC driver dependency to build.gradle.kts
- [ ] Add Flyway migration dependency to build.gradle.kts
- [ ] Verify Gradle build succeeds with new dependencies

### 2. Create Database Schema
- [ ] Create DatabaseManager.kt with Expose configuration
- [ ] Create SettingsTable.kt with key-value schema
- [ ] Create ScamLogTable.kt with full spam log schema
- [ ] Add proper indexes for performance optimization
- [ ] Configure SQLite PRAGMA settings for performance

### 3. Implement Flyway Migrations
- [ ] Create db/migration directory structure
- [ ] Create V1__Create_settings_table.sql migration
- [ ] Create V1__Create_scam_logs_table.sql migration
- [ ] Configure Flyway in DatabaseManager initialization
- [ ] Test migration execution on fresh database

### 4. Update Docker Configuration
- [ ] Add SQLite service to docker-compose.yml
- [ ] Update Discord bot service to depend on SQLite
- [ ] Add database volume mounting
- [ ] Set DATABASE_URL environment variable
- [ ] Test Docker Compose startup

## Phase 2: Data Migration and Service Updates

### 5. Implement Database Manager Service
- [ ] Create DatabaseManager with CRUD operations
- [ ] Implement settings get/set operations
- [ ] Implement scam log insert operations
- [ ] Implement scam log query operations with filtering
- [ ] Add transaction support for complex operations

### 6. Migrate SettingsManager
- [ ] Update SettingsManager to use DatabaseManager
- [ ] Implement JSON to database migration logic
- [ ] Update all settings methods to use database
- [ ] Maintain backward compatibility with existing API
- [ ] Add backup creation for original JSON file

### 7. Update JsonlLogger
- [ ] Modify JsonlLogger to use DatabaseManager
- [ ] Replace file writing with database insertion
- [ ] Keep JSONL export capability for dump command
- [ ] Update initialization to use database
- [ ] Maintain existing logging interface

### 8. Create Data Migration Service
- [ ] Implement DataMigrationService for JSON to DB migration
- [ ] Add migration trigger in Application.kt startup
- [ ] Handle migration errors gracefully
- [ ] Add logging for migration process
- [ ] Test migration with existing JSON settings

## Phase 3: Discord Command Implementation

### 9. Create Dump Command
- [ ] Create DumpScamDataCommand.kt class
- [ ] Implement Discord slash command registration
- [ ] Add command options (verdict, channel, days)
- [ ] Implement moderator permission checking
- [ ] Add command interaction handling

### 10. Implement JSONL Export
- [ ] Add JSONL export method to JsonlLogger
- [ ] Implement filtering logic for export
- [ ] Create proper JSON Lines formatting
- [ ] Handle large datasets with streaming
- [ ] Add filename generation with timestamps

### 11. Add File Attachment Support
- [ ] Implement Discord file attachment in dump command
- [ ] Add summary message generation
- [ ] Handle file size limits and errors
- [ ] Add ephemeral response for command feedback
- [ ] Test file upload to Discord channels

### 12. Update Application Integration
- [ ] Initialize DatabaseManager in Application.kt
- [ ] Run database migrations on startup
- [ ] Update component initialization to use database
- [ ] Register dump command in Discord bot
- [ ] Add error handling for database failures

## Phase 4: Cleanup and Finalization

### 13. Remove JSON Dependencies
- [ ] Remove JSON file operations from SettingsManager
- [ ] Remove JSONL file writing from JsonlLogger
- [ ] Update imports to remove unused JSON dependencies
- [ ] Clean up any remaining file-based storage code
- [ ] Verify all data goes through database

### 14. Testing and Validation
- [ ] Test database migration from existing JSON
- [ ] Test all settings operations through database
- [ ] Test scam logging to database
- [ ] Test dump command with various filters
- [ ] Test Docker Compose with SQLite service

### 15. Documentation Updates
- [ ] Update README.md with database setup instructions
- [ ] Document new environment variables
- [ ] Add Discord command documentation
- [ ] Update Docker Compose documentation
- [ ] Document migration process

## Validation Criteria

### Functional Validation
- [ ] Application starts successfully with SQLite database
- [ ] Existing JSON settings migrate to database correctly
- [ ] All settings operations work through database
- [ ] Scam validation data is stored in database
- [ ] Dump command generates correct JSONL files
- [ ] Discord file attachments work properly

### Performance Validation
- [ ] Database queries perform well with indexes
- [ ] Concurrent access works correctly
- [ ] Large dataset exports complete in reasonable time
- [ ] Memory usage remains stable during operations

### Integration Validation
- [ ] Docker Compose starts all services correctly
- [ ] Database migrations run automatically
- [ ] Discord commands register and function properly
- [ ] Error handling works for all failure scenarios

## Dependencies and Parallel Work

### Dependencies
- Tasks 1-3 must be completed before service migration (Tasks 5-8)
- Database infrastructure (Tasks 1-4) must be ready before command implementation (Tasks 9-12)
- All implementation tasks must be completed before cleanup (Tasks 13-15)

### Parallelizable Work
- Tasks 2 and 3 can be done in parallel once dependencies are added
- Tasks 6 and 7 can be done in parallel once DatabaseManager is ready
- Tasks 9, 10, and 11 can be worked on in parallel