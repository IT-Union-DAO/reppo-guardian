## ADDED Requirements
### Requirement: Discord Bot Connection and Event Handling
The system SHALL implement a Discord bot using Kord library that connects to Discord Gateway and handles MessageCreateEvent.

#### Scenario: Bot startup and connection
- **WHEN** the application starts
- **THEN** the bot SHALL connect to Discord Gateway using configured token
- **AND** register MessageCreateEvent handler
- **AND** log successful connection status

#### Scenario: Message event reception
- **WHEN** a MessageCreateEvent is received
- **THEN** the bot SHALL extract message content, author, channel, and attachments
- **AND** pass message to classification system
- **AND** handle any Discord API errors gracefully

#### Scenario: Bot shutdown
- **WHEN** the application stops
- **THEN** the bot SHALL gracefully disconnect from Discord Gateway
- **AND** complete any pending message processing
- **AND** log shutdown status

### Requirement: Discord API Integration
The system SHALL use Kord library for all Discord API interactions following rate limits and terms of service.

#### Scenario: Message deletion
- **WHEN** a message needs to be deleted (SCAM/UNSURE verdict)
- **THEN** the bot SHALL delete the message from public channel
- **AND** handle rate limits appropriately
- **AND** log deletion action with timestamp

#### Scenario: Shadow copy posting
- **WHEN** creating a shadow copy
- **THEN** the bot SHALL post formatted shadow copy to moderator-only channel
- **AND** include all required fields (original user, message, verdict, etc.)
- **AND** ensure shadow copy is not visible to regular users

#### Scenario: Error handling
- **WHEN** Discord API errors occur
- **THEN** the bot SHALL log error details
- **AND** continue processing other messages
- **AND** implement retry logic for transient failures