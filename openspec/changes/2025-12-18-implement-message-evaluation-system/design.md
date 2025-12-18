# Design: Message Evaluation System

## Architecture Overview

The message evaluation system follows an event-driven architecture where incoming Discord messages trigger a pipeline of evaluation, action, and persistence.

```
MessageCreateEvent (from Discord)
         ↓
DiscordClient event handler
         ↓
MessageEvaluator.evaluate(message)
    ↓ [uses Koog AIAgent]
    ↓ [prompt: system + user message]
    ↓ [returns: SCAM, SAFE, or UNSURE]
         ↓
┌────────┴─────────┐
│    SCAM verdict  │
│        ↓         │
│  Delete message  │
│        ↓         │
│  ShadowCopyHandler│
│    ├─ Copy to shadow channel
│    └─ Persist to ScamLogTable
└──────────────────┘
```

## Design Decisions

### 1. Koog Integration Approach

**Decision**: Use `simpleOpenRouterExecutor` with functional strategy for single LLM call.

**Rationale**:
- Simple classification doesn't need complex multi-step agent workflows
- OpenRouter provides access to multiple models without vendor lock-in
- Functional strategy is straightforward for single request/response pattern
- Matches existing koog-integration spec intentions

**Implementation**:
```kotlin
val executor = simpleOpenRouterExecutor(apiKey)
val agent = AIAgent<String, String>(
    systemPrompt = "You are a scam detection assistant...",
    promptExecutor = executor,
    llmModel = OpenRouterModels.GPT4o,  // or configured model
    strategy = functionalStrategy { messageText ->
        val response = requestLLM(messageText)
        response.asAssistantMessage().content  // Returns "SCAM", "SAFE", or "UNSURE"
    }
)
```

### 2. Verdict Parsing Strategy

**Decision**: Parse single-word responses with fallback to UNSURE on parse failure.

**Rationale**:
- LLM instructed to respond with only "SCAM", "SAFE", or "UNSURE"
- Case-insensitive parsing with trim handles minor variations
- Fail-safe approach: unknown responses default to UNSURE (safe for users, flagged for review)
- Matches existing ScamLogTable.llmVerdict field expectations

**Implementation**:
```kotlin
enum class ScamVerdict { SCAM, SAFE, UNSURE }

fun parseVerdict(response: String): ScamVerdict {
    return when (response.trim().uppercase()) {
        "SCAM" -> ScamVerdict.SCAM
        "SAFE" -> ScamVerdict.SAFE
        "UNSURE" -> ScamVerdict.UNSURE
        else -> ScamVerdict.UNSURE  // Fail safe
    }
}
```

### 3. Message Evaluation Flow

**Decision**: Evaluate all messages, but only act on SCAM verdicts.

**Rationale**:
- SAFE messages: No action needed, users see normally
- UNSURE messages: Currently no action (future: flag for manual review)
- SCAM messages: Delete + shadow copy + persist
- All evaluations logged for dataset generation (RLHF training data)

**Future Enhancement**: UNSURE verdicts could trigger human verification flow

### 4. Shadow Copy Channel Configuration

**Decision**: Store shadow channel ID in SettingsTable per guild, configured via `/settings shadow-channel-set`.

**Rationale**:
- Each guild needs its own shadow channel (different servers = different channels)
- Persistent configuration survives bot restarts
- Discord channel IDs are strings (Snowflake format)
- Consistent with existing settings pattern (API key, AI model)

**Schema**:
- Setting key: `SettingKeys.SHADOW_CHANNEL_ID = 3L`
- Value: Discord channel ID as string (e.g., "1234567890123456789")
- Not encrypted (channel IDs are not sensitive)

### 5. Bot Status Logic

**Decision**: Bot is "Active" if both OpenRouter API key AND shadow channel ID are configured.

**Rationale**:
- Without API key: Cannot evaluate messages (LLM unavailable)
- Without shadow channel: Cannot store removed messages (violates audit trail requirement)
- Both required for core functionality
- Clear feedback to admins on what's missing

**Status Display**:
```
✅ Status: Active
   • OpenRouter API: Configured
   • Shadow Channel: Configured (#shadow-copy)

❌ Status: Inactive
   • OpenRouter API: ⚠️ Not configured
   • Shadow Channel: ✅ Configured (#shadow-copy)
   
Admin: Configure missing settings with /settings commands to activate the bot.
```

### 6. Error Handling Philosophy

**Decision**: No try-catch blocks as per user requirement. Let errors propagate naturally.

**Rationale**:
- User explicitly requested no try-catch
- Kotlin's suspend functions and coroutines handle errors via exception propagation
- Kord event handlers catch exceptions to prevent bot crashes
- Errors will appear in logs naturally
- Failed message evaluations won't crash the bot (Kord's safety net)

**Note**: This means:
- Database errors will propagate to caller
- LLM API errors will propagate to caller
- Missing configuration will cause failures (logged by Kord)
- Acceptable for MVP; can add error handling later if needed

### 7. Persistence Strategy

**Decision**: Create ScamLogRepository for database operations on ScamLogTable.

**Rationale**:
- Consistent with existing SettingsRepository and ManagerRepository patterns
- Encapsulates database logic
- Provides type-safe API for scam log operations
- Single responsibility: repository handles data access, handler handles Discord operations

**Repository Methods**:
- `insertScamLog(messageData, verdict, action): Long` - Returns inserted row ID
- `getScamLogs(guildId, limit): List<ScamLogEntry>`
- `updateHumanVerdict(id, verdict, moderatorId, comment)`

