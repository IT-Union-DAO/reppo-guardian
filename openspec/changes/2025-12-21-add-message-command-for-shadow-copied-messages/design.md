# Message Command for Shadow Copied Messages - Design

## Overview

This document outlines the architectural design for implementing message commands that allow moderators to annotate
shadow copied messages with human verdicts (SAFE/SCAM). This feature enables human review and correction of the bot's
automatic classifications.

## Workflow Context

The existing system workflow:

1. Bot evaluates incoming messages using LLM classification
2. Messages classified as SCAM or UNSURE are shadow copied to moderation channel
3. SCAM messages are also deleted from their original location
4. Each shadow copy has a corresponding entry in the scam_log table
5. This change adds human annotation capability to these existing log entries

## System Architecture

### Component Overview

1. **Message Command Registrar** - Registers the "Mark Message" command with Discord
2. **Discord Event Handler** - Listens for message command interactions
3. **Message Command Handler** - Processes the command and updates existing scam log entries
4. **ScamLog Repository** - Updates human annotation fields in existing scam_log records

### Data Flow

```
1. Bot detects and classifies message as SCAM/UNSURE
         ↓
2. Bot creates shadow copy in moderation channel
         ↓
3. Bot inserts scam_log entry with llm_verdict
         ↓
4. Moderator right-clicks shadow copied message
         ↓
5. Selects "Mark Message" from context menu
         ↓
6. Discord sends MessageCommandInteractionCreateEvent
         ↓
7. Event handler routes to MarkMessageCommandHandler
         ↓
8. Handler validates user permissions and message context
         ↓
9. Presents options (SAFE/SCAM) to moderator
         ↓
10. Moderator selects option
         ↓
11. Handler updates existing scam_log record with human verdict
         ↓
12. System logs moderation action
```

## Technical Implementation

### Message Command Registration

- Register a guild-scoped message command named "Mark Message"
- Restrict to users with ModerateMembers permission or Administrator
- Command will only be visible on messages in the shadow channel

### Event Handling

- Listen for `GuildMessageCommandInteractionCreateEvent`
- Filter events where command name is "Mark Message"
- Verify the user has appropriate permissions
- Verify the message corresponds to an existing entry in scam_log table

### User Interaction Flow

1. **Command Invocation**: User right-clicks a shadow copied message and selects "Mark Message"
2. **Validation**: System verifies user is moderator/administrator and message has scam log entry
3. **Response**: Present buttons for "Mark as SAFE" and "Mark as SCAM"
4. **Selection**: User clicks one of the buttons
5. **Database Update**: Update existing scam_log record with human verdict and moderator info
6. **Confirmation**: Send ephemeral confirmation to moderator

### Database Integration

The existing scam_log table already has the necessary fields for human annotation:

- `human_verdict` (SAFE/SCAM) - will be updated with moderator's verdict
- `moderator_discord_id` - will be updated with moderator's Discord ID
- `moderation_timestamp` - will be updated with current timestamp
- `human_comment` (optional) - for future expansion

All existing bot classification data is preserved:

- `llm_verdict` - original bot classification
- `llm_prompt` - prompt used for classification
- `llm_raw_response` - full LLM response
- etc.

## Security Considerations

1. **Permission Validation**: Only moderators/administrators can use the command
2. **Message Validation**: Command only works on messages with existing scam_log entries
3. **Audit Trail**: All human annotations are logged with moderator ID and timestamp
4. **Rate Limiting**: Discord's built-in rate limiting applies to interactions

## Error Handling

1. **Permission Denied**: Inform user they lack required permissions
2. **Invalid Message**: Handle cases where message has no corresponding scam_log entry
3. **Database Errors**: Log errors and inform user of failure
4. **Network Issues**: Gracefully handle Discord API errors

## Related Specifications

This change builds upon and extends the following existing specifications:

- `command-registrar/spec.md` - For registering message commands
- `discord-event-handler/spec.md` - For handling interaction events