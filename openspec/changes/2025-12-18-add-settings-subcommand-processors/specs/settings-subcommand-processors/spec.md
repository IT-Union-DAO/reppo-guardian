## Purpose
The Settings Subcommand Processors capability enables the Discord bot to process `/settings` subcommands and persist configuration changes to the database. It provides the implementation layer that extracts parameters from Discord interactions and routes them to appropriate storage mechanisms.

## Requirements

### Requirement: Subcommand Parameter Extraction
The system SHALL extract subcommand names and parameters from Discord slash command interactions. The extraction SHALL use Kord's type-safe option API to retrieve user mentions, strings, and other parameter types.

#### Scenario: Extract moderator-set parameters
- **WHEN** a user executes `/settings moderator-set @alice myPublicKey123`
- **THEN** the handler extracts subcommand name as `"moderator-set"`
- **AND** extracts the user mention as a Discord User object
- **AND** extracts the optional public key string as `"myPublicKey123"`
- **AND** all extracted values are non-null and type-safe

#### Scenario: Extract openrouter-key-set parameters
- **WHEN** a user executes `/settings openrouter-key-set sk_or_v1_abc123...`
- **THEN** the handler extracts subcommand name as `"openrouter-key-set"`
- **AND** extracts the key parameter as a string value
- **AND** the key value is not trimmed or modified during extraction

#### Scenario: Handle missing optional public key
- **WHEN** a user executes `/settings moderator-set @bob` (without public key)
- **THEN** the handler extracts the user mention successfully
- **AND** the public key parameter is extracted as null
- **AND** the handler proceeds with null public key value

---

### Requirement: Moderator Set Subcommand Processor
The system SHALL provide a processor for the `/settings moderator-set` subcommand that stores moderator assignments in the database. The processor SHALL accept a Discord user mention and optional public key, then persist the data to the `ManagerTable`.

#### Scenario: Set moderator with public key
- **WHEN** `/settings moderator-set @alice myPublicKey123` is processed
- **THEN** the processor extracts guild ID from the interaction context
- **AND** the processor extracts Discord user ID from the mentioned user
- **AND** the processor calls `ManagerRepository.upsertManager(guildId, userId, "myPublicKey123")`
- **AND** the database transaction completes successfully
- **AND** an ephemeral response is sent: `"✅ Moderator set: <@userId>"`
- **AND** the operation is logged with guild ID, user ID, and timestamp

#### Scenario: Set moderator without public key
- **WHEN** `/settings moderator-set @bob` is processed (no public key provided)
- **THEN** the processor stores the moderator with an empty string or null for public key
- **AND** the database operation succeeds
- **AND** an ephemeral response is sent: `"✅ Moderator set: <@userId>"`

#### Scenario: Update existing moderator's public key
- **WHEN** `/settings moderator-set @alice newPublicKey456` is processed
- **AND** @alice is already a moderator with a different public key
- **THEN** the processor updates the existing manager record
- **AND** the public key is replaced with `"newPublicKey456"`
- **AND** an ephemeral response confirms the update

#### Scenario: Database error during moderator set
- **WHEN** `/settings moderator-set @charlie key123` is processed
- **AND** the database transaction fails (connection error, constraint violation, etc.)
- **THEN** the error is logged at ERROR level with full exception details
- **AND** an ephemeral error response is sent: `"❌ Failed to set moderator. Please try again."`
- **AND** the user sees no sensitive error details in the response

---

### Requirement: OpenRouter Key Set Subcommand Processor
The system SHALL provide a processor for the `/settings openrouter-key-set` subcommand that securely stores the OpenRouter API key. The processor SHALL use `SettingsRepository` to automatically encrypt the key before storage.

#### Scenario: Set OpenRouter API key
- **WHEN** `/settings openrouter-key-set sk_or_v1_abc123...` is processed
- **THEN** the processor extracts the guild ID from the interaction context
- **AND** the processor extracts the API key from the command parameters
- **AND** the processor calls `settingsRepository.upsertSetting(guildId, SettingKeys.OPENROUTER_API_KEY, key)`
- **AND** the key is automatically encrypted by `SettingsRepository`
- **AND** the encrypted key is stored in the `SettingsTable`
- **AND** an ephemeral response is sent: `"✅ OpenRouter API key configured"`
- **AND** the response does NOT echo back any part of the API key

#### Scenario: Update existing OpenRouter API key
- **WHEN** `/settings openrouter-key-set sk_or_v1_newkey...` is processed
- **AND** an API key already exists for the guild
- **THEN** the processor updates the existing setting
- **AND** the old encrypted key is replaced with the new encrypted key
- **AND** an ephemeral confirmation is sent

#### Scenario: Database error during key set
- **WHEN** `/settings openrouter-key-set sk_or_v1_...` is processed
- **AND** the database transaction fails
- **THEN** the error is logged at ERROR level with guild ID (but NOT the key value)
- **AND** an ephemeral error response is sent: `"❌ Failed to configure API key. Please try again."`
- **AND** the API key is never logged in plaintext

#### Scenario: Encryption error during key set
- **WHEN** `/settings openrouter-key-set sk_or_v1_...` is processed
- **AND** the encryption operation fails (missing encryption key, crypto error, etc.)
- **THEN** the error is logged at ERROR level without the plaintext key
- **AND** the transaction is rolled back (key is NOT stored unencrypted)
- **AND** an ephemeral error response is sent
- **AND** the user is NOT informed about encryption details (avoid information leakage)

---

### Requirement: Subcommand Routing in SettingsCommandHandler
The system SHALL implement subcommand routing logic in the `SettingsCommandHandler.handle()` method. The router SHALL determine which subcommand was invoked and delegate to the appropriate processor method.

