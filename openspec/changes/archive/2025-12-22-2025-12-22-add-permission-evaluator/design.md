# Permission Evaluator Design

## Overview

This design introduces a PermissionEvaluator component that centralizes and standardizes permission checking in the Discord bot. The component follows the chain of responsibility pattern to allow extensible permission evaluation while providing caching for performance.

## Architecture

### Core Components

1. **PermissionEvaluator** - Main entry point that orchestrates permission evaluation
2. **MemberPermissionContext** - Context object that holds evaluated permissions and user information
3. **PermissionEvaluationHandler** - Interface for individual permission evaluation handlers
4. **UserPermission** - Enum defining the types of permissions that can be evaluated

### Chain of Responsibility Pattern

The PermissionEvaluator uses a chain of responsibility pattern where each handler in the chain:
1. Checks if it can handle a specific permission type
2. Evaluates that permission and updates the context
3. Passes control to the next handler in the chain

This pattern allows for:
- Extensibility - New permission types can be added by implementing new handlers
- Separation of concerns - Each handler focuses on a specific permission type
- Reusability - Handlers can be composed in different ways for different use cases

### Caching Strategy

The MemberPermissionContext will be cached to avoid repeated database queries and Discord API calls for the same user within a short time period. The cache will use a time-based eviction strategy to ensure permissions are refreshed periodically.

Cache key format: `permission_context_${guildId}_${userId}`
Cache TTL: 5 minutes (configurable)

## Implementation Details

### MemberPermissionContext

The context object will contain:
- User identification (guild ID, user ID)
- Evaluated permissions (administrator, moderator, etc.)
- Convenience methods (isAdmin(), isModerator())
- Timestamp of evaluation for cache invalidation

### PermissionEvaluationHandler Interface

```kotlin
interface PermissionEvaluationHandler {
    fun getHandledPermission(): UserPermission
    suspend fun handleEvaluation(context: MemberPermissionContext): MemberPermissionContext
}
```

### Required Handlers

1. **AdministratorPermissionHandler** - Checks if user has Discord Administrator permission
2. **ModeratorPermissionHandler** - Checks if user is registered as moderator in ManagerTable

### Integration Points

The PermissionEvaluator will be integrated into:
- Command handlers that require permission checking
- Button interaction handlers
- Message command handlers
- Any other components that need to verify user permissions

## Data Flow

1. Handler requests permission evaluation for a member
2. PermissionEvaluator creates or retrieves cached MemberPermissionContext
3. If not cached, PermissionEvaluator creates new context and passes it through handler chain
4. Each handler evaluates its specific permission and updates context
5. Final context is returned to requesting handler
6. Context is cached for future requests

## Performance Considerations

- Caching reduces database queries and Discord API calls
- Chain pattern allows early termination when possible
- Context object minimizes data duplication
- Time-based cache invalidation ensures fresh data