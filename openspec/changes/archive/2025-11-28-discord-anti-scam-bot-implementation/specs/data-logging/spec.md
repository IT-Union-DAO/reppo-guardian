## ADDED Requirements
### Requirement: JSONL Logging System
The system SHALL log all message processing activities in JSON Lines format with SpamLogEntry schema.

#### Scenario: Log entry creation
- **WHEN** any message is processed
- **THEN** the system SHALL create SpamLogEntry with all required fields
- **AND** include messageId, channelId, userHash, timestamp, text, attachments
- **AND** include llmPrompt, llmRawResponse, llmVerdict, actionTaken
- **AND** include actionTimestamp, modelName, latencyMs

#### Scenario: File naming and rotation
- **WHEN** creating log files
- **THEN** the system SHALL use format dataset/logs-YYYY-MM-DD.jsonl
- **AND** rotate files daily at midnight
- **AND** maintain proper file permissions

#### Scenario: Non-blocking logging
- **WHEN** writing log entries
- **THEN** the system SHALL use non-blocking operations
- **AND** not block message processing
- **AND** handle logging failures gracefully

### Requirement: Privacy and Data Protection
The system SHALL protect user privacy through SHA256 hashing and secure data handling.

#### Scenario: User ID hashing
- **WHEN** processing user information
- **THEN** the system SHALL store SHA256(discord_user_id) as userHash
- **AND** NEVER store raw Discord user IDs
- **AND** use consistent hashing algorithm

#### Scenario: Human annotation logging
- **WHEN** moderator verifies message
- **THEN** the system SHALL update log entry with humanVerdict
- **AND** optionally add humanComment
- **AND** include moderatorPublicKey and moderatorDiscordId
- **AND** record moderationTimestamp

#### Scenario: Error handling
- **WHEN** logging operations fail
- **THEN** the system SHALL NOT crash the bot
- **AND** log error to alternative location
- **AND** continue message processing
- **AND** implement retry mechanisms

### Requirement: RLHF Dataset Generation
The system SHALL generate high-quality JSONL dataset suitable for RLHF training.

#### Scenario: Dataset structure
- **WHEN** creating training data
- **THEN** the system SHALL maintain complete SpamLogEntry schema
- **AND** include both LLM and human annotations
- **AND** preserve temporal ordering of events

#### Scenario: Data quality
- **WHEN** generating dataset
- **THEN** the system SHALL ensure all timestamps are ISO8601
- **AND** validate JSON structure for each line
- **AND** maintain consistent field formats