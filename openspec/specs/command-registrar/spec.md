## Purpose
The Command Registrar capability manages automatic registration of Discord slash commands via Kord's bulk upsert API. It provides centralized command lifecycle management, configuration-driven initialization, and extensible command definitions for the Discord bot.
## Requirements
### Requirement: Command Registrar Singleton
The system SHALL provide a `CommandRegistrar` singleton component that manages automatic registration of slash commands via Kord's bulk upsert API. The registrar SHALL:
- Be scoped as `@Single` Koin component
- Hold a collection of command definitions (metadata without state)
- Expose a public method `registerCommands(kord: Kord, guildId: Snowflake)` for command registration
- Be invoked on `GuildCreateEvent` to ensure commands appear for the guild
- Support extensibility: new commands are registered by adding new command definitions

#### Scenario: Registrar instantiation
- **WHEN** the application starts
- **THEN** Koin creates a single instance of `CommandRegistrar`
- **AND** the instance holds command definitions for: `help`, `settings`
- **AND** the instance remains alive for the application lifetime

#### Scenario: Command registration on guild join
- **WHEN** a `GuildCreateEvent` is triggered (bot joins a guild)
- **THEN** the `DiscordClient` invokes `registrar.registerCommands(kord, event.guild.id)`
- **AND** the registrar calls `kord.bulkOverwriteGuildApplicationCommands(guildId) { ... }`
- **AND** all command definitions are sent to Discord
- **AND** commands appear in the guild immediately

#### Scenario: Command definitions for /help
- **WHEN** the registrar builds command definitions
- **THEN** it includes a `/help` command with:
  - Name: `help`
  - Description: `Show help and available commands`
  - No required parameters
- **AND** the command is registered via Kord's `SlashCommandCreate` builder

#### Scenario: Command definitions for /settings
- **WHEN** the registrar builds command definitions
- **THEN** it includes a `/settings` command with:
  - Name: `settings`
  - Description: `Configure bot settings`
  - Subcommands:
    - `moderator set <@user> [publicKey]` (moderator assignment)
    - `openrouter-key set <key>` (API key configuration)
- **AND** each subcommand includes proper option definitions
- **AND** the command is registered via Kord's `SlashCommandCreate` builder

#### Scenario: Bulk registration efficiency
- **WHEN** multiple commands need registration
- **THEN** the registrar uses a single `bulkOverwriteGuildApplicationCommands()` call
- **AND** all commands are sent in one batch request
- **AND** Discord responds with all registered commands

---

### Requirement: Command Registration Configuration
The system SHALL respect the `discord.init-commands` boolean property from `AppConfig.DiscordProperties`. When enabled, the registrar SHALL be invoked; when disabled, command registration SHALL be skipped.

#### Scenario: Registration enabled
- **WHEN** `discord.init-commands` is set to `true` in application.yaml
- **THEN** `DiscordClient` invokes the registrar on `GuildCreateEvent`
- **AND** commands are registered for the guild

#### Scenario: Registration disabled
- **WHEN** `discord.init-commands` is set to `false` in application.yaml
- **THEN** `DiscordClient` does NOT invoke the registrar
- **AND** no commands are registered
- **AND** users cannot execute slash commands in the guild

#### Scenario: Configuration property reading
- **WHEN** the Discord client initializes
- **THEN** it reads `discord.init-commands` from `AppConfig.DiscordProperties`
- **AND** uses the boolean value to determine whether to register commands

---

### Requirement: GuildCreateEvent Integration
The system SHALL integrate command registration with Discord's `GuildCreateEvent`. When a guild join event occurs, the system SHALL:
- Receive the `GuildCreateEvent` in `DiscordClient.registerHandlers()`
- Check if `discord.init-commands` is enabled
- If enabled, invoke `registrar.registerCommands(kord, event.guild.id)`
- Log registration attempts and results

#### Scenario: Bot joins a guild
- **WHEN** the bot is invited to a new Discord guild
- **THEN** Discord sends a `GuildCreateEvent`
- **AND** the `DiscordClient` receives the event
- **AND** if enabled, the registrar is invoked with the guild ID
- **AND** slash commands are registered for that guild

