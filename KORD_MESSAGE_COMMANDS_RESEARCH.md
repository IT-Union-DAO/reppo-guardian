# Kord Message Commands Research

## Overview

Kord provides full support for **message context menu commands** (right-click commands on messages) through its interaction system. This document outlines the key findings for implementing message commands in the reppo-guardian project.

## Key Types and Event Handlers

### ApplicationCommandType Enum

Kord defines three application command types via `ApplicationCommandType`:

- **`ChatInput`**: Text-based slash commands (e.g., `/help`)
- **`User`**: Right-click context menu commands on users
- **`Message`**: Right-click context menu commands on messages ← **Our focus**

### MessageCommandInteractionCreateEvent Hierarchy

Kord provides a sealed interface hierarchy for message command interactions:

```
MessageCommandInteractionCreateEvent (sealed interface)
├── GuildMessageCommandInteractionCreateEvent  ← Use this for guild-scoped commands
└── GlobalMessageCommandInteractionCreateEvent ← Use this for global commands
```

**Event Properties:**
- `interaction: MessageCommandInteraction` - The message command interaction
- `kord: Kord` - The Kord client instance
- `gateway: Gateway` - The gateway that spawned the event
- `shard: Int` - The shard number

### MessageCommandInteraction Structure

```kotlin
interface MessageCommandInteraction : ApplicationCommandInteraction {
    val target: Message  // ← The message that was right-clicked
    val token: String
    val id: Snowflake
}
```

The `target` property gives you direct access to the message that was right-clicked.

## Registration

### Guild-Scoped Registration (Recommended for Development)

Register message commands for a specific guild (faster propagation):

```kotlin
kord.createGuildMessageCommand(guildId, "command-name")
```

**Example from Kord Wiki:**
```kotlin
kord.createGuildMessageCommand(guildId, "show id")
```

### Global Registration

Register message commands globally (available in all guilds):

```kotlin
kord.createGlobalMessageCommand("command-name")
```

**Note:** Global commands take up to 1 hour to propagate to all guilds.

### Registration Properties

Message commands support minimal configuration:
- `name`: The command name (shown in context menu)
- `defaultMemberPermissions`: Permission restrictions (optional)
- `dmPermission`: Whether command works in DMs (optional)

**Important:** Message commands don't accept parameters like slash commands. They operate solely on the message target.

## Event Handling

### Guild-Scoped Events (From Kord Wiki)

```kotlin
kord.on<GuildMessageCommandInteractionCreateEvent> {
    val response = interaction.deferPublicResponse()
    val message = interaction.target
    response.edit.respond { content = "${message.id}" }
}
```

### Global Events

```kotlin
kord.on<GlobalMessageCommandInteractionCreateEvent> {
    val response = interaction.deferPublicResponse()
    val message = interaction.target
    response.edit.respond { content = "${message.id}" }
}
```

### Generic Event Handler

```kotlin
kord.on<MessageCommandInteractionCreateEvent> {
    // Handles both guild and global events
    val message = interaction.target
}
```

## Interaction Response Types

All message command interactions must be acknowledged within 3 seconds. Kord provides:

### Deferred Responses

**Public (visible to all):**
```kotlin
val response = interaction.deferPublicResponse()
response.edit.respond { 
    content = "Public response"
}
```

**Ephemeral (visible only to command user):**
```kotlin
val response = interaction.deferEphemeralResponse()
response.edit.respond { 
    content = "Private response"
}
```

### Immediate Responses

```kotlin
interaction.respondPublic {
    content = "Immediate public response"
}

interaction.respondEphemeral {
    content = "Immediate ephemeral response"
}
```

## Integration with Reppo-Guardian

### Recommended Architecture

1. **Registration** (in `CommandRegistrar`):
   ```kotlin
   private suspend fun registerMessageCommands(kord: Kord, guildId: Snowflake) {
       logger.debug { "Registering message commands for guild: $guildId" }
       
       kord.createGuildMessageCommand(guildId, "check-message")
       kord.createGuildMessageCommand(guildId, "message-info")
       
       logger.info { "Message commands registered for guild: $guildId" }
   }
   ```

2. **Event Handling** (in `DiscordClient.registerHandlers()`):
   ```kotlin
   kord.on<GuildMessageCommandInteractionCreateEvent> {
       logger.debug { "Received message command: ${this.interaction.data.name}" }
       messageCommandHandler.processCommand(this)
   }
   ```

3. **Command Handler** (new component):
   ```kotlin
   @Single
   class MessageCommandHandler(
       private val messageEvaluator: MessageEvaluator,
       // ... other dependencies
   ) {
       suspend fun processCommand(event: GuildMessageCommandInteractionCreateEvent) {
           val interaction = event.interaction
           val message = interaction.target
           val commandName = interaction.data.name
           
           when (commandName) {
               "check-message" -> handleCheckMessage(interaction, message)
               "message-info" -> handleMessageInfo(interaction, message)
           }
       }
       
       private suspend fun handleCheckMessage(
           interaction: GuildMessageCommandInteraction,
           message: Message
       ) {
           val response = interaction.deferPublicResponse()
           val verdict = messageEvaluator.evaluate(
               guildId = interaction.guildId.toString(),
               content = message.data.content
           )
           response.edit.respond {
               content = "Verdict: ${verdict.verdict}"
           }
       }
   }
   ```

### Use Cases for reppo-guardian

Message commands are ideal for scam detection workflows:

