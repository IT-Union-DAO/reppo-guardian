## MODIFIED Requirements

### Requirement: Shadow Copy Message Updates
The system SHALL update shadow copied message embeds when moderators annotate them with human verdicts. The update MUST include:
- Adding a "Human Feedback" field showing the moderator's verdict (SAFE/SCAM)
- Adding a delete button for quick removal of the shadow copy

#### Scenario: Moderator marks message as SAFE
- **WHEN** a moderator uses the "Mark Message" command and selects "Mark as SAFE"
- **THEN** the system SHALL update the shadow copied message embed
- **AND** add a "Human Feedback: SAFE" field to the embed
- **AND** add a delete button to the message

#### Scenario: Moderator marks message as SCAM
- **WHEN** a moderator uses the "Mark Message" command and selects "Mark as SCAM"
- **THEN** the system SHALL update the shadow copied message embed
- **AND** add a "Human Feedback: SCAM" field to the embed
- **AND** add a delete button to the message

#### Scenario: Message update fails due to Discord API issues
- **WHEN** the system attempts to update a shadow copied message but the Discord API returns an error
- **THEN** the system SHALL log the error
- **AND** the human annotation SHALL still be recorded in the database
- **AND** the system SHALL continue operating normally