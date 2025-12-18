# Implementation Tasks

## 1. Add SHADOW_CHANNEL_ID Setting Key

- [ ] 1.1 Add SHADOW_CHANNEL_ID constant to SettingKeys
  - Open `src/main/kotlin/su/dunkan/reppo/dal/SettingKeys.kt`
  - Add `const val SHADOW_CHANNEL_ID: Long = 3L`
  - Add KDoc comment: "The Discord channel ID for shadow copies of removed scam messages"
  - Note: Channel IDs are not encrypted (not sensitive data)

## 2. Create ScamVerdict Enum

- [ ] 2.1 Create ScamVerdict enum class
  - Create file at `src/main/kotlin/su/dunkan/reppo/evaluation/ScamVerdict.kt`
  - Define enum with three values: SCAM, SAFE, UNSURE
  - Add KDoc explaining each verdict type
  - Use in package `su.dunkan.reppo.evaluation`

## 3. Create ScamLogRepository

- [ ] 3.1 Create ScamLogRepository class
  - Create file at `src/main/kotlin/su/dunkan/reppo/dal/ScamLogRepository.kt`
  - Annotate with `@Single` for Koin
  - Inject `Database` instance in constructor
  - Add KotlinLogging logger

- [ ] 3.2 Implement insertScamLog() method
  - Signature: `fun insertScamLog(messageId: String, channelId: String, userHash: String, timestamp: Instant, text: String, attachments: String, llmPrompt: String, llmRawResponse: String, llmVerdict: String, actionTaken: String, modelName: String): Long`
  - Wrap in `transaction(database) { }` block
  - Use `ScamLogTable.insert { }` to insert all fields
  - Return the auto-generated ID from insert
  - Log at DEBUG level after successful insert

- [ ] 3.3 Implement getScamLogs() method
  - Signature: `fun getScamLogs(channelId: String, limit: Int = 100): List<ScamLogEntry>`
  - Define data class `ScamLogEntry` with all ScamLogTable fields
  - Wrap in `transaction(database) { }` block
  - Use `ScamLogTable.selectAll().where { channelId eq ... }.orderBy(timestamp to SortOrder.DESC).limit(limit)`
  - Map results to list of `ScamLogEntry`
  - Return empty list if no results

- [ ] 3.4 Add SHA256 hashing utility
  - Create private helper: `private fun hashUserId(userId: String): String`
  - Use `MessageDigest.getInstance("SHA-256")`
  - Hash the user ID and return hex string
  - Use this in insertScamLog for userHash parameter

- [ ] 3.5 Add comprehensive KDoc comments
  - Document class purpose and privacy considerations
  - Document each method with parameters and return values
  - Add usage examples in comments

## 4. Create MessageEvaluator Component

- [ ] 4.1 Create MessageEvaluator class
  - Create file at `src/main/kotlin/su/dunkan/reppo/evaluation/MessageEvaluator.kt`
  - Annotate with `@Single` for Koin
  - Inject `SettingsRepository` via constructor
  - Add KotlinLogging logger
  - Add private var for cached executor: `private var cachedExecutor: Pair<String, PromptExecutor>? = null`

- [ ] 4.2 Define system prompt constant
  - Create private const val SYSTEM_PROMPT with scam detection instructions
  - Include: "You are a Discord scam detection AI assistant..."
  - Specify: "Respond with ONLY ONE WORD: SCAM, SAFE, or UNSURE"
  - List scam indicators: suspicious links, fake giveaways, impersonation, urgent requests, too-good-to-be-true
  - Emphasize single-word response

- [ ] 4.3 Implement getOrCreateExecutor() method
  - Signature: `private suspend fun getOrCreateExecutor(apiKey: String): PromptExecutor`
  - Check if cachedExecutor exists and matches apiKey
  - If match, return cached executor
  - If not, create new `simpleOpenRouterExecutor(apiKey)`
  - Cache the executor with its API key
  - Return executor

- [ ] 4.4 Implement parseVerdict() method
  - Signature: `private fun parseVerdict(response: String): ScamVerdict`
  - Trim and uppercase the response
  - Use when expression to match "SCAM", "SAFE", "UNSURE"
  - Default to `ScamVerdict.UNSURE` for unknown responses
  - Log warning if response is unexpected

- [ ] 4.5 Implement evaluate() method
  - Signature: `suspend fun evaluate(guildId: String, messageText: String): EvaluationResult`
  - Define data class `EvaluationResult(val verdict: ScamVerdict, val rawResponse: String, val prompt: String, val modelName: String)`
  - Load API key: `settingsRepository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)`
  - If API key is null, error propagates (no try-catch per requirements)
  - Get or create executor with API key
  - Create AIAgent with functional strategy
  - Build prompt with system message and user message (messageText)
  - Call `agent.run(messageText)`
  - Parse response to ScamVerdict
  - Return EvaluationResult with verdict, raw response, prompt, and model name

