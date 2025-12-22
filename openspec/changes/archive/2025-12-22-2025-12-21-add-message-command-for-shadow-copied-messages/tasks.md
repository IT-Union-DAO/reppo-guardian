# Implementation Tasks

## Phase 1: Infrastructure Setup

### 1. Create Message Command Handler Interface

- Define `MessageCommandHandler` interface similar to `SlashCommandHandler`
- Include `canHandle` and `handle` methods
- Add to Koin dependency injection

✅ Completed: Created MessageCommandHandler.kt interface

### 2. Update Command Registrar

- Add method to register message commands (extends `command-registrar/spec.md`)
- Register "Mark Message" command with appropriate permissions
- Ensure command is guild-scoped for development

✅ Completed: Added registerMessageCommands method to CommandRegistrar.kt

### 3. Update Discord Event Handler

- Add listener for `GuildMessageCommandInteractionCreateEvent` (extends `discord-event-handler/spec.md`)
- Implement routing to appropriate message command handlers
- Integrate with existing event handling system

✅ Completed: Added event listener in DiscordClient.kt

## Phase 2: Core Implementation

### 4. Implement Mark Message Command Handler

- Create `MarkMessageCommandHandler` implementing `MessageCommandHandler`
- Implement permission validation logic
- Add channel validation to ensure command only works in shadow channel
- Implement interaction response with SAFE/SCAM options

✅ Completed: Implemented MarkMessageCommandHandler.kt

### 5. Update ScamLog Repository

- Add method to update human annotation fields
- `updateHumanVerdict(messageId: String, verdict: String, moderatorId: String)`
- Include proper error handling and validation

✅ Completed: Added updateHumanAnnotations method to ScamLogRepository.kt

### 6. Implement Button Interaction Handler

- Handle button clicks for SAFE/SCAM selections
- Update database with human verdict
- Send confirmation response to moderator

✅ Completed: Implemented ButtonInteractionHandler.kt

### 9. Documentation

- Update relevant documentation
- Add usage instructions for moderators

## Validation Criteria

- [x] Message command appears in context menu for shadow copied messages
- [x] Command is restricted to moderators/administrators
- [x] Human annotations are stored in scam_log table
- [x] System logs moderation actions
- [x] Error cases are handled gracefully