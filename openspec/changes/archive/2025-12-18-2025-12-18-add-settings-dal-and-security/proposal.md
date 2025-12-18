# Add Settings DAL and Security Enhancements

## Why

The bot needs to display configured AI model and masked API key in `/help` command, requiring database access to retrieve settings. Additionally, sensitive data like API keys must be encrypted at rest following security best practices. Settings commands should be restricted to guild administrators only, both for execution and autocomplete visibility.

## What Changes

- Add a DAL component (`SettingsRepository`) using Exposed DSL for CRUD operations on settings
- Add encrypted storage for sensitive settings (API keys) using best practices
- Update `/help` command to display:
  - Chosen AI model (default: `xiaomi/mimo-v2-flash:free`)
  - Masked API key showing only first 3 characters
- Add admin permission verification for `/settings` command execution
- Restrict `/settings` command autocomplete to administrators only
- Add integration between `CommandRegistrar` and permissions system

## Impact

- **Affected specs**: 
  - `settings-dal` (NEW) - Database access layer for settings
  - `settings-commands` (MODIFIED) - Admin permission checks
  - `command-registrar` (MODIFIED) - Permission-based autocomplete
  
- **Affected code**:
  - `src/main/kotlin/su/dunkan/reppo/dal/` - New `SettingsRepository.kt`
  - `src/main/kotlin/su/dunkan/reppo/discord/command/handlers/HelpCommandHandler.kt` - Display settings
  - `src/main/kotlin/su/dunkan/reppo/discord/command/handlers/SettingsCommandHandler.kt` - Permission checks
  - `src/main/kotlin/su/dunkan/reppo/discord/command/CommandRegistrar.kt` - Admin-only autocomplete
  - `gradle/libs.versions.toml` - May need crypto library for encryption

- **Dependencies**:
  - Requires Exposed database access (already in project)
  - May require adding encryption library (e.g., jasypt or kotlin-crypto)
