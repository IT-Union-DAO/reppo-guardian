# Discord Event Handler Specification

## MODIFIED Requirements

### Requirement: Message command event handling
The system MUST listen for and process Discord message command interaction events in addition to slash command events.

#### Scenario: System receives message command interaction event
Given a user right-clicks a message and selects a message command
When Discord sends the GuildMessageCommandInteractionCreateEvent
Then the system MUST route the event to the message command handler chain
And process the command according to its implementation

#### Scenario: Event handler integrates with existing system
Given the Discord client is running
When a message command event is received
Then the event handler MUST integrate with the existing Kord event system
And follow the same patterns as other event handlers
And support the chain of responsibility pattern for message command handlers