### 8. Message Deletion and Shadow Copy Timing

**Decision**: Delete original message first, then create shadow copy.

**Rationale**:
- Users should not see scam messages (priority: user safety)
- Shadow copy creation is for audit trail (secondary priority)
- If shadow copy fails after deletion, log is still persisted to database
- Database persistence provides backup even if Discord shadow copy fails

**Sequence**:
1. Evaluate message → SCAM
2. Delete from original channel
3. Create shadow copy in shadow channel
4. Persist to ScamLogTable
5. Log action (steps 2-4 failures are logged but don't block)

### 9. System Prompt Design

**Decision**: Use explicit, structured prompt based on project README specifications.

**Prompt Structure**:
```
You are a Discord scam detection AI assistant.
Your task is to analyze Discord messages and determine if they are scam/spam.

Respond with ONLY ONE WORD:
- SCAM: If message is clearly scam, spam, phishing, or malicious
- SAFE: If message is legitimate and safe
- UNSURE: If you cannot determine with confidence

Consider these scam indicators:
- Suspicious links or shortened URLs
- Fake giveaway announcements
- Impersonation attempts
- Urgent requests for personal information
- "Too good to be true" offers
- Messages asking to DM for prizes/money

Respond with exactly one word: SCAM, SAFE, or UNSURE.
```

**Rationale**:
- Clear instructions reduce LLM hallucination
- Single-word response is easy to parse
- Specific scam indicators guide LLM evaluation
- Matches domain context from project.md

### 10. Component Dependencies

**Dependency Graph**:
```
DiscordClient
    ↓ depends on
MessageEvaluator
    ↓ depends on
    ├─ SettingsRepository (for API key)
    └─ Koog AIAgent (for LLM calls)

ShadowCopyHandler
    ↓ depends on
    ├─ SettingsRepository (for channel ID)
    ├─ ScamLogRepository (for persistence)
    └─ Kord client (for Discord API)

SettingsCommandHandler
    ↓ depends on
    ├─ SettingsRepository (for shadow channel ID storage)
    └─ Kord client (for channel validation)

HelpCommandHandler
    ↓ depends on
    └─ SettingsRepository (for status checks)
```

**Koin Injection**: All components are `@Single` scoped, injected via constructor

## Data Flow

### Message Evaluation Flow
```
User posts message in Discord channel
  ↓
Kord fires MessageCreateEvent
  ↓
DiscordClient.registerHandlers() -> on<MessageCreateEvent>
  ↓
Extract: guildId, channelId, messageId, content, authorId
  ↓
Check if message is from bot (skip if true)
  ↓
MessageEvaluator.evaluate(message)
  ↓
  ├─ Load API key from SettingsRepository
  ├─ Create Koog executor (cached or new)
  ├─ Build prompt: system + user message
  ├─ Call agent.run(messageText)
  └─ Parse response → ScamVerdict
  ↓
Return verdict to caller
  ↓
If verdict == SCAM:
  ├─ message.delete() via Kord
  ├─ ShadowCopyHandler.createShadowCopy(message, verdict)
  │   ├─ Load shadow channel ID from SettingsRepository
  │   ├─ kord.getChannelOf<TextChannel>(channelId)
  │   ├─ channel.createMessage { ... } (embed with message data)
  │   └─ ScamLogRepository.insertScamLog(...)
  └─ Log action: "SCAM_REMOVED: message=$messageId, channel=$channelId"
```

### Shadow Channel Configuration Flow
```
Admin: /settings shadow-channel-set 1234567890
  ↓
SettingsCommandHandler.handle()
  ↓
Admin permission check (already exists)
  ↓
Route to handleShadowChannelSet()
  ↓
Extract channel ID from command options
  ↓
Validate channel ID format (numeric Snowflake)
  ↓
Optional: Verify channel exists and bot has access
  ↓
SettingsRepository.upsertSetting(guildId, SHADOW_CHANNEL_ID, channelId)
  ↓
Respond: "✅ Shadow copy channel configured: <#$channelId>"
  ↓
Log: "SETTINGS_CHANGE: type=shadow_channel_set, guild=$guildId, channel=$channelId"
```

### Help Command Status Display Flow
```
User: /help
  ↓
HelpCommandHandler.handle()
  ↓
Load settings:
  ├─ apiKey = SettingsRepository.getSetting(guildId, OPENROUTER_API_KEY)
  └─ shadowChannelId = SettingsRepository.getSetting(guildId, SHADOW_CHANNEL_ID)
  ↓
Determine status:
  ├─ If both configured: "✅ Status: Active"
  └─ If either missing: "❌ Status: Inactive"
  ↓
Build response message:
  ├─ Status indicator
  ├─ OpenRouter API: Configured/Not configured
  ├─ Shadow Channel: Configured/Not configured (with channel mention if set)
  └─ Activation instructions if inactive
  ↓
Respond with ephemeral message
```

## Future Enhancements (Out of Scope)

1. **UNSURE Verdict Handling**: Flag for human review instead of ignoring
2. **Moderator Review UI**: Discord buttons on shadow copies for verdict confirmation
3. **Model Configuration**: Allow admins to select LLM model via settings
4. **Rate Limiting**: Prevent spam evaluation overload
5. **Whitelist System**: Trusted users bypass evaluation
6. **Batch Evaluation**: Process multiple messages in parallel
7. **Evaluation Caching**: Cache verdicts for similar messages
8. **RLHF Dataset Export**: Export scam logs for model training