- **"Check Message"** - Analyze if message is scam
- **"Message Info"** - Show message details (ID, author, timestamp)
- **"Report Spam"** - Quick report interface
- **"Archive Message"** - Create shadow copy before deletion
- **"View Original"** - Link to original message in archive

### Example: Check Message Command

```kotlin
private suspend fun handleCheckMessage(
    interaction: GuildMessageCommandInteraction,
    message: Message
) {
    val response = interaction.deferPublicResponse()
    
    // Evaluate the message
    val evaluationResult = messageEvaluator.evaluate(
        guildId = interaction.guildId.toString(),
        content = message.data.content
    )
    
    // Provide feedback to user
    response.edit.respond {
        content = when (evaluationResult.verdict) {
            ScamVerdict.SCAM -> "⚠️ This message appears to be **SPAM/SCAM**"
            ScamVerdict.UNKNOWN -> "❓ This message needs manual review"
            ScamVerdict.SAFE -> "✅ This message appears **SAFE**"
        }
        embeds = mutableListOf(
            EmbedBuilder().apply {
                title = "Message Analysis"
                description = message.data.content.take(200)
                field("Message ID", message.id.value.toString())
                field("Author", message.author?.username ?: "Unknown")
                field("Analysis", evaluationResult.reasoning ?: "N/A")
            }.toEmbed()
        )
    }
}
```

## Permissions and Access Control

### Default Member Permissions

```kotlin
kord.createGuildMessageCommand(
    guildId = guildId,
    name = "admin-message-command"
) {
    defaultMemberPermissions = Permissions(Permission.Administrator)
}
```

**Note:** `defaultMemberPermissions` hides the command from autocomplete but doesn't enforce access. Validate permissions in the handler:

```kotlin
val member = interaction.member ?: return@on // DM check
if (!member.hasPermission(Permission.Administrator)) {
    interaction.respondEphemeral { content = "Insufficient permissions" }
    return@on
}
```

## Message Command vs Slash Command

| Feature | Slash Commands | Message Commands |
|---------|----------------|------------------|
| Invocation | `/command` | Right-click context menu |
| Parameters | Yes (strings, numbers, etc.) | No (targets message) |
| Target | User input | Selected message object |
| UI/Visibility | Search autocomplete | Context menu (bottom of menu) |
| Use case | General operations | Quick actions on items |
| Response time | Deferred (up to 15 mins) | Deferred (up to 15 mins) |

## Event Filtering Strategy

In reppo-guardian's `DiscordClient`, the event hierarchy enables clean filtering:

```kotlin
// Handle message commands specifically
kord.on<GuildMessageCommandInteractionCreateEvent> {
    messageCommandHandler.processCommand(this)
}

// Handle slash commands separately
kord.on<GuildChatInputCommandInteractionCreateEvent> {
    slashCommandChain.processCommand(this)
}

// Handle user commands
kord.on<GuildUserCommandInteractionCreateEvent> {
    userCommandHandler.processCommand(this)
}
```

## Discord API Documentation References

- **Message command type**: `ApplicationCommandType.Message`
- **Event interface**: `MessageCommandInteractionCreateEvent`
- **Guild variant**: `GuildMessageCommandInteractionCreateEvent`
- **Global variant**: `GlobalMessageCommandInteractionCreateEvent`
- **Message access**: `interaction.target: Message`

See: https://discord.com/developers/docs/interactions/application-commands#application-command-object

## Testing Recommendations

1. **Registration**: Set `discord.init-commands=true` for instant testing
2. **Guild scope**: Use guild-scoped registration during development (faster propagation)
3. **Response types**: Test both public and ephemeral responses
4. **Message access**: Verify message content with `Intent.MessageContent` enabled
5. **Permissions**: Test admin-restricted message commands
6. **Error handling**: Test with deleted messages (handling `EntityNotFoundException`)

## Intents Required

Message commands require:
- ✅ `MessageContent` - Read message content
- ✅ `Guilds` - Register guild commands
- ✅ `GuildMembers` - Member permission checks (optional)

Current configuration in `DiscordClient`:
```kotlin
intents = Intents.NON_PRIVILEGED + Intent.MessageContent
```

This setup is **already sufficient** for message commands.

## Implementation Checklist

- [ ] Add `MessageCommandHandler` class to handle command processing
- [ ] Implement handler methods for each message command
- [ ] Register message commands in `CommandRegistrar.registerCommands()`
- [ ] Add event listener in `DiscordClient.registerHandlers()`
- [ ] Handle `EntityNotFoundException` for deleted messages
- [ ] Add logging for message command interactions
- [ ] Test permission validation
- [ ] Test message content access
- [ ] Document commands in help system
- [ ] Add unit tests for message command handlers

## Summary

Kord fully supports message context menu commands with:

1. **Registration API**: 
   - `kord.createGuildMessageCommand(guildId, name)`
   - `kord.createGlobalMessageCommand(name)`

2. **Event Types**: 
   - `MessageCommandInteractionCreateEvent` (base interface)
   - `GuildMessageCommandInteractionCreateEvent` (guild-scoped)
   - `GlobalMessageCommandInteractionCreateEvent` (global)

3. **Message Access**: `interaction.target: Message`

4. **Response Patterns**: Standard deferred/immediate responses (already supported)

5. **Integration**: Fits seamlessly into existing reppo-guardian architecture

The implementation follows the same established patterns as slash commands but operates on message objects instead of user parameters.

---

**Generated:** December 21, 2025
**Kord Version:** 0.17.0
**Research Scope:** Message command support, event types, and reppo-guardian integration