- [ ] 4.6 Configure AIAgent with functional strategy
  - Use `AIAgent<String, String>(systemPrompt = SYSTEM_PROMPT, ...)`
  - Use `simpleOpenRouterExecutor(apiKey)` as promptExecutor
  - Use `OpenRouterModels.GPT4o` as llmModel (or make configurable)
  - Use `functionalStrategy { input -> ... }` for single LLM call
  - Inside strategy: `val response = requestLLM(input); response.asAssistantMessage().content`

- [ ] 4.7 Add logging for evaluations
  - Log at DEBUG level before evaluation: "Evaluating message: guildId=$guildId, length=${messageText.length}"
  - Log at INFO level after evaluation: "Message evaluated: guildId=$guildId, verdict=$verdict"

## 5. Create ShadowCopyHandler Component

- [ ] 5.1 Create ShadowCopyHandler class
  - Create file at `src/main/kotlin/su/dunkan/reppo/shadow/ShadowCopyHandler.kt`
  - Annotate with `@Single` for Koin
  - Inject `SettingsRepository`, `ScamLogRepository` via constructor
  - Add KotlinLogging logger
  - Note: Kord client will be passed as parameter (not injected, accessed via event)

- [ ] 5.2 Implement createShadowCopy() method
  - Signature: `suspend fun createShadowCopy(kord: Kord, message: Message, evaluationResult: EvaluationResult, guildId: String)`
  - Load shadow channel ID from settings
  - If null, error propagates
  - Fetch shadow channel: `kord.getChannelOf<TextChannel>(Snowflake(shadowChannelId))`
  - Create embed with message data
  - Send embed to shadow channel
  - Persist to database via ScamLogRepository
  - Log completion

- [ ] 5.3 Implement buildShadowEmbed() method
  - Signature: `private fun buildShadowEmbed(message: Message, verdict: ScamVerdict): EmbedBuilder.() -> Unit`
  - Return lambda for embed configuration
  - Set title: "🚨 Scam Detected"
  - Set description: message.content (truncate if > 4096 chars)
  - Set color: red for SCAM
  - Add field: "Message ID" with value message.id
  - Add field: "Channel" with value "<#${message.channelId}>"
  - Add field: "Author" with value "<@${message.author?.id}>"
  - Add field: "Verdict" with value verdict.name
  - Set timestamp to message.timestamp
  - Set footer: "Shadow Copy System"

- [ ] 5.4 Implement database persistence
  - Inside createShadowCopy, after sending embed to Discord
  - Call `scamLogRepository.insertScamLog(...)`
  - Pass message ID, channel ID, hashed user ID
  - Pass message text, attachments (empty string if none)
  - Pass LLM prompt, raw response, verdict string
  - Pass action taken: "SHADOW_DELETE"
  - Pass model name from evaluation result

- [ ] 5.5 Add logging for shadow copy operations
  - Log at INFO level after successful copy: "SHADOW_COPY_CREATED: message=${message.id}, channel=${message.channelId}, shadowChannel=$shadowChannelId, verdict=$verdict"
  - Log at DEBUG level during process for troubleshooting

## 6. Update MessageCreateEvent Listener

- [ ] 6.1 Inject MessageEvaluator and ShadowCopyHandler into DiscordClient
  - Add constructor parameters to DiscordClient
  - `private val messageEvaluator: MessageEvaluator`
  - `private val shadowCopyHandler: ShadowCopyHandler`
  - Koin will auto-inject

- [ ] 6.2 Update MessageCreateEvent handler in registerHandlers()
  - Replace placeholder debug log with actual evaluation logic
  - Check if message author is the bot itself (skip if true)
  - Check if message is from a guild (skip DMs)
  - Extract guildId, messageText
  - Call `messageEvaluator.evaluate(guildId, message.content)`
  - Check if verdict is SCAM
  - If SCAM: delete message, create shadow copy, log action

- [ ] 6.3 Implement message deletion
  - Use `message.delete()` via Kord API
  - Only delete if verdict == ScamVerdict.SCAM
  - Deletion happens before shadow copy creation (user safety priority)

- [ ] 6.4 Implement shadow copy creation
  - After message deletion
  - Call `shadowCopyHandler.createShadowCopy(kord, message, evaluationResult, guildId)`
  - Kord instance is available in DiscordClient scope
  - Pass original message data before deletion (capture before delete)

