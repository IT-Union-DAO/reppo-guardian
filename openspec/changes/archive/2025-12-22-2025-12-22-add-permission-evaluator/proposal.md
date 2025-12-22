# Add Permission Evaluator Component

## Why

Currently, permission checking in the Discord bot is scattered across multiple handlers (ButtonInteractionHandler, MarkMessageCommandHandler, etc.) with duplicated logic. This creates maintenance challenges and inconsistency in how permissions are evaluated. Additionally, there's no unified way to check if a user is registered as a moderator in the database.

The system needs a centralized, extensible permission evaluation component that:
1. Consolidates permission checking logic into a single reusable component
2. Supports checking both Discord permissions (Administrator) and database-stored moderator status
3. Uses a chain of responsibility pattern for extensibility
4. Includes caching to improve performance for frequently accessed permissions
5. Provides a clean API for handlers to check user permissions

## What Changes

This change introduces a new PermissionEvaluator component that:
- Evaluates user permissions using a chain of responsibility pattern
- Checks both Discord permissions (Administrator) and database-stored moderator status
- Caches permission evaluation results to improve performance
- Provides convenience methods like isAdmin() and isModerator() on the evaluation context
- Is configurable with a default cache TTL of 5 minutes

The change affects:
- Discord command handlers that need to check user permissions
- Database access patterns for moderator verification
- Caching strategy for permission data

## Implementation Status

✅ Completed - All components implemented and integrated