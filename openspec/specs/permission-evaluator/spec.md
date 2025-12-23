# permission-evaluator Specification

## Purpose
TBD - created by archiving change 2025-12-22-add-permission-evaluator. Update Purpose after archive.
## Requirements
### Requirement: Permission Evaluator Component
The system SHALL provide a `PermissionEvaluator` component that evaluates user permissions using a chain of responsibility pattern. The evaluator SHALL:
- Accept a `dev.kord.core.entity.Member` and return a `MemberPermissionContext`
- Use a chain of `PermissionEvaluationHandler` instances to evaluate permissions
- Cache evaluation results to improve performance
- Be implemented as a `@Single` Koin component
- Use a configurable cache TTL (default: 5 minutes)

#### Scenario: System evaluates member permissions
- **WHEN** a handler requests permission evaluation for a Discord member
- **THEN** the PermissionEvaluator SHALL create or retrieve a cached MemberPermissionContext
- **AND** pass the context through the handler chain for evaluation
- **AND** return the fully populated context to the requesting handler

#### Scenario: Permission evaluator integrates with Koin
- **WHEN** the application starts
- **THEN** the PermissionEvaluator SHALL be created as a `@Single` Koin component
- **AND** all PermissionEvaluationHandler instances SHALL be injected
- **AND** the evaluator SHALL be available to all dependent components

---

### Requirement: Member Permission Context
The system SHALL provide a `MemberPermissionContext` data class that holds evaluated permissions for a Discord member. The context SHALL:
- Contain user identification (guild ID, user ID)
- Store evaluated permission statuses
- Provide convenience methods (isAdmin(), isModerator())
- Include timestamp for cache invalidation

#### Scenario: Context stores user identification
- **WHEN** a MemberPermissionContext is created
- **THEN** it SHALL store the guild ID and user ID of the member
- **AND** these values SHALL remain immutable after creation

#### Scenario: Context provides convenience methods
- **WHEN** a handler needs to check if a member is an administrator
- **THEN** it SHALL call the isAdmin() method on the context
- **AND** receive true if the member has administrator permissions
- **AND** receive false otherwise

#### Scenario: Context stores permission evaluation timestamp
- **WHEN** a MemberPermissionContext is created or updated
- **THEN** it SHALL store the timestamp of the evaluation
- **AND** this timestamp SHALL be used for cache invalidation

---

### Requirement: Permission Evaluation Handler Interface
The system SHALL provide a `PermissionEvaluationHandler` interface that defines the contract for evaluating specific permissions. Handlers SHALL:
- Implement a method to identify which permission they handle
- Implement a method to evaluate that permission and update the context
- Be registered with the PermissionEvaluator through Koin dependency injection

#### Scenario: Handler identifies handled permission
- **WHEN** the PermissionEvaluator needs to determine which handlers to use
- **THEN** each handler SHALL return its handled permission type via getHandledPermission()
- **AND** the evaluator SHALL use this to organize the handler chain

#### Scenario: Handler evaluates permission
- **WHEN** a MemberPermissionContext is passed to a handler
- **THEN** the handler SHALL evaluate the specific permission it handles
- **AND** update the context with the evaluation result
- **AND** return the updated context

---

### Requirement: Administrator Permission Handler
The system SHALL provide an `AdministratorPermissionHandler` that evaluates whether a member has Discord Administrator permissions. The handler SHALL:
- Check if the member has `dev.kord.common.entity.Permission.Administrator`
- Update the MemberPermissionContext with administrator status
- Handle Discord API errors gracefully

#### Scenario: Handler evaluates administrator permission
- **WHEN** a MemberPermissionContext is passed to the AdministratorPermissionHandler
- **THEN** the handler SHALL check if the member has Administrator permission
- **AND** set the administrator status in the context
- **AND** return the updated context

#### Scenario: Handler handles Discord API errors
- **WHEN** the Discord API is unavailable or returns an error during permission check
- **THEN** the handler SHALL log the error
- **AND** assume the member does not have administrator permissions
- **AND** continue processing without crashing

---

### Requirement: Moderator Permission Handler
The system SHALL provide a `ModeratorPermissionHandler` that evaluates whether a member is registered as a moderator in the database. The handler SHALL:
- Check the ManagerTable for the member's user ID
- Update the MemberPermissionContext with moderator status
- Handle database errors gracefully

#### Scenario: Handler evaluates moderator status
- **WHEN** a MemberPermissionContext is passed to the ModeratorPermissionHandler
- **THEN** the handler SHALL check if the member's user ID exists in the ManagerTable
- **AND** set the moderator status in the context
- **AND** return the updated context

#### Scenario: Handler handles database errors
- **WHEN** the database is unavailable or returns an error during moderator check
- **THEN** the handler SHALL log the error
- **AND** assume the member is not a registered moderator
- **AND** continue processing without crashing

---

### Requirement: Permission Evaluation Caching
The system SHALL cache MemberPermissionContext objects to improve performance for frequently accessed permissions. The caching SHALL:
- Use a time-based eviction strategy
- Store contexts with a key based on guild ID and user ID
- Automatically invalidate stale entries
- Use a configurable time-to-live (default: 5 minutes)

#### Scenario: System caches permission context
- **WHEN** a MemberPermissionContext is created for a member
- **THEN** the system SHALL store it in the cache with a time-to-live
- **AND** use a key format of `permission_context_${guildId}_${userId}`
- **AND** subsequent requests for the same member SHALL use the cached context

#### Scenario: System invalidates cached context
- **WHEN** a cached MemberPermissionContext exceeds its time-to-live
- **THEN** the system SHALL automatically remove it from the cache
- **AND** the next request SHALL create a new context
- **AND** the new context SHALL be cached for future requests

---

### Requirement: Permission Configuration
The system SHALL provide configuration options for permission evaluation. The configuration SHALL:
- Allow setting the cache TTL in minutes
- Use reasonable defaults when not configured
- Be accessible through the Koin dependency injection system

#### Scenario: System uses default cache TTL
- **WHEN** no cache TTL is configured
- **THEN** the system SHALL use a default value of 5 minutes

#### Scenario: System uses configured cache TTL
- **WHEN** a cache TTL is configured in application properties
- **THEN** the system SHALL use the configured value
- **AND** apply it to permission caching

---

### Requirement: Permission Evaluator Integration with Command Handlers
The system SHALL integrate the PermissionEvaluator with command handlers to check user permissions before processing commands. Command handlers SHALL:
- Use the PermissionEvaluator to check if users have appropriate permissions
- Allow processing only for users and moderators (users with ADMINISTRATOR permission or registered moderators)
- Return early from command processing if permission check fails

#### Scenario: Handler checks user permissions before processing
- **WHEN** a command handler receives a command event
- **THEN** it SHALL call the PermissionEvaluator to check user permissions
- **AND** if the user is not a moderator or administrator, it SHALL return false from hasPermission
- **AND** if the user is a moderator or administrator, it SHALL return true from hasPermission

#### Scenario: Handler allows moderators to process commands
- **WHEN** a registered moderator executes a command
- **AND** the handler calls PermissionEvaluator to check permissions
- **THEN** the PermissionEvaluator SHALL return a context indicating the user is a moderator
- **AND** the handler's hasPermission method SHALL return true
- **AND** the command SHALL be processed

#### Scenario: Handler allows administrators to process commands
- **WHEN** a user with Administrator permission executes a command
- **AND** the handler calls PermissionEvaluator to check permissions
- **THEN** the PermissionEvaluator SHALL return a context indicating the user is an administrator
- **AND** the handler's hasPermission method SHALL return true
- **AND** the command SHALL be processed