- [ ] 6.5 Add logging for message processing
  - Log at DEBUG level for each message: "Processing message: id=${message.id}, author=${message.author?.username}"
  - Log at INFO level for SCAM actions: "SCAM_REMOVED: message=${message.id}, channel=${message.channelId}, verdict=SCAM"
  - Log at DEBUG level for SAFE/UNSURE verdicts (no action taken)

- [ ] 6.6 Handle bot messages and DMs
  - Skip evaluation if `message.author?.isBot == true`
  - Skip evaluation if `message.getGuildOrNull() == null` (DM context)
  - Log skip reason at DEBUG level

## 7. Add Shadow Channel Set Subcommand

- [ ] 7.1 Register shadow-channel-set in CommandRegistrar
  - Open `src/main/kotlin/su/dunkan/reppo/discord/command/CommandRegistrar.kt`
  - Locate registerSettingsCommand() method
  - Add new subcommand: `subCommand("shadow-channel-set", "Configure shadow copy channel for removed messages")`
  - Add string parameter: `string("channelid", "Discord channel ID for shadow copies") { required = true }`

- [ ] 7.2 Add handleShadowChannelSet() method to SettingsCommandHandler
  - Signature: `private suspend fun handleShadowChannelSet(event: ChatInputCommandInteractionCreateEvent, response: EphemeralInteractionResponseBehavior)`
  - Extract guild ID from event
  - Extract channelid parameter from command options
  - Validate channel ID is numeric
  - Validate channel ID matches Snowflake format (18-19 digits)
  - Call `settingsRepository.upsertSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID, channelId)`
  - Respond: "✅ Shadow copy channel configured: <#$channelId>"
  - Log: "SETTINGS_CHANGE: type=shadow_channel_set, guild=$guildId, channel=$channelId"

- [ ] 7.3 Add channel ID validation
  - Create private helper: `private fun isValidSnowflake(id: String): Boolean`
  - Check if string is numeric: `id.all { it.isDigit() }`
  - Check length is 18 or 19 characters
  - Return true if valid, false otherwise

- [ ] 7.4 Add optional channel accessibility check
  - Inside handleShadowChannelSet, after validation
  - Optionally fetch channel: `kord.getChannelOfOrNull<TextChannel>(Snowflake(channelId))`
  - If channel is null, respond: "⚠️ Warning: Channel not found or not accessible. Setting saved anyway."
  - If channel exists, verify it's a text channel
  - Proceed with saving even if not accessible (admin might set before adding bot)

- [ ] 7.5 Update subcommand routing in handle() method
  - Add case to when expression: `"shadow-channel-set" -> handleShadowChannelSet(event, response)`

- [ ] 7.6 Add audit logging
  - Log at INFO level after successful setting: includes guild, channel, changed by user, timestamp
  - Use consistent format with other settings changes

## 8. Update Help Command with Status Display

- [ ] 8.1 Inject SettingsRepository into HelpCommandHandler (if not already)
  - Add constructor parameter if missing: `private val settingsRepository: SettingsRepository`

- [ ] 8.2 Implement status checking logic
  - Create private helper: `private suspend fun getBotStatus(guildId: String): BotStatus`
  - Define data class `BotStatus(val isActive: Boolean, val hasApiKey: Boolean, val hasShadowChannel: Boolean, val shadowChannelId: String?)`
  - Load API key: `settingsRepository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)`
  - Load shadow channel: `settingsRepository.getSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID)`
  - Determine isActive: `hasApiKey && hasShadowChannel`
  - Return BotStatus instance

- [ ] 8.3 Build status display section
  - Create private helper: `private fun buildStatusDisplay(status: BotStatus): String`
  - If active: return "✅ **Status: Active**\n• OpenRouter API: ✅ Configured\n• Shadow Channel: ✅ Configured (<#${status.shadowChannelId}>)"
  - If inactive: build message with missing settings indicators
  - Use ⚠️ emoji for missing settings
  - Include activation instructions for admins

- [ ] 8.4 Update handle() method to include status
  - Call `getBotStatus(guildId)` to get current status
  - Call `buildStatusDisplay(status)` to format display
  - Prepend status section to existing help message
  - Maintain existing welcome message and command list
  - Send response with updated content

- [ ] 8.5 Format activation instructions
  - If inactive, append admin instructions section
  - "**Admin:** Configure missing settings to activate the bot:"
  - If missing API key: "• Set OpenRouter API key: `/settings openrouter-key-set <key>`"
  - If missing shadow channel: "• Set shadow channel: `/settings shadow-channel-set <channelId>`"

