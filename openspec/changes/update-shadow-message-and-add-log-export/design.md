## Context
This change introduces two new features to enhance the moderation workflow:
1. Real-time updates to shadow copied messages when moderators annotate them with human verdicts
2. A new command to export all scam logs for a guild as a JSON file

## Goals / Non-Goals

### Goals
- Improve moderator workflow by providing immediate visual feedback when messages are annotated
- Enable easy export of scam detection data for analysis and reporting
- Maintain consistency with existing architectural patterns

### Non-Goals
- Changing the core scam detection logic
- Modifying the database schema
- Adding new scam verdict types

## Decisions

### Decision: Update Shadow Messages In-Place
Instead of creating new messages when human verdicts are added, we'll update the existing shadow copied messages. This approach:
- Keeps the moderation channel organized
- Maintains a single source of truth for each detected message
- Reduces clutter in the moderation channel

### Decision: Add Delete Button After Annotation
After a moderator annotates a message, we'll add a delete button to allow quick removal of the shadow copy. This provides a convenient way to clean up the moderation channel.

### Decision: JSON Export Command
We'll implement a chat command that exports scam logs as a JSON file. This approach:
- Leverages existing command infrastructure
- Provides a familiar interface for moderators
- Allows easy sharing of data with other systems

## Risks / Trade-offs

### Risk: Rate Limiting on Message Updates
Updating messages in Discord is subject to rate limits. If moderators annotate many messages quickly, we might hit these limits.

**Mitigation**: Implement proper error handling and retry logic for message updates.

### Risk: Large JSON Exports
Exporting all scam logs for a large guild could result in very large JSON files that exceed Discord's file size limits.

**Mitigation**: Implement pagination or size limits for exports, or split large exports into multiple files.

## Migration Plan
This change is additive and doesn't require migration of existing data or systems. The new features will be available immediately after deployment.

## Open Questions
1. Should we limit the number of scam logs that can be exported at once?
2. Should we add filtering options to the export command (e.g., by date range, verdict type)?