# Design for Removing Unused Message Command Files

## Context

During codebase analysis, it was discovered that there are unused files related to message command processing:
- `MessageCommandProcessingStrategy.kt` - A strategy class for handling message command events
- `MessageCommandChain.kt` - A chain of responsibility implementation for message command handlers

These files were likely part of an incomplete feature implementation for Discord message commands (right-click context menu commands on messages). However, they are not currently used in the application as:

1. No message command handlers exist
2. No message commands are registered in the CommandRegistrar
3. No references to these classes exist elsewhere in the codebase

The DiscordClient does attempt to register a listener for message command events, but it gracefully handles the case where no strategy exists by checking for null before registering the listener.

## Decision

Remove these unused files to simplify the codebase and reduce maintenance overhead.

## Architectural Impact

### Before Removal
- Discord event processing includes unused message command strategy
- Codebase contains dead code that adds complexity
- Event handler registration includes unused message command listener (but handles gracefully)

### After Removal
- Cleaner, more maintainable codebase
- Simplified Discord event processing logic
- Reduced code complexity
- No functional changes to existing features
- DiscordClient will simply skip registration of message command listener (expected behavior)

## Implementation Details

The removal will involve deleting two files:
1. `src/main/kotlin/su/dunkan/reppo/discord/strategy/MessageCommandProcessingStrategy.kt`
2. `src/main/kotlin/su/dunkan/reppo/discord/command/handlers/MessageCommandChain.kt`

No other changes are required as these files are not referenced anywhere in the codebase. The DiscordClient will automatically skip registering the message command event listener when the strategy is not found.

## Validation Plan

1. Verify no references exist to these classes in the codebase
2. Delete the files
3. Run all tests to ensure no functionality is broken
4. Verify Discord bot still functions correctly with existing slash commands
5. Verify that the DiscordClient properly registers all other event listeners
6. Confirm that message command event listener is not registered (expected behavior)