## Purpose
The Settings Commands capability provides Discord slash commands for configuring bot behavior, including moderator assignment and API key management. It enables server administrators to manage bot settings through Discord interactions with ephemeral responses and audit logging.

## Requirements

### Requirement: Settings Command with Subcommands
The system SHALL provide a `/settings` slash command with subcommands for configuring bot behavior. The command SHALL support the following subcommands:
- `moderator set <@user> [publicKey]` - Assign a Discord user as moderator with optional cryptographic public key
- `openrouter-key set <key>` - Configure OpenRouter API key for LLM classification

#### Scenario: Moderator assignment with Discord mention
- **WHEN** user executes `/settings moderator set @alice` in Discord
- **THEN** the SettingsCommandHandler processes the event
- **AND** the mentioned user is set as the moderator for the guild
- **AND** an ephemeral response confirms the assignment to the caller
- **AND** no public message is visible to other users

#### Scenario: Moderator assignment with public key
- **WHEN** user executes `/settings moderator set @bob abc123xyz...` (with public key argument)
- **THEN** the moderator is assigned with the provided public key
- **AND** both the Discord ID and public key are stored in configuration
- **AND** an ephemeral confirmation is sent to the caller

#### Scenario: OpenRouter API key configuration
- **WHEN** user executes `/settings openrouter-key set sk_or_...` in Discord
- **THEN** the SettingsCommandHandler processes the event
- **AND** the API key is securely stored in the bot's configuration
- **AND** an ephemeral response confirms the key was set to the caller
- **AND** the key value is NOT echoed back in the response

#### Scenario: Settings command discovery
- **WHEN** a user types `/settings` in Discord
- **THEN** Discord autocomplete shows available subcommands: `moderator`, `openrouter-key`
- **AND** each subcommand shows parameter hints and descriptions

---

### Requirement: SettingsCommandHandler Implementation
The system SHALL provide a `SettingsCommandHandler` class that implements the `SlashCommandHandler` interface. The handler SHALL:
- Be registered as a `@Single` Koin component
- Implement `canHandle()` to match the `/settings` command name
- Implement `handle()` to route to appropriate subcommand logic
- Support asynchronous processing via coroutines
- Log all configuration changes for audit trail

#### Scenario: Subcommand routing
- **WHEN** `/settings moderator set @user` is received
- **THEN** the handler extracts the subcommand name and parameters
- **AND** routes to the appropriate subcommand processor
- **AND** invokes the processor with extracted parameters

#### Scenario: Parameter extraction from Discord interaction
- **WHEN** a user provides parameters in the slash command
- **THEN** the handler extracts options from `event.interaction.command.options`
- **AND** parses the Discord mention (if present) to extract user ID
- **AND** validates that all required parameters are present
- **AND** passes validated parameters to subcommand logic

#### Scenario: Audit logging of settings changes
- **WHEN** a moderator or API key is successfully set
- **THEN** the handler logs the action with: timestamp, changer Discord ID, setting name, new value (non-sensitive for keys)
- **AND** the log entry is stored for audit purposes

---

### Requirement: Help Command Enhancement for Ephemeral Responses
The system SHALL update the existing `/help` command to send a welcome message and brief ephemeral response to the caller. The response SHALL:
- Display a welcome message with bot name and purpose
- Provide brief command usage instructions
- Be sent as an ephemeral message (visible only to the command caller)
- Be sent within Discord's 3-second response requirement

#### Scenario: User executes /help command
- **WHEN** a user executes `/help` in Discord
- **THEN** the HelpCommandHandler processes the event
- **AND** a welcome message is prepared (e.g., "Welcome to Reppo Guardian...")
- **AND** brief command instructions are included
- **AND** the response is sent as ephemeral via `deferEphemeralResponse().respond()`
- **AND** only the command caller sees the message

#### Scenario: Help command response timing
- **WHEN** the handler receives the `/help` event
- **THEN** it defers the response immediately (within 0.1 seconds)
- **AND** prepares the message content
- **AND** sends the response before Discord's 3-second timeout
- **AND** no timeout errors occur

---

### Requirement: Slash Command Handler Chain Integration
The system SHALL implement a chain of responsibility pattern for processing Discord slash commands. The chain SHALL include all registered command handlers (as `@Single` Koin components). The `SlashCommandChain` SHALL:
- Accept a list of `SlashCommandHandler` instances injected by Koin
- Ensure handlers are invoked in registration order
- Support both new and existing handlers without modification to the chain itself
- Check permissions before delegating to handlers

#### Scenario: New settings handler in chain
- **WHEN** `SettingsCommandHandler` is registered as a `@Single` component
- **THEN** Koin includes it in the handler list injected into `SlashCommandChain`
- **AND** the handler receives `/settings` commands
- **AND** commands are routed correctly through the chain

#### Scenario: Multiple handlers in correct order
- **WHEN** multiple handlers are registered (e.g., HelpCommandHandler, SettingsCommandHandler)
- **THEN** each handler receives commands in sequence
- **AND** the first matching handler processes the command
- **AND** remaining handlers are skipped for that command

#### Scenario: System checks permissions before processing slash commands
- **WHEN** a slash command handler is found that can handle an event
- **THEN** the system SHALL call the handler's `hasPermission(event)` method
- **AND** if it returns false, the system SHALL return without processing the command
- **AND** if it returns true, the system SHALL call the handler's `handle(event)` method

#### Scenario: Handler without permission cannot process command
- **WHEN** a user without proper permissions executes a slash command
- **AND** the handler's `hasPermission(event)` method returns false
- **THEN** the system SHALL return without processing the command
- **AND** no response SHALL be sent to the user