#### Scenario: Multiple guild joins
- **WHEN** the bot joins multiple guilds
- **THEN** a `GuildCreateEvent` is triggered for each guild
- **AND** the registrar is invoked for each guild independently
- **AND** each guild has its own set of registered commands

#### Scenario: Command registration logging
- **WHEN** the registrar registers commands for a guild
- **THEN** it logs: guild ID, command names registered, success/failure status
- **AND** the log level is INFO for successful registrations
- **AND** the log level is WARN for failed registrations

---

### Requirement: Extensible Command Definition Pattern
The system SHALL support addition of new commands without modifying the registrar's core logic. New commands are added by:
1. Creating a new handler class implementing `SlashCommandHandler`
2. Registering the handler as a `@Single` component with Koin
3. Adding a command definition entry in the registrar (method or configuration)

#### Scenario: Adding a new command handler
- **WHEN** a new `ModerationCommandHandler` is created and registered as `@Single`
- **THEN** it is automatically discovered by Koin
- **AND** the command chain can route messages to it
- **AND** new command definitions can be added to the registrar

#### Scenario: Command definition addition
- **WHEN** a new command definition is added to the registrar
- **THEN** it is included in the next `registerCommands()` invocation
- **AND** existing commands remain unchanged
- **AND** the new command appears for the guild

---

### Requirement: Discord Event Processor Integration
The system SHALL provide a `@Single` Koin-managed Discord event processor component that initializes and manages the Kord Discord client lifecycle during application startup. The processor SHALL:
- Accept `CommandRegistrar` as a dependency
- Invoke registrar on `GuildCreateEvent` if `discord.init-commands` is enabled
- Ensure registrar is called after the Kord client is fully initialized
- Handle any registration errors gracefully without crashing the event processor

#### Scenario: Discord client with registrar dependency
- **WHEN** `DiscordClient` is instantiated by Koin
- **THEN** it receives `CommandRegistrar` as an injected dependency
- **AND** the registrar is available for use in event handlers
- **AND** no NullPointerExceptions occur during initialization

#### Scenario: Command registration on guild event
- **WHEN** `GuildCreateEvent` is triggered
- **THEN** the `DiscordClient` checks `discord.init-commands`
- **AND** if enabled, calls `registrar.registerCommands(kord, guildId)`
- **AND** slash commands appear in the guild

#### Scenario: Graceful handling of registration errors
- **WHEN** the registrar encounters an error during registration
- **THEN** the error is logged
- **AND** the Discord client continues processing events
- **AND** the bot remains operational

---

### Requirement: Message command registration
The system SHALL support registration of message context menu commands in addition to slash commands.

#### Scenario: System registers message commands alongside slash commands
- **WHEN** the CommandRegistrar is registering commands for a guild
- **THEN** the system SHALL register both slash commands and message commands
- **AND** message commands SHALL be registered with appropriate permissions
- **AND** message commands SHALL be guild-scoped for development

#### Scenario: Mark Message command registration
- **WHEN** the system needs to register the Mark Message command
- **THEN** the command registrar SHALL register a message command named "Mark Message"
- **AND** restrict it to users with ModerateMembers or Administrator permissions
- **AND** make it available in the message context menu

### Requirement: RLHF Dataset Export Command Registration

The system SHALL register the "Export RLHF Dataset" command with Discord. The registration MUST:

- Register the command as a chat input command (slash command)
- Set appropriate permissions (administrator only)
- Include descriptive help text about exporting annotated scam logs for reinforcement learning
- Be available in guild contexts only

#### Scenario: Command registration at startup

- **WHEN** the bot starts up
- **THEN** the command registrar SHALL register the "Export RLHF Dataset" command
- **AND** the command SHALL be available to users with administrator permissions
- **AND** the command SHALL include appropriate help text about exporting reinforcement learning datasets

#### Scenario: Command execution

- **WHEN** an administrator uses the "/export-rlhf-dataset" command
- **THEN** Discord SHALL route the command to the appropriate handler
- **AND** the system SHALL process the RLHF dataset export request

