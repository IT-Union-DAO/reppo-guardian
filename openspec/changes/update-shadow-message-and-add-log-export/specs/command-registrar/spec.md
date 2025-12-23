## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: Log Export Command Registration
The system SHALL register the "Export Scam Logs" command with Discord. The registration MUST:
- Register the command as a chat input command (slash command)
- Set appropriate permissions (administrator only)
- Include descriptive help text
- Be available in guild contexts only

#### Scenario: Command registration at startup
- **WHEN** the bot starts up
- **THEN** the command registrar SHALL register the "Export Scam Logs" command
- **AND** the command SHALL be available to users with administrator permissions
- **AND** the command SHALL include appropriate help text

#### Scenario: Command execution
- **WHEN** an administrator uses the "/export-scam-logs" command
- **THEN** Discord SHALL route the command to the appropriate handler
- **AND** the system SHALL process the export request