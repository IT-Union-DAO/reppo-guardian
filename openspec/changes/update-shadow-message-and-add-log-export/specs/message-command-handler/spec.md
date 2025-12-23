## ADDED Requirements

### Requirement: RLHF Dataset Export Command Handler
The system SHALL provide a command handler for exporting scam logs as a reinforcement learning dataset. The handler MUST:
- Respond to the "Export RLHF Dataset" command
- Export annotated scam logs as a JSONL file suitable for reinforcement learning
- Include fields: used, llmModel, message content, moderator public key, human verdict
- Send the JSONL file to the Discord chat
- Only be accessible to users with administrator permissions

#### Scenario: Administrator exports RLHF dataset
- **GIVEN** a user with administrator permissions in a guild
- **AND** the guild has scam logs with human annotations
- **WHEN** they use the "Export RLHF Dataset" command
- **THEN** the system SHALL generate a JSONL file containing annotated scam logs
- **AND** each line SHALL contain a JSON object with fields: used, llmModel, message content, moderator public key, human verdict
- **AND** send the JSONL file as an attachment in the chat
- **AND** include metadata about the export (timestamp, guild ID, record count)

#### Scenario: Non-administrator attempts to export RLHF dataset
- **GIVEN** a user without administrator permissions
- **WHEN** they attempt to use the "Export RLHF Dataset" command
- **THEN** the system SHALL reject the command
- **AND** inform the user they lack required permissions

#### Scenario: Export command used in DM context
- **GIVEN** a user attempting to use the command in a DM context
- **WHEN** they use the "Export RLHF Dataset" command
- **THEN** the system SHALL reject the command
- **AND** inform the user the command can only be used in guilds

#### Scenario: Export with no annotated records
- **GIVEN** a guild with scam logs but no human annotations
- **WHEN** an administrator uses the "Export RLHF Dataset" command
- **THEN** the system SHALL inform the user that no annotated records are available
- **AND** suggest marking more messages before export

## MODIFIED Requirements

### Requirement: Mark Message command handler implementation
The system SHALL update the Mark Message command handler to trigger shadow message updates after human annotation. The handler MUST:
- Process SAFE/SCAM selections from moderators
- Update the corresponding scam log entry with human annotations
- Update the shadow copied message embed with human feedback
- Add a delete button to the shadow copied message

#### Scenario: Moderator marks shadow copied message as SAFE and message is updated
- **GIVEN** a shadow copied message in the moderation channel that was automatically classified as SCAM or UNSURE by the bot
- **AND** a corresponding entry exists in the scam_log table
- **WHEN** a moderator right-clicks the shadow copied message and selects "Mark Message"
- **AND** selects "Mark as SAFE"
- **THEN** the system SHALL update the existing scam_log record for this message
- **AND** set human_verdict to "SAFE"
- **AND** record the moderator's Discord ID
- **AND** record the current timestamp
- **AND** preserve all existing bot classification data (llm_verdict, llm_prompt, etc.)
- **AND** update the shadow copied message embed to show "Human Feedback: SAFE"
- **AND** add a delete button to the message

#### Scenario: Moderator marks shadow copied message as SCAM and message is updated
- **GIVEN** a shadow copied message in the moderation channel that was automatically classified as SCAM or UNSURE by the bot
- **AND** a corresponding entry exists in the scam_log table
- **WHEN** a moderator right-clicks the shadow copied message and selects "Mark Message"
- **AND** selects "Mark as SCAM"
- **THEN** the system SHALL update the existing scam_log record for this message
- **AND** set human_verdict to "SCAM"
- **AND** record the moderator's Discord ID
- **AND** record the current timestamp
- **AND** preserve all existing bot classification data (llm_verdict, llm_prompt, etc.)
- **AND** update the shadow copied message embed to show "Human Feedback: SCAM"
- **AND** add a delete button to the message