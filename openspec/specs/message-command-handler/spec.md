# message-command-handler Specification

## Purpose
The Message Command Handler capability enables processing of Discord message context menu commands (right-click commands on messages). This allows users to interact with messages directly through context menu options, extending the bot's functionality beyond traditional slash commands.

## Requirements

### Requirement: Message Command Handler Interface
The system SHALL provide a `MessageCommandHandler` interface that defines the contract for processing Discord message commands. Handlers SHALL implement the chain of responsibility pattern similar to slash command handlers.

#### Scenario: Handler interface implementation
- **WHEN** a new message command handler is created
- **THEN** it MUST implement the `MessageCommandHandler` interface
- **AND** provide implementations for `canHandle(event)` and `handle(event)` methods
- **AND** be registered with the message command handler chain

#### Scenario: Handler chain processing
- **WHEN** a message command interaction event is received
- **THEN** the system MUST route it through the message command handler chain
- **AND** each handler MUST decide if it can process the event
- **AND** the first matching handler MUST process the event
- **AND** if no handler matches, the system MUST send an "unknown command" response

---

### Requirement: Mark Message command handler implementation
The system SHALL implement a specific handler for the "Mark Message" command that allows moderators to annotate shadow copied messages by updating existing scam log entries.

#### Scenario: Moderator marks shadow copied message as SAFE
- **GIVEN** a shadow copied message in the moderation channel that was automatically classified as SCAM or UNSURE by the bot
- **AND** a corresponding entry exists in the scam_log table
- **WHEN** a moderator right-clicks the shadow copied message and selects "Mark Message"
- **AND** selects "Mark as SAFE"
- **THEN** the system SHALL update the existing scam_log record for this message
- **AND** set human_verdict to "SAFE"
- **AND** record the moderator's Discord ID
- **AND** record the current timestamp
- **AND** preserve all existing bot classification data (llm_verdict, llm_prompt, etc.)

#### Scenario: Moderator marks shadow copied message as SCAM
- **GIVEN** a shadow copied message in the moderation channel that was automatically classified as SCAM or UNSURE by the bot
- **AND** a corresponding entry exists in the scam_log table
- **WHEN** a moderator right-clicks the shadow copied message and selects "Mark Message"
- **AND** selects "Mark as SCAM"
- **THEN** the system SHALL update the existing scam_log record for this message
- **AND** set human_verdict to "SCAM"
- **AND** record the moderator's Discord ID
- **AND** record the current timestamp
- **AND** preserve all existing bot classification data (llm_verdict, llm_prompt, etc.)

#### Scenario: Non-moderator attempts to use Mark Message command
- **GIVEN** a user without moderator permissions
- **WHEN** they right-click a shadow copied message and select "Mark Message"
- **THEN** the system SHALL reject the command
- **AND** inform the user they lack required permissions

#### Scenario: Mark Message command used on non-shadow message
- **GIVEN** a message that is not a shadow copied message (no corresponding entry in scam_log table)
- **WHEN** a user right-clicks and selects "Mark Message"
- **THEN** the system SHALL reject the command
- **AND** inform the user the command can only be used on shadow copied messages that have scam log entries