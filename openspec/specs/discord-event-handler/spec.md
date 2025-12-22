# discord-event-handler Specification

## Purpose
The discord-event-handler specification defines how the Reppo Guardian bot processes Discord events using a strategy pattern approach. This includes handling slash commands, message commands, button interactions, and other Discord events through dedicated ProcessingStrategy implementations that encapsulate event-specific logic.

## MODIFIED Requirements

### Requirement: Discord Event Processor with Strategy Pattern
The system SHALL provide a `@Single` Koin-managed Discord event processor component that initializes and manages the Kord Discord client lifecycle during application startup. The processor MUST establish connection to Discord and maintain event listeners throughout the application runtime. Event handling SHALL be delegated to ProcessingStrategy implementations.

#### Scenario: Application startup with Discord connection
- **WHEN** the application starts
- **THEN** the Discord event processor is instantiated as a singleton
- **AND** a Kord client is created and authenticated using the configured Discord bot token
- **AND** event listeners are registered for Discord events
- **AND** ProcessingStrategy implementations are injected for each event type

#### Scenario: Graceful shutdown
- **WHEN** the application shuts down
- **THEN** the Discord client connection is properly closed
- **AND** all registered event listeners are cleaned up

---

### Requirement: Processing Strategy Interface
The system SHALL define a ProcessingStrategy interface that encapsulates event handling logic. Each strategy SHALL:
- Implement canHandle method to determine if it can process an event
- Implement process method to handle the event asynchronously
- Support all Discord event types (slash commands, message commands, button interactions, etc.)

#### Scenario: Strategy pattern implementation
- **WHEN** a Discord event is received
- **THEN** the appropriate ProcessingStrategy is selected based on event type
- **AND** the strategy's canHandle method is called to verify compatibility
- **AND** the strategy's process method is called to handle the event

#### Scenario: Extensible strategy pattern
- **WHEN** new Discord event types are added
- **THEN** new ProcessingStrategy implementations can be created
- **AND** registered with the DiscordClient without modifying existing code

---

### Requirement: Message Command Handler Chain
The system SHALL implement a chain of responsibility pattern for processing Discord message commands. Each handler in the chain SHALL:
- Receive a message command event
- Decide whether to handle it (based on command name/type)
- Either process it and terminate the chain, or pass it to the next handler
- Support asynchronous processing via Kotlin coroutines

The chain SHALL be extensible, allowing new handlers to be registered without modifying existing code.

#### Scenario: Command routing through chain
- **WHEN** a message command is received from Discord
- **THEN** the command event is passed to the first handler in the chain
- **AND** handlers are invoked in sequence until one handles the command
- **AND** the command response is sent to Discord

#### Scenario: Unknown command handling
- **WHEN** a message command is received that no handler recognizes
- **THEN** all handlers in the chain are consulted
- **AND** if no handler handles it, a default response is sent

---

### Requirement: Button Interaction Handler
The system SHALL process Discord button interaction events. The handler SHALL:
- Receive button interaction events
- Validate user permissions for moderator actions
- Process SAFE/SCAM button clicks for message moderation
- Update scam logs with human annotations
- Send confirmation responses to moderators

#### Scenario: Button interaction processing
- **WHEN** a moderator clicks a SAFE/SCAM button
- **THEN** the button interaction handler processes the event
- **AND** validates the moderator's permissions
- **AND** updates the scam log with human annotations
- **AND** sends a confirmation response to the moderator

#### Scenario: Permission validation
- **WHEN** a non-moderator attempts to click a moderation button
- **THEN** the handler validates permissions
- **AND** rejects the interaction with an appropriate error message

---

### Requirement: Asynchronous Event Processing with Strategies
The system SHALL process Discord events asynchronously using Kotlin coroutines. ProcessingStrategy implementations MUST:
- Be non-blocking
- Support suspension functions for Discord API calls
- Not block the main Discord event listener thread
- Delegate logging and execution to the strategy implementation

#### Scenario: Non-blocking event processing
- **WHEN** a Discord event is received
- **THEN** the appropriate ProcessingStrategy processes it asynchronously via coroutines
- **AND** the event listener thread is not blocked
- **AND** multiple events can be processed concurrently
- **AND** logging is handled by the strategy implementation

---

### Requirement: Message command event handling implementation
The system SHALL listen for and process Discord message command interaction events. The implementation SHALL:
- Route message command events to the MessageCommandProcessingStrategy
- Implement the previously missing message command chain processing
- Integrate with existing MessageCommandHandler chain

#### Scenario: System receives message command interaction event
- **WHEN** a user right-clicks a message and selects a message command
- **THEN** Discord sends the MessageCommandInteractionCreateEvent
- **AND** the MessageCommandProcessingStrategy SHALL process the event
- **AND** route it to the appropriate handler in the message command chain

#### Scenario: Message command implementation
- **WHEN** the Discord client is running
- **AND** a message command event is received
- **THEN** the event SHALL be processed by the MessageCommandProcessingStrategy
- **AND** follow the same patterns as other event handlers
- **AND** support the chain of responsibility pattern for message command handlers

---

### Requirement: Button interaction event handling implementation
The system SHALL listen for and process Discord button interaction events. The implementation SHALL:
- Route button interaction events to the ButtonInteractionProcessingStrategy
- Implement the previously missing button interaction processing
- Integrate with existing ButtonInteractionHandler

#### Scenario: System receives button interaction event
- **WHEN** a user clicks a SAFE/SCAM button in a moderation message
- **THEN** Discord sends the ButtonInteractionCreateEvent
- **AND** the ButtonInteractionProcessingStrategy SHALL process the event
- **AND** route it to the ButtonInteractionHandler for processing

#### Scenario: Button interaction implementation
- **WHEN** the Discord client is running
- **AND** a button interaction event is received
- **THEN** the event SHALL be processed by the ButtonInteractionProcessingStrategy
- **AND** validate user permissions before processing
- **AND** update scam logs with human annotations