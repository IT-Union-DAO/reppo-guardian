## MODIFIED Requirements

### Requirement: Command Registration with Global Guild Commands
The system SHALL provide a `CommandRegistrar` component that registers Discord slash commands with the Discord API using Kord's command builder DSL. The registrar SHALL:
- Be invoked automatically on `GuildCreateEvent` when `discord.init-commands: true` is set
- Use `guild.createChatInputCommand()` for guild-specific command registration
- Support command hierarchies with subcommands and subcommand groups
- **Set `defaultMemberPermissions` to restrict command visibility based on user permissions**
- Include descriptions, options, and parameter types for all commands
- Log successful and failed command registrations

#### Scenario: Register slash command with admin-only autocomplete
- **WHEN** the bot registers the `/settings` command
- **THEN** the registrar uses `guild.createChatInputCommand()` with Kord DSL
- **AND** sets `defaultMemberPermissions = Permissions(Permission.Administrator)`
- **AND** Discord hides the command from autocomplete for non-admin users
- **AND** only users with Administrator permission see `/settings` in autocomplete
- **EXPECT** Command visibility restricted at Discord API level

#### Scenario: Register public commands without permission restrictions
- **WHEN** the bot registers the `/help` command
- **THEN** the registrar does NOT set `defaultMemberPermissions`
- **AND** the command is visible to all users in autocomplete
- **EXPECT** Public commands remain accessible to everyone

#### Scenario: Register moderator-set subcommand with admin permissions
- **WHEN** registering the `/settings moderator set` subcommand
- **THEN** the parent command has `defaultMemberPermissions = Permissions(Permission.Administrator)`
- **AND** the subcommand inherits the permission restriction
- **AND** only admins see the `moderator` subgroup in autocomplete
- **EXPECT** Hierarchical permission inheritance

#### Scenario: Register openrouter-key-set subcommand with admin permissions
- **WHEN** registering the `/settings openrouter-key set` subcommand
- **THEN** the parent command has `defaultMemberPermissions = Permissions(Permission.Administrator)`
- **AND** only admins can autocomplete and execute the command
- **EXPECT** Sensitive commands hidden from non-admin users

---

## ADDED Requirements

### Requirement: Permission-Based Autocomplete Filtering
The system SHALL use Discord's `defaultMemberPermissions` field to control which users see commands in autocomplete. This SHALL prevent non-admin users from discovering admin-only commands through Discord's UI.

#### Scenario: Admin user sees all commands in autocomplete
- **WHEN** a user with `Administrator` permission types `/` in a guild
- **THEN** Discord shows both `/help` and `/settings` in autocomplete
- **EXPECT** Full command visibility for admins

#### Scenario: Non-admin user sees only public commands
- **WHEN** a user without `Administrator` permission types `/` in a guild
- **THEN** Discord shows only `/help` in autocomplete
- **AND** `/settings` is NOT visible
- **EXPECT** Admin commands hidden from non-privileged users

#### Scenario: Autocomplete respects permission changes
- **WHEN** a user is granted `Administrator` permission
- **THEN** Discord updates autocomplete suggestions immediately
- **AND** `/settings` becomes visible to the user
- **EXPECT** Real-time permission reflection in UI
