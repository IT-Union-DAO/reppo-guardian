## ADDED Requirements
### Requirement: Shadow Copy Creation
The system SHALL create shadow copies for SCAM and UNSURE messages, storing them privately for moderator review.

#### Scenario: Shadow copy creation
- **WHEN** message verdict is SCAM or UNSURE
- **THEN** the system SHALL create shadow copy with all required fields
- **AND** include OriginalUser, OriginalMessageId, OriginalChannel, Text, Attachments
- **AND** include LLM Verdict and ISO8601 timestamp
- **AND** post to moderator-only channel

#### Scenario: Shadow copy formatting
- **WHEN** formatting shadow copy
- **THEN** the system SHALL use YAML structure as specified in README.md
- **AND** preserve original message content exactly
- **AND** include all attachments and metadata

#### Scenario: Privacy controls
- **WHEN** creating shadow copies
- **THEN** the system SHALL ensure copies are only visible to moderators
- **AND** use private Discord channels or permissions
- **AND** prevent access by regular users

### Requirement: Shadow Delete Implementation
The system SHALL implement shadow delete functionality that removes messages from public view while preserving shadow copies.

#### Scenario: Public message removal
- **WHEN** performing shadow delete
- **THEN** the system SHALL immediately delete the message from public channel
- **AND** log actionTaken as "SHADOW_DELETE"
- **AND** record action timestamp

#### Scenario: Shadow copy preservation
- **WHEN** performing shadow delete
- **THEN** the system SHALL preserve complete message information in shadow copy
- **AND** maintain original formatting and attachments
- **AND** store securely for moderator review

#### Scenario: SAFE message handling
- **WHEN** message verdict is SAFE
- **THEN** the system SHALL NOT create shadow copy
- **AND** NOT delete the message
- **AND** only log the classification result