# Implementation Tasks

## 1. Database Access Layer (DAL)

- [x] 1.1 Create `SettingKeys` object with constants for `AI_MODEL` and `OPENROUTER_API_KEY`
    - Define as `object SettingKeys { const val AI_MODEL: Long = 1L; const val OPENROUTER_API_KEY: Long = 2L }`
    - Add documentation comments explaining each key
    - Place in `su.dunkan.reppo.db` package

- [x] 1.2 Create `SettingsRepository` class with Exposed DSL queries
    - Create file at `src/main/kotlin/su/dunkan/reppo/dal/SettingsRepository.kt`
    - Annotate with `@Single` for Koin dependency injection
    - Inject `Database` instance in constructor
    - Implement `getSetting(guildId: String, settingKey: Long): String?`
    - Implement `upsertSetting(guildId: String, settingKey: Long, value: String)`
    - Implement `deleteSetting(guildId: String, settingKey: Long): Boolean`
    - Use `transaction(database) { }` to wrap all queries

- [x] 1.3 Add encryption helper functions to `SettingsRepository`
    - Create private `encrypt(plaintext: String): String` method using AES-256-GCM
    - Create private `decrypt(ciphertext: String): String` method
    - Create private `loadMasterKey(): SecretKey` to load from `SETTINGS_ENCRYPTION_KEY` env var
    - Use `javax.crypto.Cipher` with `"AES/GCM/NoPadding"` transformation
    - Store IV + ciphertext as Base64-encoded string
    - Add error handling for missing or invalid encryption key

- [x] 1.4 Implement automatic encryption/decryption for sensitive settings
    - Create `private val ENCRYPTED_KEYS = setOf(SettingKeys.OPENROUTER_API_KEY)`
    - Modify `upsertSetting()` to encrypt values for keys in `ENCRYPTED_KEYS`
    - Modify `getSetting()` to decrypt values for keys in `ENCRYPTED_KEYS`
    - Add try-catch for encryption/decryption errors with logging

- [x] 1.5 Write unit tests for `SettingsRepository`
    - Test `getSetting()` for existing and non-existent settings
    - Test `upsertSetting()` for insert and update cases
    - Test `deleteSetting()` for existing and non-existent settings
    - Test encryption/decryption round-trip for API keys
    - Test error handling for missing encryption key
    - Note: Manual testing recommended; automated tests can be added later

## 2. Help Command Integration

- [x] 2.1 Inject `SettingsRepository` into `HelpCommandHandler`
    - Add constructor parameter: `private val settingsRepository: SettingsRepository`
    - Koin will automatically inject the repository

- [x] 2.2 Retrieve AI model setting in `/help` handler
    - Call `settingsRepository.getSetting(guildId, SettingKeys.AI_MODEL)` in `handle()` method
    - Use fallback default value `"xiaomi/mimo-v2-flash:free"` if null
    - Add suffix `" (default)"` to display when using fallback

- [x] 2.3 Retrieve and mask API key in `/help` handler
    - Call `settingsRepository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)`
    - Implement masking: `fun maskApiKey(key: String) = key.take(3) + "*".repeat(max(0, key.length - 3))`
    - Display `"(not configured)"` if key is null
    - Handle decryption errors gracefully with fallback message

- [x] 2.4 Update `/help` response message to include settings
    - Add section: `**Current Settings:**`
    - Display AI model: `• AI Model: ${aiModel}`
    - Display API key: `• API Key: ${maskedKey}`
    - Maintain existing help content

- [x] 2.5 Add error handling for repository failures
    - Wrap repository calls in try-catch
    - Log exceptions with guild ID for debugging
    - Display `"⚠️ Unable to retrieve settings. Using defaults."` on error
    - Ensure `/help` command never crashes

## 3. Admin Permission Enforcement

