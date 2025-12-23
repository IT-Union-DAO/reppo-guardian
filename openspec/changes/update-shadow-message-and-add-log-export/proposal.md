## Why
The current system allows moderators to annotate shadow copied messages with human verdicts (SAFE/SCAM), but the original shadow copied messages are not updated to reflect these annotations. Additionally, there's no mechanism for exporting scam logs for analysis or sharing with other systems.

## What Changes
- Add functionality to update shadow copied message embeds when moderators annotate messages with human verdicts
- Add a new chat command that exports all scam logs for a guild to a JSON file and sends it to the Discord chat
- Extend the existing message command handler chain to support the new export command

## Impact
- Affected specs: message-command-handler, shadow-copy-integration, command-registrar
- Affected code: ShadowCopyHandler, ButtonInteractionHandler, ScamLogRepository, and related command handlers
- New components: LogExportCommandHandler for handling the export command