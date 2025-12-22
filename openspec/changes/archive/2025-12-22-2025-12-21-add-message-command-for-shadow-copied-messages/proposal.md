# Add Message Command for Shadow Copied Messages

## Change Summary

This change introduces Discord message commands (right-click context menu commands) for shadow copied messages in the moderation channel. Moderators will be able to right-click on any shadow copied message and select "Mark as SAFE" or "Mark as SCAM" to provide human annotation that gets stored in the scam_log table.

## Problem Statement

Currently, when the bot detects and removes a potential scam message, it creates a shadow copy in a dedicated moderation channel. However, there's no mechanism for human moderators to provide feedback on these shadow copied messages to correct or confirm the bot's classification. This human annotation is valuable for:

1. Improving the bot's accuracy over time
2. Providing audit trails for moderation decisions
3. Correcting false positives/negatives in the system

## Proposed Solution

1. Register a new message command "Mark Message" that appears in the right-click context menu for messages in the shadow channel
2. When invoked, show a modal or follow-up with options to mark as SAFE or SCAM
3. Store the human annotation in the existing scam_log table with moderator information
4. Ensure only moderators/administrators can use this command

## Impact

- **User Experience**: Moderators gain a simple way to provide feedback on bot detections
- **Data Quality**: Human annotations improve training data for future model improvements
- **Audit Trail**: All moderation decisions are logged with timestamps and moderator IDs
- **Backward Compatibility**: No breaking changes; this is an additive feature

## Success Criteria

- Message command appears in context menu for shadow copied messages
- Moderators can successfully mark messages as SAFE or SCAM
- Human annotations are properly stored in the scam_log table
- Only authorized users (moderators/administrators) can use the command
- System logs the human moderation actions for audit purposes