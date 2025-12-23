## Context
The current implementation has separate interfaces for SlashCommandHandler and MessageCommandHandler that share common functionality but lack a unified approach to permission checking. This leads to inconsistent permission validation across different handlers and duplicated code.

## Goals / Non-Goals

### Goals
- Extract common interface from SlashCommandHandler and MessageCommandHandler
- Add centralized permission checking mechanism for all command handlers
- Ensure all command handlers are only available to users and moderators
- Maintain backward compatibility where possible
- Follow existing code patterns and conventions

### Non-Goals
- Changing the underlying permission evaluation logic
- Modifying the PermissionEvaluator component itself
- Changing the existing command registration mechanism

## Decisions

### Decision: Common CommandHandler Interface
Create a base CommandHandler interface that both SlashCommandHandler and MessageCommandHandler will extend. This interface will define the common contract including the hasPermission method.

### Decision: Permission Checking in Command Chains
Integrate PermissionEvaluator into both SlashCommandChain and MessageCommandChain to check permissions before delegating to individual handlers. This ensures consistent permission checking across all command types.

### Decision: Handler Implementation Responsibility
Each handler implementation will be responsible for implementing the hasPermission method according to their specific requirements, but they will all use the same PermissionEvaluator component.

## Risks / Trade-offs

### Risk: Breaking Changes
The interface refactoring will introduce breaking changes to existing command handler implementations that will need to be updated.

### Trade-off: Handler Complexity
Adding the hasPermission method to each handler might increase complexity, but it provides fine-grained control over permissions per handler.

## Migration Plan
1. Create the new CommandHandler interface
2. Update existing handlers to implement the new interface
3. Create MessageCommandChain
4. Update command chains to check permissions
5. Test thoroughly to ensure no functionality is broken

## Open Questions
- Should we provide a default implementation for hasPermission in the base interface?
- How should we handle permission checking failures - should we log them or just silently return?