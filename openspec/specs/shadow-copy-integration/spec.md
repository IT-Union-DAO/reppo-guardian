# shadow-copy-integration Specification

## Purpose
TBD - created by archiving change add-persistent-json-settings. Update Purpose after archive.
## Requirements
### Requirement: Channel ID Source
The ShadowCopyManager SHALL be modified to retrieve the shadow copy channel ID from the persistent SettingsManager instead of environment variables. This change MUST include proper validation, error handling, and fallback mechanisms to ensure reliable operation.

#### Scenario: Shadow copy channel ID retrieval
- **WHEN**: ShadowCopyManager needs to post shadow copy
- **THEN**: System should retrieve channel ID from SettingsManager
- **EXPECT**: Channel ID string returned from persistent settings
- **ACCEPTANCE**: ShadowCopyManager uses persistent configuration instead of environment variable

#### Scenario: Channel ID validation
- **WHEN**: Retrieved channel ID is invalid or missing
- **THEN**: System should validate and handle appropriately
- **EXPECT**: Validation error logged and shadow copy creation fails gracefully
- **ACCEPTANCE**: Invalid channel IDs don't cause crashes

### Requirement: Shadow Copy Creation
The shadow copy creation process SHALL be updated to use the persistent channel ID from SettingsManager while maintaining all existing functionality. This MUST include proper error handling for missing or invalid channel configurations and graceful degradation when channels are inaccessible.

#### Scenario: Successful shadow copy creation
- **WHEN**: Message is classified as SCAM or UNSURE
- **THEN**: ShadowCopyManager should create shadow copy using persistent channel ID
- **EXPECT**: Shadow copy posted to configured channel successfully
- **ACCEPTANCE**: Shadow copies are created and stored in correct channel

#### Scenario: Channel not found
- **WHEN**: Configured shadow copy channel doesn't exist or is inaccessible
- **THEN**: ShadowCopyManager should handle gracefully
- **EXPECT**: Error logged and shadow copy creation fails
- **ACCEPTANCE**: Bot continues operating with limited shadow copy functionality

### Requirement: Settings Integration
The ShadowCopyManager SHALL integrate seamlessly with the SettingsManager while maintaining backward compatibility. This MUST include proper fallback to environment variables, hot-reload capability for configuration changes, and error handling for settings manager failures.

#### Scenario: SettingsManager unavailable
- **WHEN**: SettingsManager fails to provide channel ID
- **THEN**: ShadowCopyManager should fallback to environment variable
- **EXPECT**: SHADOW_COPY_CHANNEL_ID environment variable used
- **ACCEPTANCE**: Backward compatibility maintained during migration

#### Scenario: Channel ID change
- **WHEN**: Shadow copy channel ID is updated in settings
- **THEN**: ShadowCopyManager should use new channel ID for subsequent copies
- **EXPECT**: New channel ID used without restart
- **ACCEPTANCE**: Configuration changes take effect immediately

### Requirement: Channel Registration Integration
The ShadowCopyManager SHALL integrate with the new channel registration system to support real-time configuration updates. This MUST include receiving notifications when channels are registered, validating new channel configurations, and immediately switching to new channels without requiring a bot restart.

#### Scenario: Channel registration command triggers update
- **WHEN**: Admin uses `/register-shadow-channel` command successfully
- **THEN**: ShadowCopyManager should be notified of configuration change
- **EXPECT**: New channel ID immediately available for shadow copies
- **ACCEPTANCE**: Shadow copies start using new channel immediately after registration

#### Scenario: Channel validation during registration
- **WHEN**: Channel registration command is executed
- **THEN**: ShadowCopyManager should validate channel accessibility
- **EXPECT**: Channel permissions and accessibility verified before saving
- **ACCEPTANCE**: Only validated channels can be registered for shadow copies

#### Scenario: Hot reload after registration
- **WHEN**: New channel is registered via Discord command
- **THEN**: ShadowCopyManager should reload configuration without restart
- **EXPECT**: Shadow copy functionality switches to new channel immediately
- **ACCEPTANCE**: No bot restart required for channel configuration changes

