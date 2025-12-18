# Add Settings Subcommand Processors

## Why

The `/settings` command currently only displays a placeholder message listing available subcommands without actually processing them. Users cannot configure moderators or API keys through Discord, forcing manual database manipulation. This change implements the actual subcommand processing logic to enable full settings management via Discord slash commands.

## What Changes

- Add subcommand extraction logic to parse Discord interaction events
- Implement processor for `/settings moderator-set` to store moderators in `ManagerTable`
- Implement processor for `/settings openrouter-key-set` to store encrypted API keys via `SettingsRepository`
- Update `SettingsCommandHandler` to route to appropriate processors based on subcommand
- Add comprehensive error handling and validation for user inputs
- Add audit logging for all settings changes

## Impact

- **Affected specs**: 
  - `settings-subcommand-processors` (NEW) - Subcommand parsing and processing
  - `settings-commands` (MODIFIED) - Complete subcommand handling implementation
  
- **Affected code**:
  - `src/main/kotlin/su/dunkan/reppo/discord/command/handlers/SettingsCommandHandler.kt` - Add subcommand routing
  - `src/main/kotlin/su/dunkan/reppo/dal/` - May need `ManagerRepository` for moderator CRUD
  
- **Dependencies**:
  - Requires `SettingsRepository` (already implemented)
  - Requires `ManagerTable` (already defined)
  - Requires Kord interaction API for parameter extraction
