# Remove Unused Message Command Files

## Change Summary

Remove unused message command processing files that were part of an incomplete feature implementation. These files include `MessageCommandProcessingStrategy.kt` and `MessageCommandChain.kt` which are not referenced anywhere in the codebase and have no corresponding command handlers or registrations.

## Problem Statement

The codebase contains unused files related to message command processing that were likely part of an incomplete feature implementation. These files:
1. Are not referenced anywhere in the codebase
2. Have no corresponding command handlers
3. Are not registered in the CommandRegistrar
4. Add unnecessary complexity to the codebase

## Proposed Solution

Remove the following files:
- `src/main/kotlin/su/dunkan/reppo/discord/strategy/MessageCommandProcessingStrategy.kt`
- `src/main/kotlin/su/dunkan/reppo/discord/command/handlers/MessageCommandChain.kt`

This cleanup will simplify the codebase and remove dead code that serves no purpose.

## Impact Analysis

### Positive Impacts
- Reduced codebase complexity
- Removal of dead code
- Simplified event processing logic
- Easier maintenance

### Negative Impacts
- None - these files are not used anywhere in the codebase

## Implementation Approach

1. Remove the two unused Kotlin files
2. Verify that no other files reference these classes
3. Test that the application still functions correctly after removal

## Dependencies

None - these files are not dependencies for any other components.