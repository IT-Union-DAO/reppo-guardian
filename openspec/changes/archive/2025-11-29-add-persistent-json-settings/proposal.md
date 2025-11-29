# Add Persistent JSON Settings File

## Summary
Add persistent JSON settings file to store server configuration including shadow copy channel ID and moderator public keys for dataset annotation. This replaces environment variable dependency with a structured, persistent configuration system.

## Motivation
Currently, the system relies on environment variables for configuration:
- `SHADOW_COPY_CHANNEL_ID` - stored as environment variable
- Moderator public keys - stored only in memory, lost on restart
- Server settings - scattered across environment variables and hardcoded values

This creates several problems:
- **Configuration fragility**: Environment variables must be manually set each deployment
- **Data loss**: Moderator public keys are lost when bot restarts
- **No audit trail**: No history of configuration changes
- **Deployment complexity**: Multiple environment variables to configure and maintain
- **No validation**: No structured validation of configuration values

By implementing a persistent JSON settings file, we can:
- **Centralize configuration**: Single file for all server settings
- **Persist moderator data**: Public keys survive bot restarts
- **Enable configuration API**: Future web interface for settings management
- **Add validation**: Structured validation of configuration values
- **Support migration**: Upgrade path for configuration changes
- **Enable backup**: Easy backup and restore of settings

## Scope
Create a persistent JSON settings system with:

1. **Settings file structure**: JSON file with validation schema
2. **Configuration manager**: Kotlin class to load/save/validate settings
3. **Environment variable fallback**: Maintain backward compatibility with env vars
4. **Channel ID persistence**: Store shadow copy channel in settings file
5. **Channel registration mechanism**: Discord command to register/configure shadow copy channel
6. **Moderator key storage**: Persistent storage of public keys by Discord user ID
7. **Configuration hot-reload**: Ability to reload settings without restart
8. **Settings validation**: Comprehensive validation of all configuration values
9. **Migration support**: Automatic migration from environment variables

## Technical Approach
1. Create `ServerSettings` data class with JSON serialization
2. Implement `SettingsManager` class for file operations
3. Add settings file path configuration (with default)
4. Update existing components to use settings manager:
   - `ShadowCopyManager` - get channel ID from settings
   - `VerificationManager` - store/retrieve public keys from settings
   - `Application.kt` - initialize settings manager
5. Add channel registration command system:
   - Discord slash command for channel registration
   - Permission validation (admin-only)
   - Channel validation before saving
   - Confirmation feedback to user
6. Add environment variable fallback for backward compatibility
7. Include settings validation and error handling
8. Add configuration change logging for audit trail

## Benefits
- **Persistent storage**: Moderator keys survive bot restarts
- **Centralized configuration**: Single source of truth for settings
- **Better deployment**: One settings file instead of multiple env vars
- **Configuration validation**: Prevent invalid configurations at startup
- **In-app configuration**: Discord commands for channel registration
- **Permission control**: Admin-only configuration changes
- **Audit trail**: Log configuration changes for debugging
- **Future web interface**: Foundation for settings management UI
- **Backup/restore**: Easy settings management and migration
- **Hot reload**: Update settings without bot restart

## Risks and Mitigations
- **File permissions**: Settings file might not be writable
  - *Mitigation*: Proper error handling and fallback to environment variables
- **File corruption**: JSON file could become corrupted
  - *Mitigation*: Validation and backup mechanisms
- **Migration complexity**: Existing deployments need migration path
  - *Mitigation*: Automatic detection and migration from environment variables
- **Concurrent access**: Multiple threads accessing settings file
  - *Mitigation*: Synchronized file operations with proper locking

## What Changes
This change introduces a comprehensive persistent JSON settings system with the following modifications:

### New Components Added:
- **Settings.kt** - Data class for JSON-serializable configuration with Jackson annotations
- **SettingsManager.kt** - Thread-safe configuration manager with file operations and validation
- **ChannelRegistrationCommand.kt** - Discord slash command for admin-only channel registration
- **ChannelValidator.kt** - Service for validating Discord channel permissions and accessibility

### Existing Components Modified:
- **Application.kt** - Added SettingsManager to dependency injection container
- **ShadowCopyManager.kt** - Updated to use SettingsManager instead of environment variables
- **VerificationManager.kt** - Modified to store/retrieve moderator public keys from settings
- **DiscordBotManager.kt** - Updated to pass SettingsManager to dependent components
- **DiscordBot.kt** - Added channel registration command registration

### Configuration Changes:
- Environment variable fallback maintained for backward compatibility
- Automatic migration from environment variables to JSON settings file
- Hot reload capability for configuration changes without restart
- Comprehensive validation and error handling for all configuration values

### New Functionality:
- Discord slash command `/register-shadow-channel` for admin-only configuration
- Real-time configuration updates with change notifications
- Audit trail logging for all configuration changes
- Persistent storage of moderator public keys by Discord user ID

## Why
The current environment variable approach creates operational overhead and reliability issues. Each deployment requires manual configuration of multiple variables, and moderator public keys are lost when the bot restarts, forcing moderators to re-register their keys repeatedly. This creates a poor user experience and increases administrative burden.

A persistent JSON settings file provides:
- **Reliability**: Settings survive restarts and deployments
- **Usability**: Single file configuration instead of multiple environment variables
- **Maintainability**: Structured configuration with validation
- **Scalability**: Foundation for future features like web management interface
- **Audit capability**: Track configuration changes over time
- **Migration support**: Smooth upgrade path for configuration changes

The change maintains full backward compatibility by supporting environment variable fallbacks while providing a robust persistent configuration system for improved reliability and user experience.

## Success Criteria
- [ ] Settings file created with proper JSON structure
- [ ] SettingsManager class implements load/save/validate operations
- [ ] ShadowCopyManager updated to use settings instead of environment variable
- [ ] VerificationManager updated to store/retrieve public keys from settings
- [ ] Discord slash command for channel registration implemented
- [ ] Channel registration validates permissions and channel accessibility
- [ ] Environment variable fallback maintained for backward compatibility
- [ ] Settings validation prevents invalid configurations
- [ ] Configuration changes logged for audit trail
- [ ] Hot reload functionality works without bot restart
- [ ] Existing tests pass with new settings system
- [ ] Migration from environment variables works automatically