#### Scenario: Route to moderator-set processor
- **WHEN** `/settings moderator-set @alice key123` is received
- **THEN** the handler extracts the subcommand name from `event.interaction.command.options`
- **AND** the subcommand name matches `"moderator-set"`
- **AND** the handler invokes `handleModeratorSet(event, response)` method
- **AND** the moderator-set processor executes

#### Scenario: Route to openrouter-key-set processor
- **WHEN** `/settings openrouter-key-set sk_or_...` is received
- **THEN** the handler extracts the subcommand name
- **AND** the subcommand name matches `"openrouter-key-set"`
- **AND** the handler invokes `handleOpenRouterKeySet(event, response)` method
- **AND** the openrouter-key-set processor executes

#### Scenario: Unknown subcommand handling
- **WHEN** an unknown subcommand is received (should never happen with proper registration)
- **THEN** the handler logs a warning with the subcommand name
- **AND** an ephemeral error response is sent: `"❌ Unknown settings subcommand"`
- **AND** the error is logged for investigation

---

### Requirement: Manager Repository for Database Access
The system SHALL provide a `ManagerRepository` class for CRUD operations on the `ManagerTable`. The repository SHALL use Exposed DSL transactions and follow the same patterns as `SettingsRepository`.

#### Scenario: Upsert manager record
- **WHEN** `managerRepository.upsertManager(guildId="12345", userId="67890", publicKey="key123")` is called
- **THEN** the repository checks if a record exists with matching guild ID and user ID
- **AND** if no record exists, a new record is inserted with all three fields
- **AND** if a record exists, the public key is updated to `"key123"`
- **AND** the database transaction commits successfully
- **AND** no exceptions are thrown on success

#### Scenario: Delete manager record
- **WHEN** `managerRepository.deleteManager(guildId="12345", userId="67890")` is called
- **THEN** the repository deletes the record with matching guild ID and user ID
- **AND** the method returns true if a record was deleted
- **AND** the method returns false if no record existed

#### Scenario: Get managers for guild
- **WHEN** `managerRepository.getManagers(guildId="12345")` is called
- **THEN** the repository returns a list of all manager records for that guild
- **AND** each record includes user ID and public key
- **AND** an empty list is returned if no managers exist for the guild

#### Scenario: Database transaction isolation
- **WHEN** multiple upsert operations happen concurrently for the same guild
- **THEN** each operation is wrapped in a `transaction(database) { }` block
- **AND** Exposed handles transaction isolation automatically
- **AND** no data corruption occurs from concurrent writes

---

### Requirement: Audit Logging for Settings Changes
The system SHALL log all settings changes with sufficient detail for audit trails. Logs SHALL include timestamps, guild IDs, user IDs, setting names, and operation results.

#### Scenario: Log moderator set operation
- **WHEN** a moderator is successfully set via `/settings moderator-set`
- **THEN** a log entry is written at INFO level
- **AND** the log includes: `"SETTINGS_CHANGE: type=moderator_set, guild=${guildId}, moderator=${userId}, changedBy=${callerId}, timestamp=${timestamp}"`
- **AND** the public key is NOT logged (may be sensitive)

#### Scenario: Log API key set operation
- **WHEN** an API key is successfully set via `/settings openrouter-key-set`
- **THEN** a log entry is written at INFO level
- **AND** the log includes: `"SETTINGS_CHANGE: type=api_key_set, guild=${guildId}, setting=OPENROUTER_API_KEY, changedBy=${callerId}, timestamp=${timestamp}"`
- **AND** the actual API key value is NEVER logged

#### Scenario: Log settings operation failures
- **WHEN** a settings operation fails (database error, encryption error, etc.)
- **THEN** an ERROR level log is written with exception details
- **AND** the log includes guild ID and user ID for debugging context
- **AND** sensitive values (API keys, public keys) are NOT included in error logs

---

## MODIFIED Requirements

### Requirement: Settings Command with Subcommands (from settings-commands spec)
The system SHALL provide a `/settings` slash command with subcommands for configuring bot behavior. The command SHALL support the following subcommands:
- `moderator-set <@user> [publicKey]` - Assign a Discord user as moderator with optional cryptographic public key
- `openrouter-key-set <key>` - Configure OpenRouter API key for LLM classification

**MODIFICATION**: Update implementation to actually process subcommands instead of showing placeholder message.

#### Scenario: Moderator assignment with Discord mention (UPDATED)
- **WHEN** user executes `/settings moderator-set @alice` in Discord
- **THEN** the SettingsCommandHandler processes the event
- **AND** the mentioned user is set as the moderator for the guild via `ManagerRepository`
- **AND** the moderator data is persisted to `ManagerTable`
- **AND** an ephemeral response confirms the assignment to the caller
- **AND** no public message is visible to other users

#### Scenario: Moderator assignment with public key (UPDATED)
- **WHEN** user executes `/settings moderator-set @bob abc123xyz...` (with public key argument)
- **THEN** the moderator is assigned with the provided public key via `ManagerRepository`
- **AND** both the Discord ID and public key are stored in `ManagerTable`
- **AND** an ephemeral confirmation is sent to the caller

#### Scenario: OpenRouter API key configuration (UPDATED)
- **WHEN** user executes `/settings openrouter-key-set sk_or_...` in Discord
- **THEN** the SettingsCommandHandler processes the event
- **AND** the API key is encrypted and stored via `SettingsRepository`
- **AND** an ephemeral response confirms the key was set to the caller
- **AND** the key value is NOT echoed back in the response
