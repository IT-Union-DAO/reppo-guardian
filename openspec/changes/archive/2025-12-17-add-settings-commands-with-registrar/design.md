## Context

The project uses Kord (Kotlin Discord API wrapper) for Discord bot interactions and Koin for dependency injection. Commands are currently handled via a chain of responsibility pattern. This design integrates automatic slash command registration with Discord's bulk upsert API and centralizes command lifecycle management.

**Constraints:**
- Commands must be registered on `GuildCreateEvent` to ensure they appear for the guild
- Singleton scope for command registrar (one instance per application)
- `@Single` scope for command handlers for consistency
- Configuration-driven initialization via `discord.init-commands` property
- No exception handling required (as per user request)

## Goals / Non-Goals

**Goals:**
- Automatic discovery and registration of slash commands
- Centralized command registration logic independent of Discord client
- Support for command options (subcommands, parameters) via Kord's `SlashCommandCreate` builder
- Extensible design: new commands require only new handler class + Koin registration
- Configuration-driven enablement for init-commands feature

**Non-Goals:**
- Global slash commands (only guild-scoped)
- Command permission system (that's a future concern)
- Command validation framework (basic validation only)

## Decisions

### 1. Command Registrar as Singleton

**Decision:** Create a dedicated `CommandRegistrar` singleton that holds command metadata and registers via Kord's bulk upsert API.

**Rationale:**
- Single responsibility: registration logic isolated from client lifecycle
- Reusable: can be invoked on any `GuildCreateEvent`
- Testable: can be invoked independently (though tests excluded)
- Stateless: only holds immutable command definitions

**Alternatives considered:**
- Inline registration in `DiscordClient.registerHandlers()` - couples concerns
- Lazy registration on first command - introduces state complexity

### 2. Command Handlers as Singletons

**Decision:** Mark command handlers as `@Single` scope (not `@Factory`).

**Rationale:**
- Handlers are stateless; no need for multiple instances
- Consistent lifecycle management (one instance per app)
- Allows injection of shared dependencies (HttpClient, settings managers, etc.)

**Note:** Current `HelpCommandHandler` is `@Factory` - will be updated to `@Single`.

### 3. Configuration-Driven Initialization

**Decision:** Respect `discord.init-commands` property; skip initialization if false.

**Rationale:**
- Allows opt-in behavior for multi-environment deployments
- Non-invasive: if disabled, command registrar is never invoked
- Aligns with existing `AppConfig.DiscordProperties` pattern

### 4. Kord Slash Command API

**Decision:** Use `kord.bulkOverwriteGlobalApplicationCommands()` for registration and `SlashCommandCreate` builder for command definitions.

**Rationale:**
- Bulk API is efficient (single request for all commands)
- `SlashCommandCreate` builder supports subcommands natively
- Aligns with Kord 0.13.1 API surface

### 5. Guild-Scoped Commands Only

**Decision:** Register commands at guild level (not globally).

**Rationale:**
- Faster test/development cycles (guild commands appear immediately)
- Privacy: commands don't expose bot capability to unrelated servers
- Simpler debugging (only see commands in target guild)

## Risks / Trade-offs

| Risk | Mitigation |
|------|-----------|
| **Duplicate commands on repeated GuildCreateEvent** | Kord's bulk upsert naturally de-duplicates; no risk |
| **Command option complexity** | Use builder DSL; keep options simple initially |
| **Missing command handlers at startup** | Koin scans all handlers; verify with `ComponentScan` |
| **Token refresh issues during registration** | No special handling; Kord manages token refresh internally |

## Migration Plan

**Phase 1 (this change):**
- Create `CommandRegistrar` singleton
- Implement `SettingsCommandHandler` with subcommands
- Wire registrar into `GuildCreateEvent` handler
- Add init hook in `AppConfig`

**Phase 2 (future):**
- Add permission checks to handlers
- Implement settings persistence layer
- Add more subcommands as needed

## Open Questions

1. **Subcommand nesting depth**: Should `/settings moderator set` be a single subcommand or nested groups? → Decision: Single subcommand level for MVP
2. **Error responses for settings commands**: What should happen if invalid moderator or key provided? → Decision: Defer to handler implementation; log and respond with validation error
3. **Ephemeral vs Public responses**: Should settings change confirmations be ephemeral? → Decision: Caller-visible ephemerals; changes logged for audit
