# Implement Message Evaluation System

## Why

The bot needs to actively evaluate incoming Discord messages for scam content using Koog's LLM integration. Currently, the MessageCreateEvent listener is a placeholder with no actual evaluation logic. This change implements the core anti-scam functionality: evaluating messages with an LLM, removing scam messages, creating shadow copies in a dedicated channel, and persisting data for moderator review.

## What Changes

- Add Koog client setup with OpenRouter executor for message evaluation
- Create MessageEvaluator component that evaluates messages using LLM prompts
- Implement shadow copy functionality to copy removed messages to a shadow channel
- Add `/settings shadow-channel-set <channelId>` subcommand for configuring shadow channel
- Update MessageCreateEvent listener to use MessageEvaluator and handle SCAM verdicts
- Persist evaluated messages to ScamLogTable for future moderator manipulation
- Update `/help` command to show bot Active/Inactive status based on required settings
- Add SHADOW_CHANNEL_ID setting key to SettingKeys

## Impact

- **Affected specs**: 
  - `message-evaluator` (NEW) - LLM-based message evaluation component
  - `shadow-copy-handler` (NEW) - Shadow copy creation and persistence
  - `shadow-channel-setting` (NEW) - Shadow channel configuration subcommand
  - `help-status-display` (NEW) - Bot status display in help command
  - `settings-commands` (MODIFIED) - Add shadow-channel-set subcommand
  - `settings-subcommand-processors` (MODIFIED) - Add processor for shadow-channel-set
  - `discord-event-handler` (MODIFIED) - Implement message evaluation in MessageCreateEvent
  - `koog-integration` (MODIFIED) - Add practical implementation of Koog client
  
- **Affected code**:
  - `src/main/kotlin/su/dunkan/reppo/discord/DiscordClient.kt` - Update MessageCreateEvent handler
  - `src/main/kotlin/su/dunkan/reppo/discord/command/handlers/SettingsCommandHandler.kt` - Add shadow-channel-set processor
  - `src/main/kotlin/su/dunkan/reppo/discord/command/handlers/HelpCommandHandler.kt` - Add status display
  - `src/main/kotlin/su/dunkan/reppo/discord/command/CommandRegistrar.kt` - Register shadow-channel-set subcommand
  - `src/main/kotlin/su/dunkan/reppo/evaluation/` (NEW) - MessageEvaluator component
  - `src/main/kotlin/su/dunkan/reppo/shadow/` (NEW) - ShadowCopyHandler component
  - `src/main/kotlin/su/dunkan/reppo/dal/SettingKeys.kt` - Add SHADOW_CHANNEL_ID constant
  - `src/main/kotlin/su/dunkan/reppo/dal/ScamLogRepository.kt` (NEW) - Repository for ScamLogTable
  
- **Dependencies**:
  - Requires `koog-agents` library (already in dependencies as v0.5.3)
  - Requires OpenRouter API key from SettingsRepository
  - Requires shadow channel ID from SettingsRepository
  - Requires ScamLogTable (already defined)
  - Requires SettingsRepository (already implemented)
