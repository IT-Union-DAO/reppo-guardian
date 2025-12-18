## Purpose
The Shadow Channel Setting capability enables Discord server administrators to configure the shadow copy channel via a `/settings shadow-channel-set` subcommand, storing the channel ID persistently in SettingsRepository.

## ADDED Requirements

### Requirement: Shadow Channel Set Subcommand Registration
The system SHALL register a `/settings shadow-channel-set <channelId>` subcommand in the CommandRegistrar for shadow channel configuration.

#### Scenario: Register shadow-channel-set subcommand
- **WHEN** CommandRegistrar registers settings command subcommands
- **THEN** it includes a `shadow-channel-set` subcommand
- **AND** the subcommand requires a string parameter named "channelid"
- **AND** the parameter description is "Discord channel ID for shadow copies"
- **AND** the parameter is marked as required

#### Scenario: Subcommand appears in Discord autocomplete
- **WHEN** an admin types `/settings` in Discord
- **THEN** autocomplete shows `shadow-channel-set` as an option
- **AND** shows the channelid parameter hint
- **AND** only admins see the command (permission check already exists)

---

### Requirement: Shadow Channel ID Setting Key
The system SHALL define a SHADOW_CHANNEL_ID constant in SettingKeys for consistent reference to the shadow channel setting.

#### Scenario: Define SHADOW_CHANNEL_ID constant
- **WHEN** SettingKeys object is defined
- **THEN** it includes `const val SHADOW_CHANNEL_ID: Long = 3L`
- **AND** the constant is used for all shadow channel ID operations
- **AND** the value matches the SettingCodesTable entry

---

### Requirement: Shadow Channel Set Subcommand Processor
The system SHALL implement a processor for the `shadow-channel-set` subcommand in SettingsCommandHandler that validates and stores the channel ID.

#### Scenario: Process shadow-channel-set command
- **WHEN** `/settings shadow-channel-set 1234567890123456789` is executed
- **THEN** SettingsCommandHandler routes to `handleShadowChannelSet()`
- **AND** the handler extracts the channel ID from command options
- **AND** validates the channel ID is a numeric string
- **AND** stores it via `settingsRepository.upsertSetting(guildId, SHADOW_CHANNEL_ID, channelId)`
- **AND** sends ephemeral response: "✅ Shadow copy channel configured: <#$channelId>"

#### Scenario: Extract channel ID parameter
- **WHEN** the handler processes shadow-channel-set
- **THEN** it extracts the "channelid" string option
- **AND** the value is a Discord Snowflake ID (numeric string)
- **AND** extraction uses Kord's type-safe option getters

#### Scenario: Store channel ID in settings
- **WHEN** the channel ID is validated
- **THEN** the handler calls `settingsRepository.upsertSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID, channelId)`
- **AND** the setting is stored unencrypted (channel IDs are not sensitive)
- **AND** the database transaction commits successfully

#### Scenario: Update existing shadow channel configuration
- **WHEN** a shadow channel is already configured for a guild
- **AND** admin executes `/settings shadow-channel-set` with a new channel ID
- **THEN** the existing setting is updated to the new value
- **AND** ephemeral confirmation is sent

---

### Requirement: Channel ID Validation
The system SHALL validate that the provided channel ID is a valid Discord Snowflake format before storing.

#### Scenario: Validate numeric Snowflake format
- **WHEN** processing the channel ID parameter
- **THEN** the handler validates it is a numeric string
- **AND** validates it matches Discord Snowflake format (18-19 digit number)
- **AND** stores only if validation passes

#### Scenario: Invalid channel ID format
- **WHEN** the provided channel ID is not numeric
- **THEN** validation fails
- **AND** ephemeral error response is sent: "❌ Invalid channel ID format. Please provide a valid Discord channel ID."
- **AND** the setting is not stored

#### Scenario: Optional channel accessibility verification
- **WHEN** channel ID is validated
- **THEN** the handler optionally attempts to fetch the channel via Kord
- **AND** verifies the bot has access to the channel
- **AND** confirms the channel is a text channel
- **AND** provides feedback if channel is not accessible

---

### Requirement: Audit Logging for Shadow Channel Configuration
The system SHALL log shadow channel configuration changes for audit purposes.

#### Scenario: Log shadow channel set operation
- **WHEN** shadow channel is successfully configured
- **THEN** a log entry is written at INFO level
- **AND** includes: `"SETTINGS_CHANGE: type=shadow_channel_set, guild=$guildId, channel=$channelId, changedBy=$userId, timestamp=$timestamp"`
- **AND** the channel ID is logged (not sensitive)

---

## MODIFIED Requirements

### Requirement: Settings Command Registration (from command-registrar spec)
The system SHALL register settings command subcommands including shadow-channel-set.

**MODIFICATION**: Add shadow-channel-set to the list of registered subcommands.

#### Scenario: Register shadow-channel-set in CommandRegistrar (NEW)
- **WHEN** `/settings` command is registered
- **THEN** it includes `shadow-channel-set` subcommand definition
- **AND** the subcommand has a required string parameter "channelid"
- **AND** the description explains the parameter is for shadow copy channel configuration

---

### Requirement: Subcommand Routing in SettingsCommandHandler (from settings-subcommand-processors spec)
The system SHALL route shadow-channel-set subcommand to the appropriate processor.

**MODIFICATION**: Add shadow-channel-set to routing logic.

#### Scenario: Route to shadow-channel-set processor (NEW)
- **WHEN** `/settings shadow-channel-set` is received
- **THEN** the handler extracts the subcommand name
- **AND** matches "shadow-channel-set"
- **AND** invokes `handleShadowChannelSet(event, response)` method
