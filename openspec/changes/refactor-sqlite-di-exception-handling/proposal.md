## Why
The current system uses JSON file-based settings persistence, scattered exception handling, manual dependency management, and direct environment variable access. This creates maintenance challenges, potential race conditions, and makes testing difficult. Migrating to SQLite with proper dependency injection and centralized exception handling will improve reliability, testability, and maintainability.

## What Changes
- **BREAKING**: Migrate from JSON settings persistence to SQLite database for configuration storage
- **BREAKING**: Implement centralized exception handling with proper error types and recovery strategies
- **BREAKING**: Add Koin dependency injection framework with modular modules
- **BREAKING**: Move all environment variable access to application.yaml configuration
- **BREAKING**: Create separate data classes for all configuration properties
- **BREAKING**: Remove direct System.getenv() calls throughout the codebase
- Add database migration system for schema changes
- Add configuration validation with database constraints
- Add proper transaction handling for configuration updates
- Add comprehensive error recovery mechanisms

## Impact
- Affected specs: settings-file, settings-manager, channel-registration, verification-integration, shadow-copy-integration
- Affected code: Settings.kt, SettingsManager.kt, Application.kt, all components using environment variables
- Database: New SQLite database with configuration tables and migration system
- Dependencies: Add Koin dependency injection, SQLite JDBC driver, migration framework
- Testing: Improved testability with dependency injection and in-memory database support