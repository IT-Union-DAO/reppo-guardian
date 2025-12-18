## Purpose
The Shadow Copy Handler capability manages the creation of shadow copies for removed scam messages and their persistence to the database. It retrieves shadow channel configuration from SettingsRepository and creates Discord embeds containing message metadata for moderator review.

## ADDED Requirements

### Requirement: Shadow Copy Channel Retrieval
The system SHALL retrieve the shadow copy channel ID from SettingsRepository for each guild, enabling per-guild shadow channel configuration.

#### Scenario: Load shadow channel ID from settings
- **WHEN** ShadowCopyHandler needs to create a shadow copy
- **THEN** it calls `settingsRepository.getSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID)`
- **AND** retrieves the channel ID as a string
- **AND** uses the ID to fetch the Discord channel via Kord

#### Scenario: Missing shadow channel configuration
- **WHEN** shadow channel ID is not configured for a guild
- **THEN** SettingsRepository returns null
- **AND** shadow copy creation fails
- **AND** the error propagates to the caller

#### Scenario: Invalid channel ID format
- **WHEN** the stored channel ID is not a valid Discord Snowflake
- **THEN** Kord's channel fetch fails
- **AND** the error propagates to the caller

---

### Requirement: Shadow Copy Discord Embed Creation
The system SHALL create a Discord embed message in the shadow channel containing the removed message's metadata, content, and evaluation details.

#### Scenario: Create embed with message metadata
- **WHEN** creating a shadow copy for a removed message
- **THEN** the embed includes the original message content as description
- **AND** includes message ID as a field
- **AND** includes channel ID with channel mention format
- **AND** includes author user ID (hashed for privacy in database, but shown for moderators)
- **AND** includes timestamp of the original message
- **AND** includes LLM verdict (SCAM, SAFE, UNSURE)

#### Scenario: Embed visual formatting
- **WHEN** the embed is created
- **THEN** it uses a red color for SCAM verdicts
- **AND** includes a "🚨 Scam Detected" title
- **AND** formats fields clearly for moderator readability
- **AND** includes footer with "Shadow Copy System"

#### Scenario: Handle long message content
- **WHEN** the original message content exceeds Discord embed description limit (4096 chars)
- **THEN** the content is truncated to fit the limit
- **AND** a note indicates truncation occurred

---

### Requirement: Shadow Copy Persistence to Database
The system SHALL persist shadow copy data to the ScamLogTable using ScamLogRepository for audit trail and future moderator manipulation.

#### Scenario: Insert scam log entry
- **WHEN** a shadow copy is created
- **THEN** ShadowCopyHandler calls `scamLogRepository.insertScamLog(...)`
- **AND** provides message ID, channel ID, user hash (SHA256 of Discord ID), timestamp
- **AND** provides message text and attachments (if any)
- **AND** provides LLM prompt, raw LLM response, and verdict
- **AND** provides action taken ("SHADOW_DELETE")
- **AND** provides model name used for evaluation
- **AND** the entry is persisted to ScamLogTable

#### Scenario: SHA256 hashing of user ID
- **WHEN** persisting user information to the database
- **THEN** the Discord user ID is hashed using SHA256
- **AND** only the hash is stored in the database (privacy requirement)
- **AND** the hash is stored in the `userHash` field

---

### Requirement: ScamLogRepository for Database Operations
The system SHALL provide a ScamLogRepository component for CRUD operations on the ScamLogTable.

#### Scenario: Insert scam log with all required fields
- **WHEN** `scamLogRepository.insertScamLog(...)` is called
- **THEN** it accepts all ScamLogTable fields as parameters
- **AND** wraps the insert in a database transaction
- **AND** returns the auto-generated ID of the inserted row
- **AND** logs the insertion at DEBUG level

#### Scenario: Query scam logs by guild
- **WHEN** `scamLogRepository.getScamLogs(guildId, limit)` is called
- **THEN** it retrieves scam logs for the specified guild's channels
- **AND** orders results by timestamp descending (newest first)
- **AND** limits results to the specified count
- **AND** returns a list of ScamLogEntry data classes

---

### Requirement: ShadowCopyHandler Component Integration
The system SHALL provide a ShadowCopyHandler component as a `@Single` Koin-managed dependency with injected repositories and Kord client.

#### Scenario: Koin dependency injection
- **WHEN** ShadowCopyHandler is instantiated
- **THEN** it is registered as a `@Single` component
- **AND** SettingsRepository is injected via constructor
- **AND** ScamLogRepository is injected via constructor
- **AND** Kord client is available for Discord API calls

#### Scenario: Create shadow copy workflow
- **WHEN** `shadowCopyHandler.createShadowCopy(message, verdict)` is called
- **THEN** it retrieves the shadow channel ID from settings
- **AND** fetches the shadow channel via Kord API
- **AND** creates an embed message with message metadata
- **AND** sends the embed to the shadow channel
- **AND** persists the data to ScamLogTable
- **AND** logs the action completion

---

### Requirement: Action Logging for Shadow Copies
The system SHALL log shadow copy creation actions with sufficient detail for audit and debugging purposes.

#### Scenario: Log shadow copy creation
- **WHEN** a shadow copy is successfully created
- **THEN** a log entry is written at INFO level
- **AND** includes: `"SHADOW_COPY_CREATED: message=$messageId, channel=$channelId, shadowChannel=$shadowChannelId, verdict=$verdict"`
- **AND** includes timestamp

#### Scenario: Log shadow copy failures
- **WHEN** shadow copy creation fails
- **THEN** the error is logged at ERROR level
- **AND** includes guild ID, message ID, and error details
- **AND** the error propagates to the caller (no try-catch)
