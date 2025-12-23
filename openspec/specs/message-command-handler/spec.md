# message-command-handler Specification

## Purpose
The Message Command Handler capability enables processing of Discord message context menu commands (right-click commands on messages). This allows users to interact with messages directly through context menu options, extending the bot's functionality beyond traditional slash commands.

## Requirements

### Requirement: Message Command Handler Interface
The system SHALL provide a `MessageCommandHandler` interface that defines the contract for processing Discord message commands. Handlers SHALL implement the chain of responsibility pattern similar to slash command handlers. The interface SHALL extend the common `CommandHandler` interface.

#### Scenario: Handler interface implementation
- **WHEN** a new message command handler is created
- **THEN** it MUST implement the `MessageCommandHandler` interface
- **AND** provide implementations for `canHandle(event)` and `handle(event)` methods
- **AND** provide implementation for `hasPermission(event)` method
- **AND** be registered with the message command handler chain

#### Scenario: Handler chain processing
- **WHEN** a message command interaction event is received
- **THEN** the system MUST route it through the message command handler chain
- **AND** each handler MUST decide if it can process the event
- **AND** the chain MUST check permissions before calling the handler
- **AND** the first matching handler MUST process the event
- **AND** if no handler matches, the system MUST send an "unknown command" response

#### Scenario: Handler without permission cannot process command
- **WHEN** a user without proper permissions executes a message command
- **AND** the handler's `hasPermission(event)` method returns false
- **THEN** the system SHALL return without processing the command
- **AND** no response SHALL be sent to the user

---