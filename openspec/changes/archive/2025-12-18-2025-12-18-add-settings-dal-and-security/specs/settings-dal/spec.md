## ADDED Requirements

### Requirement: Settings Repository with Exposed DSL
The system SHALL provide a `SettingsRepository` component that uses Exposed DSL for type-safe database access to settings. The repository SHALL be registered as a Koin `@Single` component and SHALL provide methods for retrieving, upserting, and deleting settings by guild ID and setting key.

#### Scenario: Retrieve existing setting
- **WHEN** `SettingsRepository.getSetting(guildId, settingKey)` is called for an existing setting
- **THEN** the repository executes a SELECT query using Exposed DSL
- **AND** returns the decrypted setting value as a String
- **EXPECT** Type-safe query construction without SQL injection risk

#### Scenario: Retrieve non-existent setting
- **WHEN** `SettingsRepository.getSetting(guildId, settingKey)` is called for a non-existent setting
- **THEN** the repository returns null
- **AND** no exception is thrown
- **EXPECT** Graceful handling of missing data

#### Scenario: Upsert setting (insert or update)
- **WHEN** `SettingsRepository.upsertSetting(guildId, settingKey, value)` is called
- **THEN** the repository checks if the setting exists using Exposed DSL
- **AND** performs INSERT if not exists, UPDATE if exists
- **AND** encrypts the value before storage if the setting is marked as sensitive
- **EXPECT** Atomic upsert operation with proper transaction handling

#### Scenario: Delete setting
- **WHEN** `SettingsRepository.deleteSetting(guildId, settingKey)` is called
- **THEN** the repository executes a DELETE query using Exposed DSL
- **AND** returns true if a row was deleted, false otherwise
- **EXPECT** Safe deletion without affecting other guilds' settings

---

### Requirement: Encryption for Sensitive Settings
The system SHALL automatically encrypt sensitive settings (API keys, tokens) using AES-256-GCM before storing in the database and decrypt when retrieving. The encryption master key SHALL be loaded from an environment variable (`SETTINGS_ENCRYPTION_KEY`) and SHALL use Base64 encoding for storage.

#### Scenario: Encrypt API key on storage
- **WHEN** `SettingsRepository.upsertSetting()` is called with an API key setting
- **THEN** the repository encrypts the value using AES-256-GCM
- **AND** generates a random IV (initialization vector)
- **AND** stores IV + ciphertext as Base64-encoded string
- **EXPECT** Different ciphertext for same plaintext on each call (due to random IV)

#### Scenario: Decrypt API key on retrieval
- **WHEN** `SettingsRepository.getSetting()` is called for an encrypted setting
- **THEN** the repository decodes the Base64 string
- **AND** extracts the IV from the first 12 bytes
- **AND** decrypts the ciphertext using AES-256-GCM
- **AND** returns the plaintext value
- **EXPECT** Original plaintext recovered successfully

#### Scenario: Handle missing encryption key
- **WHEN** the `SETTINGS_ENCRYPTION_KEY` environment variable is not set
- **THEN** the repository logs an error on initialization
- **AND** throws `IllegalStateException` with a descriptive message
- **EXPECT** Application fails fast with clear error message

#### Scenario: Handle decryption failure
- **WHEN** decryption fails (corrupted data or wrong key)
- **THEN** the repository logs the error with guild ID and setting key
- **AND** throws `IllegalStateException` with sanitized message (no key exposure)
- **EXPECT** Clear error for debugging without security risk

---

### Requirement: Setting Key Constants
The system SHALL define constants for commonly used setting keys to ensure consistency across the codebase. Constants SHALL be defined in a `SettingKeys` object with clear naming and documentation.

#### Scenario: Access AI model setting key
- **WHEN** code needs to retrieve the AI model setting
- **THEN** it uses `SettingKeys.AI_MODEL` constant
- **AND** the constant maps to the correct ID in `SettingCodesTable`
- **EXPECT** Type-safe access without magic numbers

#### Scenario: Access API key setting
- **WHEN** code needs to retrieve the OpenRouter API key
- **THEN** it uses `SettingKeys.OPENROUTER_API_KEY` constant
- **AND** the repository automatically encrypts/decrypts this setting
- **EXPECT** Seamless encryption without caller awareness

---

### Requirement: Transaction Management
The system SHALL wrap all database operations in Exposed transactions to ensure atomicity and consistency. Transactions SHALL use the injected `Database` instance and SHALL handle exceptions appropriately.

#### Scenario: Successful transaction commit
- **WHEN** a repository method completes successfully
- **THEN** the Exposed transaction commits automatically
- **AND** changes are persisted to the database
- **EXPECT** ACID guarantees for all operations

#### Scenario: Transaction rollback on error
- **WHEN** an exception occurs during a repository operation
- **THEN** the Exposed transaction rolls back automatically
- **AND** no partial changes are persisted
- **AND** the exception is propagated to the caller
- **EXPECT** Database remains in consistent state

#### Scenario: Concurrent access handling
- **WHEN** multiple requests access the same setting concurrently
- **THEN** SQLite's locking ensures serialized access
- **AND** transactions complete in order
- **EXPECT** No race conditions or data corruption
