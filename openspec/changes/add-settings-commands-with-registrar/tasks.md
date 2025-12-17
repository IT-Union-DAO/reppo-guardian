## Implementation Checklist

### 1. Help Command Enhancement
- [ ] 1.1 Update `HelpCommandHandler` to use `deferEphemeralResponse()` instead of `deferPublicResponse()`
- [ ] 1.2 Implement welcome message with bot name and purpose in `HelpCommandHandler`
- [ ] 1.3 Add brief command usage instructions to help response
- [ ] 1.4 Change handler scope from `@Factory` to `@Single` in Koin registration
- [ ] 1.5 Verify help command handler is discoverable by Koin (ComponentScan)

### 2. CommandRegistrar Singleton Implementation
- [ ] 2.1 Create `CommandRegistrar` class in `src/main/kotlin/su/dunkan/reppo/discord/command/`
- [ ] 2.2 Annotate class with `@Single` for Koin singleton scope
- [ ] 2.3 Implement `registerCommands(kord: Kord, guildId: Snowflake)` public method
- [ ] 2.4 Add `/help` command definition using Kord's `SlashCommandCreate` builder
- [ ] 2.5 Add `/settings` command definition with `moderator` and `openrouter-key` subcommands
- [ ] 2.6 Implement bulk upsert logic using `kord.bulkOverwriteGuildApplicationCommands()`
- [ ] 2.7 Add logging for registration attempts and results

### 3. SettingsCommandHandler Implementation
- [ ] 3.1 Create `SettingsCommandHandler` class in `src/main/kotlin/su/dunkan/reppo/discord/command/`
- [ ] 3.2 Implement `SlashCommandHandler` interface (canHandle, handle methods)
- [ ] 3.3 Implement `canHandle()` to match `/settings` command name
- [ ] 3.4 Annotate class with `@Single` for Koin singleton scope
- [ ] 3.5 Extract subcommand name from `event.interaction.command.options`
- [ ] 3.6 Implement `/settings moderator set` subcommand logic
  - [ ] 3.6.1 Extract Discord mention (user ID) from options
  - [ ] 3.6.2 Extract optional public key parameter
  - [ ] 3.6.3 Store moderator assignment in configuration/database
  - [ ] 3.6.4 Send ephemeral confirmation to caller
- [ ] 3.7 Implement `/settings openrouter-key set` subcommand logic
  - [ ] 3.7.1 Extract API key from options
  - [ ] 3.7.2 Validate key format (basic validation)
  - [ ] 3.7.3 Store API key securely in configuration
  - [ ] 3.7.4 Send ephemeral confirmation (without echoing key)
- [ ] 3.8 Add audit logging for all settings changes
- [ ] 3.9 Use ephemeral responses for both subcommands

### 4. Discord Client Integration
- [ ] 4.1 Update `DiscordClient` to accept `CommandRegistrar` as dependency (constructor injection)
- [ ] 4.2 In `registerHandlers()`, add handler for `GuildCreateEvent`
- [ ] 4.3 Inside `GuildCreateEvent` handler, check `discordProperties.initCommands`
- [ ] 4.4 If enabled, invoke `registrar.registerCommands(kord, event.guild.id)`
- [ ] 4.5 Add logging for guild join and command registration

### 5. AppConfig Enhancement
- [ ] 5.1 Add method to `DiscordProperties` to expose `initCommands` property for explicit access
- [ ] 5.2 Verify `discord.init-commands` property is loaded from application.yaml
- [ ] 5.3 Add default value in property definition (default: false for safety)
- [ ] 5.4 Document the property in code comments

### 6. Koin Integration and Component Scanning
- [ ] 6.1 Verify `@ComponentScan("su.dunkan.reppo")` in `ApplicationConfig` discovers new handlers
- [ ] 6.2 Create test (manual or through logging) to confirm handlers are registered
- [ ] 6.3 Ensure `CommandRegistrar` is instantiated as singleton
- [ ] 6.4 Ensure `HelpCommandHandler` is changed to singleton and discovered

### 7. Verification and Documentation
- [ ] 7.1 Verify all command handlers are marked as `@Single`
- [ ] 7.2 Add inline comments to explain Kord API usage for command registration
- [ ] 7.3 Document the flow: bot join → GuildCreateEvent → registrar.registerCommands()
- [ ] 7.4 Verify logging output shows command registration for debugging
- [ ] 7.5 Ensure no try-catch blocks (as per requirement)

### 8. Configuration and Defaults
- [ ] 8.1 Ensure application.yaml includes `discord.init-commands: true` for testing
- [ ] 8.2 Add comment in application.yaml explaining the feature
- [ ] 8.3 Update .env.example with `DISCORD_INIT_COMMANDS=true` if environment variable used

---

## Validation Checklist

- [ ] All command handlers implement `SlashCommandHandler`
- [ ] All command handlers are registered as `@Single` with Koin
- [ ] `CommandRegistrar` is accessible as singleton from `DiscordClient`
- [ ] Help command sends ephemeral response
- [ ] Settings command subcommands are properly defined
- [ ] GuildCreateEvent triggers command registration when enabled
- [ ] Logging shows command registration attempts and results
- [ ] No exception handling blocks present in new code
- [ ] Ephemeral responses hide from public channel view
- [ ] Subcommand option extraction works correctly
