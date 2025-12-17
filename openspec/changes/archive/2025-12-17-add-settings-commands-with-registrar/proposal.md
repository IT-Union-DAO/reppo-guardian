## Why

The Discord bot needs structured command management to handle configuration changes for moderators and API integrations. Currently, commands are manually registered. A centralized command registrar with singleton pattern allows:
- Automatic registration of commands on guild events
- Centralized command lifecycle management
- Separation of command registration logic from Discord client initialization
- Extensible architecture for adding new commands

## What Changes

- **New Capability: Settings Commands** - Implements `/settings` command with subcommands for moderator assignment and OpenRouter key configuration
- **New Capability: Command Registrar** - Introduces a singleton component that manages command registration via Kord's bulk upsert API
- **Modified Capability: Discord Client Initialization** - Adds hook for command registrar invocation on `GuildCreateEvent`
- **Modified Capability: Help Command** - Implements proper response handling with ephemeral messages for the caller

Commands are registered as Singleton components and discovered automatically by the registrar.

## Impact

- **Affected specs:**
  - `discord-event-handler` (modified for command registrar integration)
  - New: `settings-commands` (moderator and API key management)
  - New: `command-registrar` (automatic command registration)

- **Affected code:**
  - `src/main/kotlin/su/dunkan/reppo/discord/command/` (new handlers)
  - `src/main/kotlin/su/dunkan/reppo/config/AppConfig.kt` (init-commands hook)
  - `src/main/kotlin/su/dunkan/reppo/discord/DiscordClient.kt` (GuildCreateEvent handler)

- **No breaking changes** - Pure addition with integration points for existing infrastructure
