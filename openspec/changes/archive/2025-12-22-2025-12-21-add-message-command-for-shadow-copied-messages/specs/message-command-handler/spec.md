# Message Command Handler Specification

## ADDED Requirements

### Requirement: Mark Message command handler implementation
The system MUST implement a specific handler for the "Mark Message" command that allows moderators to annotate shadow copied messages by updating existing scam log entries.

#### Scenario: Moderator marks shadow copied message as SAFE
Given a shadow copied message in the moderation channel that was automatically classified as SCAM or UNSURE by the bot
And a corresponding entry exists in the scam_log table
When a moderator right-clicks the shadow copied message and selects "Mark Message"
And selects "Mark as SAFE"
Then the system MUST update the existing scam_log record for this message
And set human_verdict to "SAFE"
And record the moderator's Discord ID
And record the current timestamp
And preserve all existing bot classification data (llm_verdict, llm_prompt, etc.)

#### Scenario: Moderator marks shadow copied message as SCAM
Given a shadow copied message in the moderation channel that was automatically classified as SCAM or UNSURE by the bot
And a corresponding entry exists in the scam_log table
When a moderator right-clicks the shadow copied message and selects "Mark Message"
And selects "Mark as SCAM"
Then the system MUST update the existing scam_log record for this message
And set human_verdict to "SCAM"
And record the moderator's Discord ID
And record the current timestamp
And preserve all existing bot classification data (llm_verdict, llm_prompt, etc.)

#### Scenario: Non-moderator attempts to use Mark Message command
Given a user without moderator permissions
When they right-click a shadow copied message and select "Mark Message"
Then the system MUST reject the command
And inform the user they lack required permissions

#### Scenario: Mark Message command used on non-shadow message
Given a message that is not a shadow copied message (no corresponding entry in scam_log table)
When a user right-clicks and selects "Mark Message"
Then the system MUST reject the command
And inform the user the command can only be used on shadow copied messages that have scam log entries