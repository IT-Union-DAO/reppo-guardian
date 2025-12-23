## MODIFIED Requirements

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