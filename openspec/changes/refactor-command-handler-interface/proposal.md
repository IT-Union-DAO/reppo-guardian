## Why
The current implementation has separate interfaces for SlashCommandHandler and MessageCommandHandler with duplicated functionality. There's no centralized permission checking mechanism for command handlers, leading to inconsistent permission validation across different handlers. Additionally, there's no MessageCommandChain implementation similar to SlashCommandChain. Some redundant command handlers have been removed to eliminate duplication.

## What Changes
- Extract a common CommandHandler interface from SlashCommandHandler and MessageCommandHandler
- Add a hasPermission(event) method to the common interface that must be implemented by all handlers
- Create MessageCommandChain similar to SlashCommandChain to handle message command processing
- Integrate PermissionEvaluator into both command chains to check permissions before processing
- Modify command processing to return early if a handler's hasPermission check fails
- Ensure all command handlers are available only to users and moderators (using PermissionEvaluator)
- Remove redundant command handlers (LogExportCommandHandler and MarkMessageCommandHandler)

## Impact
- Affected specs: command-handler-interface, message-command-handler, settings-commands (slash command chain), permission-evaluator
- Affected code: All command handler implementations, command chains, and processing strategies
- Breaking changes: Command handler interface signatures will change