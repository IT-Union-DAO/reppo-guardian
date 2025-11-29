# settings-file Specification

## Purpose
TBD - created by archiving change add-persistent-json-settings. Update Purpose after archive.
## Requirements
### Requirement: Settings File Structure
The system SHALL provide a robust JSON-based settings file structure that MUST serve as the central configuration repository for the Discord bot. This MUST include automatic file creation, validation, and migration capabilities to ensure reliable configuration management across deployments.

#### Scenario: Basic settings file creation and validation
- **WHEN**: Application starts or settings are accessed
- **THEN**: System should create/load a JSON settings file with proper structure
- **EXPECT**: Settings file contains server configuration, channel IDs, and moderator keys
- **ACCEPTANCE**: Settings file is created automatically if it doesn't exist, with valid JSON structure

#### Scenario: Environment variable fallback
- **WHEN**: Environment variables are set but settings file doesn't exist
- **THEN**: System should migrate environment variables to settings file
- **EXPECT**: Automatic migration from SHADOW_COPY_CHANNEL_ID and other env vars
- **ACCEPTANCE**: First run creates settings file from environment variables

#### Scenario: Settings validation
- **WHEN**: Settings file contains invalid data (malformed JSON, invalid values)
- **THEN**: System should validate and handle gracefully
- **EXPECT**: Validation errors logged and fallback to defaults or environment variables
- **ACCEPTANCE**: Invalid settings don't crash application, only log warnings

### Requirement: Configuration Manager
A thread-safe SettingsManager class SHALL handle all configuration operations including loading, saving, validation, and hot-reload functionality. The manager MUST provide synchronized access to prevent race conditions and ensure data integrity during concurrent operations.

#### Scenario: Settings loading and saving
- **WHEN**: Application requests configuration values
- **THEN**: SettingsManager should provide synchronized access to settings
- **EXPECT**: Thread-safe operations with proper error handling
- **ACCEPTANCE**: Multiple components can safely access settings concurrently

#### Scenario: Hot reload functionality
- **WHEN**: Settings file is modified externally
- **THEN**: System should detect changes and reload configuration
- **EXPECT**: Updated settings reflected without application restart
- **ACCEPTANCE**: Configuration changes take effect immediately

### Requirement: Shadow Copy Channel Integration
The ShadowCopyManager SHALL be updated to retrieve the shadow copy channel ID from the persistent settings file instead of environment variables. This integration MUST include proper validation, error handling, and fallback mechanisms to ensure reliable operation.

#### Scenario: Channel ID retrieval
- **WHEN**: ShadowCopyManager needs the shadow copy channel ID
- **THEN**: System should retrieve from settings instead of environment variable
- **EXPECT**: SettingsManager provides channel ID as string
- **ACCEPTANCE**: ShadowCopyManager works without SHADOW_COPY_CHANNEL_ID env var

#### Scenario: Channel ID validation
- **WHEN**: Shadow copy channel ID is invalid or missing
- **THEN**: System should validate and handle appropriately
- **EXPECT**: Validation errors logged and fallback mechanisms used
- **ACCEPTANCE**: Invalid channel IDs don't cause crashes

### Requirement: Moderator Public Key Storage
The system SHALL provide persistent storage for moderator public keys in the settings file, organized by Discord user ID. This MUST enable the verification system to maintain moderator registrations across bot restarts and support dataset annotation with proper moderator attribution.

#### Scenario: Public key registration
- **WHEN**: Moderator executes `/register-moderator @nickname publicKey` command
- **THEN**: System should store the public key persistently
- **EXPECT**: Public key saved to settings file with moderator Discord ID
- **ACCEPTANCE**: Public keys survive bot restarts and are retrievable

#### Scenario: Public key retrieval for annotation
- **WHEN**: System needs to annotate shadow-copied messages with moderator public key
- **THEN**: System should retrieve the appropriate public key
- **EXPECT**: SettingsManager provides public key lookup by Discord user ID
- **ACCEPTANCE**: JsonlLogger can access moderator public keys for dataset annotation

#### Scenario: Moderator key management
- **WHEN**: Multiple moderators register their public keys
- **THEN**: System should manage multiple key entries
- **EXPECT**: Settings file stores mapping of Discord user ID to public key
- **ACCEPTANCE**: Each moderator's public key is stored and retrievable independently

### Requirement: Backward Compatibility
The system SHALL maintain full backward compatibility with existing environment variable configurations. This MUST include automatic migration from environment variables to the settings file, proper fallback mechanisms, and clear precedence rules to ensure existing deployments continue working without modification.

#### Scenario: Environment variable fallback
- **WHEN**: Settings file doesn't exist but environment variables are set
- **THEN**: System should use environment variables as fallback
- **EXPECT**: Application works normally without settings file
- **ACCEPTANCE**: Existing deployments continue to work without modification

#### Scenario: Mixed configuration
- **WHEN**: Both settings file and environment variables exist
- **THEN**: System should prioritize settings file but use env vars as fallback
- **EXPECT**: Settings file values take precedence over environment variables
- **ACCEPTANCE**: Clear precedence rules with proper fallback behavior

### Requirement: Configuration Validation
Comprehensive validation SHALL be implemented for all configuration values including JSON structure validation, channel ID format verification, and public key format checking. The system MUST handle invalid configurations gracefully with proper error logging and fallback mechanisms.

#### Scenario: Invalid JSON structure
- **WHEN**: Settings file is malformed or has invalid structure
- **THEN**: System should detect and handle gracefully
- **EXPECT**: Error logged, default settings used, application continues
- **ACCEPTANCE**: Malformed settings file doesn't crash application

#### Scenario: Invalid channel ID format
- **WHEN**: Shadow copy channel ID is not a valid Discord snowflake
- **THEN**: System should validate and reject
- **EXPECT**: Validation error logged, fallback to environment variable
- **ACCEPTANCE**: Invalid channel IDs are rejected with helpful error messages

#### Scenario: Invalid public key format
- **WHEN**: Moderator tries to register invalid public key
- **THEN**: System should validate and reject
- **EXPECT**: Validation error with format requirements
- **ACCEPTANCE**: Invalid public keys are rejected with clear feedback