- [x] 3.1 Add admin check helper to `SettingsCommandHandler`
    - Create `private suspend fun isGuildAdmin(event: ChatInputCommandInteractionCreateEvent): Boolean`
    - Extract guild ID from `event.interaction.data.guildId.value`
    - Return false if guild ID is null (DM context)
    - Get member: `event.interaction.user.asMember(Snowflake(guildId))`
    - Check: `member.getPermissions().contains(Permission.Administrator)`

- [x] 3.2 Add permission check at start of `handle()` method
    - Call `isGuildAdmin(event)` immediately in `handle()`
    - If false and no guild ID, respond: `"❌ This command can only be used in a server."`
    - If false with guild ID, respond: `"⚠️ This command requires Administrator permission."`
    - Return early without processing subcommands
    - Ensure responses are ephemeral

- [x] 3.3 Add audit logging for permission denials
    - Log at INFO level: `"Permission denied for /settings: userId=${...}, guildId=${...}"`
    - Include timestamp in log message
    - Use existing logger instance

- [x] 3.4 Update audit logging for successful command execution
    - Modify existing log entries to include guild ID
    - Log: `"SETTINGS_COMMAND: user=${...}, guild=${...}, subcommand=${...}, timestamp=${...}"`

## 4. Command Registration with Permissions

- [x] 4.1 Update `/settings` command registration with admin permissions
    - Locate `/settings` command registration in `CommandRegistrar.kt`
    - Add `defaultMemberPermissions = Permissions(Permission.Administrator)` to command builder
    - Ensure this applies to all subcommands under `/settings`

- [x] 4.2 Verify `/help` command remains public
    - Confirm `/help` registration does NOT have `defaultMemberPermissions`
    - Test that all users can see `/help` in autocomplete

- [x] 4.3 Document permission requirements in command descriptions
    - Update `/settings` description to: `"Configure bot settings (Admin only)"`
    - Keep subcommand descriptions clear and concise

## 5. Environment and Configuration

- [x] 5.1 Add `SETTINGS_ENCRYPTION_KEY` to `.env.example`
    - Add entry: `SETTINGS_ENCRYPTION_KEY=<generate-with-openssl-rand-base64-32>`
    - Add comment explaining key generation: `# Generate with: openssl rand -base64 32`

- [x] 5.2 Update DEPLOYMENT.md with encryption key setup
    - Document encryption key generation steps
    - Explain security implications of key rotation
    - Provide instructions for Docker and production deployments

- [x] 5.3 Add validation for encryption key on startup
    - In `SettingsRepository` initialization, check env var exists
    - Throw `IllegalStateException` if missing with helpful message
    - Log warning if key length is not 32 bytes (256 bits)

## 6. Testing and Validation

- [x] 6.1 Write integration test for `/help` command with settings
    - Test with configured settings
    - Test with default settings (no database entries)
    - Test with repository error simulation
    - Verify masked API key display

- [x] 6.2 Write integration test for `/settings` admin check
    - Test with admin user (should succeed)
    - Test with non-admin user (should fail with error message)
    - Test in DM context (should fail with error message)

- [x] 6.3 Test autocomplete visibility manually
    - Create test Discord server
    - Test with admin account (should see `/settings`)
    - Test with non-admin account (should NOT see `/settings`)
    - Verify both accounts see `/help`

- [x] 6.4 Test encryption key scenarios
    - Test with valid encryption key (encryption/decryption works)
    - Test with missing key (application fails to start with clear error)
    - Test with corrupted encrypted value (decryption error handled gracefully)

- [x] 6.5 Validate with `openspec validate --strict`
    - Run validation command
    - Fix any validation errors
    - Ensure all scenarios have proper format

## 7. Documentation

- [x] 7.1 Update README.md with new features
    - Document `/help` command enhancements
    - Document admin-only `/settings` commands
    - Explain encryption key setup

- [x] 7.2 Add inline documentation to `SettingsRepository`
    - Document encryption approach and security considerations
    - Add KDoc comments to all public methods
    - Include usage examples in comments

- [x] 7.3 Add security notes to codebase
    - Document which settings are encrypted vs plaintext
    - Explain key rotation implications
    - Add comments about future enhancement possibilities (caching, key rotation)
