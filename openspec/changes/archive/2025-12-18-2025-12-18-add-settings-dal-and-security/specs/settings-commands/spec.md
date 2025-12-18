## ADDED Requirements

### Requirement: Administrator Permission Verification
The system SHALL verify that command executors have the `Administrator` permission in the guild before processing `/settings` subcommands. Permission checks SHALL use Kord's permission system and SHALL return an ephemeral error message for unauthorized users.

#### Scenario: Admin user executes settings command
- **WHEN** a user with `Administrator` permission executes `/settings moderator-set @user`
- **THEN** `SettingsCommandHandler` retrieves the user's guild member object
- **AND** checks if `Permission.Administrator` is present in their permissions
- **AND** proceeds to process the subcommand
- **EXPECT** Command executes successfully

#### Scenario: Non-admin user attempts settings command
- **WHEN** a user without `Administrator` permission executes `/settings`
- **THEN** `SettingsCommandHandler` checks their permissions
- **AND** returns an ephemeral error message: "⚠️ This command requires Administrator permission."
- **AND** does NOT process the subcommand
- **AND** logs the unauthorized attempt with user ID and guild ID
- **EXPECT** Command rejected with clear error message

#### Scenario: Permission check in DM context
- **WHEN** a user attempts to execute `/settings` in a DM (no guild context)
- **THEN** the handler detects missing guild ID
- **AND** returns an ephemeral error: "❌ This command can only be used in a server."
- **EXPECT** Graceful handling of invalid context

---

### Requirement: Help Command Settings Display
The system SHALL update the `/help` command to retrieve and display the configured AI model and masked API key from the database using `SettingsRepository`. Default values SHALL be shown if settings are not configured.

#### Scenario: Display configured AI model
- **WHEN** a user executes `/help` in a guild with configured AI model
- **THEN** `HelpCommandHandler` retrieves the AI model setting via `SettingsRepository`
- **AND** displays it in the help message: "**AI Model:** xiaomi/mimo-v2-flash:free"
- **EXPECT** Accurate display of configured model

#### Scenario: Display default AI model
- **WHEN** a user executes `/help` in a guild without configured AI model
- **THEN** `HelpCommandHandler` uses the default value `xiaomi/mimo-v2-flash:free`
- **AND** displays: "**AI Model:** xiaomi/mimo-v2-flash:free (default)"
- **EXPECT** Clear indication of default value

#### Scenario: Display masked API key
- **WHEN** a user executes `/help` in a guild with configured API key
- **THEN** `HelpCommandHandler` retrieves the encrypted API key via `SettingsRepository`
- **AND** repository automatically decrypts the key
- **AND** handler masks the key showing first 3 characters: "**API Key:** sk_***************************"
- **EXPECT** Secure display without exposing full key

#### Scenario: Display missing API key
- **WHEN** a user executes `/help` in a guild without configured API key
- **THEN** handler displays: "**API Key:** (not configured)"
- **EXPECT** Clear indication of missing configuration

#### Scenario: Handle repository errors gracefully
- **WHEN** `SettingsRepository` throws an exception during `/help` execution
- **THEN** handler logs the error
- **AND** displays: "⚠️ Unable to retrieve settings. Using defaults."
- **AND** shows default values for all settings
- **EXPECT** User-friendly error handling without crash

---

## MODIFIED Requirements

### Requirement: SettingsCommandHandler Implementation
The system SHALL provide a `SettingsCommandHandler` class that implements the `SlashCommandHandler` interface. The handler SHALL:
- Be registered as a `@Single` Koin component
- Implement `canHandle()` to match the `/settings` command name
- Implement `handle()` to **verify admin permissions before** routing to appropriate subcommand logic
- Support asynchronous processing via coroutines
- Log all configuration changes for audit trail
- **Reject non-admin users with ephemeral error messages**

#### Scenario: Subcommand routing with admin check
- **WHEN** `/settings moderator set @user` is received
- **THEN** the handler **first verifies the user has Administrator permission**
- **AND** if authorized, extracts the subcommand name and parameters
- **AND** routes to the appropriate subcommand processor
- **AND** invokes the processor with extracted parameters
- **EXPECT** Permission check occurs before any business logic

#### Scenario: Parameter extraction from Discord interaction
- **WHEN** a user provides parameters in the slash command
- **THEN** the handler **first verifies admin permission**
- **AND** if authorized, extracts options from `event.interaction.command.options`
- **AND** parses the Discord mention (if present) to extract user ID
- **AND** validates that all required parameters are present
- **AND** passes validated parameters to subcommand logic
- **EXPECT** Validation only occurs after permission check

#### Scenario: Audit logging of settings changes
- **WHEN** a moderator or API key is successfully set
- **THEN** the handler logs the action with: timestamp, changer Discord ID, guild ID, setting name, new value (non-sensitive for keys)
- **AND** the log entry is stored for audit purposes
- **EXPECT** Comprehensive audit trail for security compliance
