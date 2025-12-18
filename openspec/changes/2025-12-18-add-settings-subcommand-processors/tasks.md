# Implementation Tasks

## 1. Manager Repository Implementation

- [ ] 1.1 Create `ManagerRepository` class
  - Create file at `src/main/kotlin/su/dunkan/reppo/dal/ManagerRepository.kt`
  - Annotate with `@Single` for Koin dependency injection
  - Inject `Database` instance in constructor
  - Add KotlinLogging logger instance

- [ ] 1.2 Implement `upsertManager()` method
  - Signature: `fun upsertManager(guildId: String, userId: String, publicKey: String?)`
  - Wrap in `transaction(database) { }` block
  - Check if record exists with `ManagerTable.selectAll().where { ... }.singleOrNull()`
  - If exists, use `ManagerTable.update()` to set public key
  - If not exists, use `ManagerTable.insert()` with all fields
  - Log operation at DEBUG level after success
  - Handle null public key by storing empty string or NULL based on table schema

- [ ] 1.3 Implement `deleteManager()` method
  - Signature: `fun deleteManager(guildId: String, userId: String): Boolean`
  - Wrap in `transaction(database) { }` block
  - Use `ManagerTable.deleteWhere { }` with guild ID and user ID conditions
  - Return true if deletedCount > 0, false otherwise
  - Log deletion at DEBUG level if successful

- [ ] 1.4 Implement `getManagers()` method
  - Signature: `fun getManagers(guildId: String): List<ManagerRecord>`
  - Define data class `ManagerRecord(val userId: String, val publicKey: String?)`
  - Wrap in `transaction(database) { }` block
  - Use `ManagerTable.selectAll().where { guildId eq ... }`
  - Map results to list of `ManagerRecord` instances
  - Return empty list if no results

- [ ] 1.5 Add comprehensive KDoc comments
  - Document class purpose and usage patterns
  - Document each method with parameters, return values, and exceptions
  - Add usage examples in comments
  - Document transaction isolation behavior

## 2. Subcommand Parameter Extraction

