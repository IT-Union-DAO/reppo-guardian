# Implementation Tasks

## Phase 1: Database Infrastructure Setup

### 1. Add Database Dependencies
- [x] Add Expose ORM dependency to build.gradle.kts
- [x] Add SQLite JDBC driver dependency to build.gradle.kts
- [x] Add Flyway migration dependency to build.gradle.kts
- [x] Verify Gradle build succeeds with new dependencies

### 2. Create Database Schema
- [x] Create DatabaseManager.kt with Expose configuration
- [x] Create SettingsTable.kt with key-value schema
- [x] Create ScamLogTable.kt with full spam log schema
- [x] Add proper indexes for performance optimization
- [x] Configure SQLite PRAGMA settings for performance

### 3. Implement Flyway Migrations
- [x] Create db/migration directory structure
- [x] Create V1__Create_settings_table.sql migration
- [x] Create V1__Create_scam_logs_table.sql migration
- [x] Configure Flyway in DatabaseManager initialization
- [x] Test migration execution on fresh database

### 4. Update Docker Configuration
- [ ] Add SQLite service to docker-compose.yml
- [ ] Update Discord bot service to depend on SQLite
- [ ] Add database volume mounting
- [ ] Set DATABASE_URL environment variable
- [ ] Test Docker Compose startup

## Phase 2: Data Migration and Service Updates

### 5. Implement Database Manager Service
- [x] Create DatabaseManager with CRUD operations
- [x] Implement settings get/set operations
- [x] Implement scam log insert operations
- [x] Implement scam log query operations with filtering
- [x] Add transaction support for complex operations

### 6. Migrate SettingsManager
- [x] Update SettingsManager to use DatabaseManager
- [x] Implement JSON to database migration logic
- [x] Update all settings methods to use database
- [x] Maintain backward compatibility with existing API
- [x] Add backup creation for original JSON file

### 7. Update JsonlLogger
- [x] Modify JsonlLogger to use DatabaseManager
- [x] Replace file writing with database insertion
- [x] Keep JSONL export capability for dump command
- [x] Update initialization to use database
- [x] Maintain existing logging interface

### 8. Create Data Migration Service
- [x] Implement DataMigrationService for JSON to DB migration
- [x] Add migration trigger in Application.kt startup
- [x] Handle migration errors gracefully
- [x] Add logging for migration process
- [x] Test migration with existing JSON settings

## Phase 3: Discord Command Implementation

### 9. Create Dump Command
- [x] Create DumpScamDataCommand.kt class
- [x] Implement Discord slash command registration
- [x] Add command options (verdict, channel, days)
- [x] Add moderator permission checking
- [x] Add command interaction handling

### 10. Implement JSONL Export
- [x] Add JSONL export method to JsonlLogger
- [x] Implement filtering logic for export
- [x] Create proper JSON Lines formatting
- [x] Handle large datasets with streaming
- [x] Add filename generation with timestamps

### 11. Add File Attachment Support
- [x] Implement Discord file attachment in dump command
- [x] Add summary message generation
- [x] Handle file size limits and errors
- [x] Add ephemeral response for command feedback
- [x] Test file upload to Discord channels

### 12. Update Application Integration
- [x] Initialize DatabaseManager in Application.kt
- [x] Run database migrations on startup
- [x] Update component initialization to use database
- [x] Register dump command in Discord bot
- [x] Add error handling for database failures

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