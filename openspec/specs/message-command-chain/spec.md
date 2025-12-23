# message-command-chain Specification

## Purpose
The Message Command Chain capability implements the chain of responsibility pattern for processing Discord message commands (context menu commands). It routes incoming message commands to appropriate handlers with built-in permission checking before command execution.

## Requirements

### Requirement: Message Command Chain Component
The system SHALL provide a `MessageCommandChain` component that routes message command events to appropriate handlers using the chain of responsibility pattern. The chain SHALL:
- Be implemented as a `@Single` Koin component
- Accept a list of `MessageCommandHandler` instances via constructor injection
- Process message command events by finding the first handler that can handle the event
- Check permissions before delegating to handlers
- Return early if no handler can process the event

#### Scenario: System routes message commands through chain
- **WHEN** a message command interaction event is received
- **THEN** the system SHALL route it through the MessageCommandChain
- **AND** each handler SHALL decide if it can process the event
- **AND** the chain SHALL check permissions before calling the handler
- **AND** the first matching handler SHALL process the event
- **AND** if no handler matches, the system SHALL send an "unknown command" response

#### Scenario: System checks permissions before processing
- **WHEN** a message command handler is found that can handle an event
- **THEN** the system SHALL call the handler's `hasPermission(event)` method
- **AND** if it returns false, the system SHALL return without processing the command
- **AND** if it returns true, the system SHALL call the handler's `handle(event)` method

---