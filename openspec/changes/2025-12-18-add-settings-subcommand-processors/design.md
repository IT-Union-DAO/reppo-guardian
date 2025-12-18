# Design: Settings Subcommand Processors

## Architecture Overview

The settings subcommand processing follows a simple routing pattern within the existing `SettingsCommandHandler`. Each subcommand is processed inline rather than creating separate processor classes, keeping the implementation straightforward.

```
ChatInputCommandInteractionCreateEvent
         ↓
SettingsCommandHandler
    ├─ canHandle() → checks command name
    ├─ handle() → permission check
    └─ handleSubcommand()
         ├─ Extract subcommand name
         ├─ Route to appropriate handler:
         │    ├─ handleModeratorSet()
         │    │    └─ Insert/update ManagerTable
         │    └─ handleOpenRouterKeySet()
         │         └─ Upsert via SettingsRepository
         └─ Send ephemeral response
```

## Design Decisions

### 1. Inline Subcommand Handlers vs. Separate Classes

**Decision**: Implement subcommand handlers as private methods within `SettingsCommandHandler`.

**Rationale**:
- Only 2 subcommands currently, not worth the abstraction overhead
- Keeps all settings logic in one place for easier maintenance
- Reduces boilerplate and dependency injection complexity
- Can refactor to separate classes if subcommand count grows (YAGNI principle)

**Alternative Considered**: Chain of responsibility with `SubcommandProcessor` interface
- Rejected: Too complex for current requirements
- Can revisit if we exceed 5-6 subcommands

### 2. Direct Table Access vs. Repository Pattern for Managers

**Decision**: Create a lightweight `ManagerRepository` for manager CRUD operations.

**Rationale**:
- Consistent with existing `SettingsRepository` approach
- Encapsulates database transaction logic
- Provides type-safe API for manager operations
- Enables easier unit testing and mocking
- Future-proof for adding manager-related business logic (e.g., validation, notifications)

**Implementation**: Simple class with `upsertManager()`, `deleteManager()`, `getManagers()` methods

### 3. Parameter Extraction Strategy

**Decision**: Extract parameters directly from `event.interaction.command.options` using Kord's option API.

**Rationale**:
- Kord provides type-safe option getters (`.user()`, `.string()`, etc.)
- Discord validates required parameters before event reaches handler
- No need for complex validation framework
- Errors in extraction are programming errors, not user errors

**Error Handling**: Fail fast with logged errors for missing expected parameters

### 4. Public Key Validation

**Decision**: Store public key as-is without format validation for MVP.

**Rationale**:
- Public key format depends on future cryptographic implementation (RSA, Ed25519, etc.)
- Over-validation would lock us into specific key format prematurely
- Invalid keys will fail validation when actually used for signature verification
- Can add format validation in future change when crypto implementation is specified

**Security Note**: Public keys are non-sensitive data, safe to store plaintext

### 5. Response Message Format

**Decision**: Use simple success/error messages with emoji indicators.

**Format**:
- Success: `✅ Moderator set: @username`
- Success: `✅ OpenRouter API key configured`
- Error: `❌ Failed to set moderator: <reason>`

**Rationale**:
- Ephemeral messages keep sensitive config changes private
- Emoji provides quick visual feedback
- Consistent with existing `/help` command style

## Data Flow

### Moderator Set Flow
```
User: /settings moderator-set @alice abc123
  ↓
Extract: userId=12345, publicKey="abc123"
  ↓
ManagerRepository.upsertManager(guildId, userId, publicKey)
  ↓
INSERT INTO managers ... ON CONFLICT UPDATE
  ↓
Response: "✅ Moderator set: <@12345>"
```

### OpenRouter Key Set Flow
```
User: /settings openrouter-key-set sk_or_...
  ↓
Extract: key="sk_or_..."
  ↓
SettingsRepository.upsertSetting(guildId, OPENROUTER_API_KEY, key)
  ↓
Encrypt → INSERT/UPDATE settings table
  ↓
Response: "✅ OpenRouter API key configured"
```

## Error Handling

### Database Errors
- **Failure**: Transaction rollback, log error with guild/user context
- **Response**: `❌ Failed to save settings. Please try again.`
- **Logging**: ERROR level with full exception stack

### Missing Parameters
- **Should Never Happen**: Discord validates required params before sending event
- **If It Happens**: Log ERROR and respond with generic error message
- **Indicates**: Bug in command registration or Kord upgrade breaking change

### Permission Errors
- **Already Handled**: Admin check happens before subcommand routing
- **No Additional Checks**: Subcommand handlers assume caller is authorized

## Future Enhancements (Out of Scope)

1. **Public Key Format Validation**: When crypto implementation is chosen
2. **Moderator Removal Subcommand**: `/settings moderator-remove @user`
3. **Settings List Subcommand**: `/settings list` to show current config
4. **Key Rotation Support**: `/settings openrouter-key-rotate` with backup
5. **Bulk Manager Import**: Upload CSV of moderators with public keys