## 9. Add Koog Dependencies (if missing)

- [ ] 9.1 Verify koog-agents dependency in build.gradle.kts
  - Open `build.gradle.kts`
  - Verify presence of `implementation("ai.koog:koog-agents:0.5.3")` (or latest version)
  - If missing, add to dependencies block
  - Sync Gradle

- [ ] 9.2 Add OpenRouter models import
  - Verify Koog provides OpenRouterModels
  - Import `ai.koog.prompt.executor.llms.openrouter.OpenRouterModels`
  - Use `OpenRouterModels.GPT4o` or appropriate model

## 10. Documentation Updates

- [ ] 10.1 Update inline code documentation
  - Add KDoc to MessageEvaluator explaining scam detection logic
  - Add KDoc to ShadowCopyHandler explaining shadow copy workflow
  - Document security considerations (user ID hashing, privacy)
  - Document error propagation approach (no try-catch)

- [ ] 10.2 Update README.md
  - Add section on message evaluation system
  - Document `/settings shadow-channel-set` command
  - Explain bot activation requirements
  - Document scam detection workflow

- [ ] 10.3 Update DEPLOYMENT.md
  - Document OpenRouter API key requirement
  - Document shadow channel setup steps
  - Explain bot activation process
  - Note that both settings are required for operation

## 11. Environment Configuration

- [ ] 11.1 Update .env.example
  - Ensure OPENROUTER_API_KEY is documented (if not already)
  - Add comment: "# Required for message evaluation - get from https://openrouter.ai"
  - Ensure SETTINGS_ENCRYPTION_KEY is documented

## 12. Database Migration (if needed)

- [ ] 12.1 Verify ScamLogTable schema matches implementation
  - Check that all fields used in ScamLogRepository exist in ScamLogTable
  - Verify userHash field is varchar(64) for SHA256
  - Verify llmVerdict accepts "SCAM", "SAFE", "UNSURE"

- [ ] 12.2 Add shadow channel setting to SettingCodesTable
  - Insert record: id=3, key=3, description="Shadow copy channel ID for removed scam messages"
  - Run migration if using database migrations

## 13. Final Integration and Validation

- [ ] 13.1 Validate with OpenSpec
  - Run `openspec validate 2025-12-18-implement-message-evaluation-system --strict`
  - Fix any validation errors
  - Ensure all scenarios follow proper format

- [ ] 13.2 Manual testing workflow
  - Start bot with valid OpenRouter API key
  - Execute `/settings shadow-channel-set <channelId>` to configure shadow channel
  - Execute `/help` and verify Status: Active is shown
  - Post a test message that should trigger SCAM verdict
  - Verify message is deleted from original channel
  - Verify shadow copy appears in shadow channel with correct metadata
  - Verify scam log entry is created in database
  - Post a normal message and verify it's not deleted (SAFE verdict)

- [ ] 13.3 Verify no try-catch blocks were added
  - Search codebase for new try-catch blocks
  - Ensure none were added per user requirements
  - Verify errors propagate naturally

- [ ] 13.4 Check all components are Koin-registered
  - Verify @Single annotations on MessageEvaluator, ShadowCopyHandler, ScamLogRepository
  - Verify constructor injection works
  - Test dependency resolution

## 14. Logging Verification

- [ ] 14.1 Verify all required logging is present
  - Message evaluation logs (DEBUG and INFO levels)
  - Shadow copy creation logs (INFO level)
  - Settings change logs (INFO level)
  - SCAM_REMOVED action logs (INFO level)

- [ ] 14.2 Verify no sensitive data in logs
  - Ensure API keys are never logged in plaintext
  - Ensure full message content is not logged (only metadata)
  - Ensure user IDs are hashed in database logs

## 15. Code Review Checklist

- [ ] 15.1 Review error propagation
  - Confirm no try-catch blocks added
  - Verify errors propagate to Kord event handler level
  - Check that missing settings cause natural failures

- [ ] 15.2 Review dependency injection
  - All components use constructor injection
  - All components are @Single scoped
  - No manual instantiation of components

- [ ] 15.3 Review database operations
  - All queries wrapped in transaction blocks
  - User IDs hashed before storage
  - Channel IDs not encrypted (not sensitive)

- [ ] 15.4 Review Discord API usage
  - Message deletion uses correct Kord API
  - Embed creation follows Discord limits
  - Channel mentions formatted correctly

- [ ] 15.5 Review system prompt
  - Prompt is clear and unambiguous
  - Single-word response emphasized
  - Scam indicators are specific and relevant