- [ ] 2.1 Add subcommand name extraction helper
  - Create `private fun getSubcommandName(event: ChatInputCommandInteractionCreateEvent): String?`
  - Extract from `event.interaction.command.options.firstOrNull()?.name`
  - Return null if no subcommand (shouldn't happen with proper registration)
  - Add defensive null check and log warning if null

- [ ] 2.2 Add parameter extraction for moderator-set
  - Create `private fun extractModeratorSetParams(event: ChatInputCommandInteractionCreateEvent): ModeratorSetParams?`
  - Define data class `private data class ModeratorSetParams(val userId: String, val publicKey: String?)`
  - Extract user option using Kord's typed getters
  - Extract optional public key string
  - Return null and log error if required user parameter is missing
  - Handle missing optional public key gracefully

- [ ] 2.3 Add parameter extraction for openrouter-key-set
  - Create `private fun extractOpenRouterKeySetParams(event: ChatInputCommandInteractionCreateEvent): String?`
  - Extract key parameter using Kord's string option getter
  - Return null and log error if key parameter is missing
  - Do not trim or modify the key value

## 3. Moderator Set Subcommand Processor

- [ ] 3.1 Inject `ManagerRepository` into `SettingsCommandHandler`
  - Add constructor parameter: `private val managerRepository: ManagerRepository`
  - Koin will automatically inject the repository
  - Update class documentation to mention new dependency

- [ ] 3.2 Implement `handleModeratorSet()` method
  - Signature: `private suspend fun handleModeratorSet(event: ChatInputCommandInteractionCreateEvent, response: EphemeralInteractionResponseBehavior)`
  - Extract guild ID from event
  - Call `extractModeratorSetParams(event)` to get user ID and public key
  - If extraction fails, respond with error and return early
  - Wrap repository call in try-catch for database errors
  - Call `managerRepository.upsertManager(guildId, userId, publicKey)`
  - On success, respond with `"✅ Moderator set: <@$userId>"`
  - On failure, log error and respond with generic error message

- [ ] 3.3 Add audit logging for moderator set
  - Log at INFO level after successful upsert: `"SETTINGS_CHANGE: type=moderator_set, guild=$guildId, moderator=$userId, changedBy=${event.interaction.user.id}, timestamp=${Instant.now()}"`
  - Do NOT log the public key value
  - Include error context in ERROR logs (but not sensitive data)

- [ ] 3.4 Add error handling for edge cases
  - Handle case where user mention is invalid (shouldn't happen via Discord UI)
  - Handle database constraint violations gracefully
  - Handle transaction timeouts with appropriate error messages
  - Ensure all error responses are ephemeral

## 4. OpenRouter Key Set Subcommand Processor

- [ ] 4.1 Implement `handleOpenRouterKeySet()` method
  - Signature: `private suspend fun handleOpenRouterKeySet(event: ChatInputCommandInteractionCreateEvent, response: EphemeralInteractionResponseBehavior)`
  - Extract guild ID from event
  - Call `extractOpenRouterKeySetParams(event)` to get API key
  - If extraction fails, respond with error and return early
  - Wrap repository call in try-catch for database and encryption errors
  - Call `settingsRepository.upsertSetting(guildId, SettingKeys.OPENROUTER_API_KEY, key)`
  - On success, respond with `"✅ OpenRouter API key configured"`
  - On failure, log error (WITHOUT key value) and respond with generic error

- [ ] 4.2 Add audit logging for API key set
  - Log at INFO level after success: `"SETTINGS_CHANGE: type=api_key_set, guild=$guildId, setting=OPENROUTER_API_KEY, changedBy=${event.interaction.user.id}, timestamp=${Instant.now()}"`
  - NEVER log the actual API key value (plaintext or encrypted)
  - Log encryption errors at ERROR level without exposing key

- [ ] 4.3 Ensure API key is never echoed in responses
  - Double-check response messages do not include any part of the key
  - Verify error messages don't leak key information
  - Test with various key formats to ensure no accidental logging

## 5. Subcommand Routing Logic

- [ ] 5.1 Update `SettingsCommandHandler.handle()` method
  - Remove placeholder response code (lines 91-101)
  - After admin permission check, extract subcommand name
  - Add when expression to route based on subcommand name:
    ```kotlin
    when (val subcommand = getSubcommandName(event)) {
        "moderator-set" -> handleModeratorSet(event, response)
        "openrouter-key-set" -> handleOpenRouterKeySet(event, response)
        else -> handleUnknownSubcommand(event, response, subcommand)
    }
    ```

- [ ] 5.2 Implement `handleUnknownSubcommand()` method
  - Signature: `private suspend fun handleUnknownSubcommand(event: ChatInputCommandInteractionCreateEvent, response: EphemeralInteractionResponseBehavior, subcommand: String?)`
  - Log WARNING: `"Unknown settings subcommand: $subcommand, userId=${event.interaction.user.id}"`
  - Respond with: `"❌ Unknown settings subcommand"`
  - This should never happen in production with proper command registration

- [ ] 5.3 Remove placeholder help text
  - Delete the current placeholder response showing available subcommands
  - The command registration already handles autocomplete/discovery
  - Actual commands now execute instead of showing help

## 6. Testing and Validation

- [ ] 6.1 Write unit tests for ManagerRepository
  - Test upsertManager() insert case
  - Test upsertManager() update case  
  - Test deleteManager() with existing and non-existent records
  - Test getManagers() with multiple managers
  - Test getManagers() with empty result
  - Test null public key handling

- [ ] 6.2 Integration test for moderator-set subcommand
  - Create test Discord server with test user
  - Execute `/settings moderator-set @testuser testkey123`
  - Verify record appears in ManagerTable with correct data
  - Execute again with different public key, verify update
  - Verify ephemeral response message format

- [ ] 6.3 Integration test for openrouter-key-set subcommand
  - Execute `/settings openrouter-key-set sk_or_test...`
  - Verify encrypted key is stored in SettingsTable
  - Retrieve via SettingsRepository and verify decryption works
  - Verify ephemeral response doesn't echo the key
  - Execute again to test update path

- [ ] 6.4 Test error handling scenarios
  - Test with database connection failure (mock database error)
  - Test with encryption key missing (should fail gracefully)
  - Test with invalid user mention (if possible to simulate)
  - Verify all error messages are ephemeral and don't leak sensitive data

- [ ] 6.5 Test audit logging
  - Execute both subcommands successfully
  - Verify INFO level logs contain required fields
  - Verify logs do NOT contain sensitive data (keys, public keys)
  - Execute with failures and verify ERROR logs are helpful

- [ ] 6.6 Manual testing in Discord
  - Test `/settings moderator-set @realuser` without public key
  - Test `/settings moderator-set @realuser abc123` with public key
  - Test `/settings openrouter-key-set sk_or_...` with real API key format
  - Verify autocomplete shows parameter hints correctly
  - Verify responses are ephemeral (only visible to caller)
  - Verify non-admin users still cannot execute (permission check still works)

- [ ] 6.7 Validate with OpenSpec
  - Run `openspec validate 2025-12-18-add-settings-subcommand-processors --strict`
  - Fix any validation errors or warnings
  - Ensure all scenarios follow proper format
  - Verify all cross-references to other specs are valid

## 7. Documentation

- [ ] 7.1 Update inline code documentation
  - Add KDoc to all new methods in SettingsCommandHandler
  - Document parameter extraction logic and error cases
  - Add usage examples for ManagerRepository
  - Document security considerations (encryption, audit logging)

- [ ] 7.2 Update README.md
  - Add section documenting `/settings moderator-set` usage
  - Add section documenting `/settings openrouter-key-set` usage
  - Explain moderator public key optional parameter
  - Note that all settings commands are admin-only

- [ ] 7.3 Add security notes to DEPLOYMENT.md
  - Document that API keys are encrypted at rest
  - Explain audit logging behavior
  - Note that public keys are stored as-is (validation deferred)
  - Remind operators about SETTINGS_ENCRYPTION_KEY requirement

## 8. Cleanup and Finalization

- [ ] 8.1 Remove placeholder code
  - Ensure all placeholder comments are removed
  - Remove the "Note: This is a placeholder implementation" message
  - Clean up any temporary debug logging

- [ ] 8.2 Code review checklist
  - Verify all database operations use transactions
  - Verify all error responses are ephemeral
  - Verify no sensitive data is logged
  - Verify consistent error message format
  - Verify audit logs include all required fields

- [ ] 8.3 Final integration test
  - Deploy to test Discord server
  - Execute full workflow: set moderator, set API key, verify in database
  - Verify `/help` command shows masked API key after configuration
  - Verify admin-only restriction still works
  - Verify all responses appear correctly in Discord UI
