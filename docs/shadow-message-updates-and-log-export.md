# New Features: Shadow Message Updates and Log Export

This document describes two new features added to the Reppo Guardian bot:

1. Real-time updates to shadow copied messages when moderators annotate them with human verdicts
2. Commands to export scam logs for analysis and RLHF dataset creation

## Shadow Message Updates

When a moderator annotates a shadow copied message using the "Mark Message" command (right-click context menu), the original shadow message is now updated to reflect the human verdict.

### How It Works

1. When the bot detects a potential scam, it creates a shadow copy in the configured shadow channel with SAFE/SCAM buttons
2. A moderator can right-click the shadow message and select "Mark Message" to open the annotation interface
3. After the moderator selects SAFE or SCAM, the bot updates the original shadow message embed to show the human verdict
4. A delete button is also added to the message for quick cleanup

### Technical Implementation

- The `ButtonInteractionHandler` now updates both the database and the original Discord message
- The `ShadowCopyHandler` adds interactive buttons to new shadow messages

## Log Export Commands

Two new slash commands have been added for exporting scam logs:

### /rlhf-export

Exports annotated scam logs as JSONL format for RLHF (Reinforcement Learning from Human Feedback) dataset creation.

**Permission**: Moderator or Administrator
**Output**: JSONL file containing entries with human verdicts

### /log-export

Exports all scam logs as JSON format for general analysis and reporting.

**Permission**: Moderator or Administrator
**Output**: JSON file containing all scam log entries

### Technical Implementation

- New methods added to `ScamLogRepository` to support the export functionality
- Two new command handlers: `RlhfExportCommandHandler` and `LogExportCommandHandler`
- Commands are registered in `CommandRegistrar` with appropriate permissions