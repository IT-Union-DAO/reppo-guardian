package su.dunkan.reppo.discord.commands.registration.handlers.slash.impl

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.db.SettingKeys
import su.dunkan.reppo.db.repository.SettingsRepository
import su.dunkan.reppo.discord.acl.MemberPermissionContext
import su.dunkan.reppo.discord.commands.registration.handlers.slash.SlashCommandHandler
import kotlin.math.max

private val logger = KotlinLogging.logger { }

/**
 * HelpCommandHandler processes the `/help` slash command.
 *
 * This handler sends a welcome message and brief command instructions as an ephemeral response
 * visible only to the command caller. The response is sent within Discord's 3-second requirement.
 *
 * Enhanced features:
 * - Displays configured AI model (default: xiaomi/mimo-v2-flash:free)
 * - Shows masked API key with first 3 characters visible
 * - Gracefully handles missing settings with defaults
 *
 * This handler is a good template for creating new command handlers. To add a new command:
 * 1. Create a new class extending SlashCommandHandler
 * 2. Override canHandle() to match your command name
 * 3. Override handle() to implement your command logic
 * 4. Register with Koin as a @Single component (not @Factory)
 * 5. The SlashCommandChain will automatically discover and include it
 */
@Single
class HelpCommandHandler(
    private val settingsRepository: SettingsRepository
) : SlashCommandHandler {
    /**
     * Recognizes the `/help` command.
     *
     * @param event The slash command event from Discord
     * @return true if the command is `/help`, false otherwise
     */
    override fun canHandle(event: ChatInputCommandInteractionCreateEvent): Boolean {
        return event.interaction.command.rootName == "help"
    }


    /**
     * Handles the `/help` command by sending a welcome message and command instructions.
     *
     * The response is sent as an ephemeral message (visible only to the caller), including:
     * - Welcome message with bot name and purpose
     * - Brief command usage instructions
     * - Current AI model setting (with default fallback)
     * - Masked API key (showing first 3 characters)
     *
     * @param event The slash command event from Discord
     */
    override suspend fun handle(
        event: ChatInputCommandInteractionCreateEvent,
        permissionsContext: MemberPermissionContext
    ) {
        // Defer an ephemeral response (visible only to caller, required by Discord within 3 seconds)
        val response = event.interaction.deferEphemeralResponse()

        logger.debug { "Deferred ephemeral response for /help command" }

        // Log help command execution
        logger.info { "Help command executed by user: ${event.interaction.user.id}" }

        // Retrieve guild ID (null if used in DM)
        val guildId = event.interaction.data.guildId.value?.toString()

        // Retrieve settings with defaults and error handling
        val (aiModel, maskedApiKey) = retrieveSettings(guildId)

        // Get bot status for the guild
        val statusInfo = if (guildId != null) {
            getBotStatus(guildId)
        } else {
            BotStatus(isActive = false, hasApiKey = false, hasShadowChannel = false, shadowChannelId = null)
        }

        val statusDisplay = buildStatusDisplay(statusInfo)

        // Build and send welcome message with bot purpose and command instructions
        response.respond {
            content = """
**[Reppo Guardian](https://github.com/IT-Union-DAO/reppo-guardian)** 👋
An intelligent Discord anti-scam bot that detects and removes scam messages while preserving them for moderator review.

Protect your Discord Guild from spam and generate a human-verified dataset publishable on [Reppo](https://reppo.ai).
$statusDisplay

**Current Settings:**
• AI Classification Engine: $aiModel
• API Key: $maskedApiKey

**Available Commands:**
• `/help` - Show this welcome message and command instructions
• `/settings moderator-set <@user> [publicKey]` - Set moderator for the guild (Admin only)
• `/settings openrouter-key-set <key>` - Configure OpenRouter API key (Admin only)
• `/settings shadow-channel-set <channelId>` - Configure shadow copy channel (Admin only)
• `/rlhf-export` - Export annotated scam logs as JSONL for RLHF dataset (Moderator/Admin only)""".trimIndent()
        }

        logger.debug { "Help command response sent" }
    }

    override suspend fun hasPermission(permissions: MemberPermissionContext): Boolean {
        return permissions.isAdmin()
    }

    /**
     * Retrieves AI model and masked API key settings for the guild.
     *
     * @param guildId The Discord guild ID (null for DMs)
     * @return Pair of (aiModel, maskedApiKey)
     */
    private fun retrieveSettings(guildId: String?): Pair<String, String> {
        if (guildId == null) {
            // DM context - use defaults
            return Pair("qwen/qwen-2.5-72b-instruct", "(not configured)")
        }

        // Retrieve AI model (with default fallback)
        val aiModel = "qwen/qwen-2.5-72b-instruct";
//         for future
//        val aiModel = settingsRepository.getSetting(guildId, SettingKeys.AI_MODEL)
//            ?: "qwen/qwen-2.5-72b-instruct" // Use default

        // Retrieve and mask API key
        val maskedApiKey = settingsRepository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)
            ?.let { maskApiKey(it) }
            ?: "(not configured)"

        return Pair(aiModel, maskedApiKey)
    }

    /**
     * Masks an API key showing only the first 3 characters.
     *
     * Example: "sk_or_abc123xyz" -> "sk_***********"
     *
     * @param key The API key to mask
     * @return Masked API key string
     */
    private fun maskApiKey(key: String): String {
        if (key.length <= 3) {
            return "***"
        }
        val visiblePart = key.take(3)
        val maskedLength = max(0, key.length - 3)
        return visiblePart + "*".repeat(maskedLength)
    }

    /**
     * Data class representing the status of the bot in a guild.
     *
     * @property isActive Whether the bot is active (both API key and shadow channel configured)
     * @property hasApiKey Whether the OpenRouter API key is configured
     * @property hasShadowChannel Whether the shadow channel is configured
     * @property shadowChannelId The ID of the configured shadow channel, or null if not configured
     */
    data class BotStatus(
        val isActive: Boolean,
        val hasApiKey: Boolean,
        val hasShadowChannel: Boolean,
        val shadowChannelId: String?
    )

    /**
     * Gets the bot status for a given guild by checking required settings.
     *
     * @param guildId The Discord guild ID
     * @return BotStatus with activation status and configuration details
     */
    private suspend fun getBotStatus(guildId: String): BotStatus {
        val apiKey = settingsRepository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)
        val shadowChannelId = settingsRepository.getSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID)

        val hasApiKey = !apiKey.isNullOrEmpty()
        val hasShadowChannel = !shadowChannelId.isNullOrEmpty()

        return BotStatus(
            isActive = hasApiKey && hasShadowChannel,
            hasApiKey = hasApiKey,
            hasShadowChannel = hasShadowChannel,
            shadowChannelId = shadowChannelId
        )
    }

    /**
     * Builds a status display string for the help command based on the bot status.
     *
     * @param status The current BotStatus
     * @return Formatted status display string
     */
    private fun buildStatusDisplay(status: BotStatus): String {
        return if (status.isActive) {
            "✅ **Status: Active**\n" +
                    "• OpenRouter API: ✅ Configured\n" +
                    "• Shadow Channel: ✅ Configured (<#${status.shadowChannelId}>)"
        } else {
            val apiKeyStatus = if (status.hasApiKey) "✅ Configured" else "⚠️ Not configured"
            val shadowChannelStatus = if (status.hasShadowChannel) "✅ Configured" else "⚠️ Not configured"

            val statusText = "❌ **Status: Inactive**\n" +
                    "• OpenRouter API: $apiKeyStatus\n" +
                    "• Shadow Channel: $shadowChannelStatus"

            // Add admin instructions if the bot is inactive
            val adminInstructions = if (!status.hasApiKey || !status.hasShadowChannel) {
                "\n\n**Admin:** Configure missing settings with /settings commands to activate the bot:\n" +
                        if (!status.hasApiKey) "• Set OpenRouter API key: `/settings openrouter-key-set <key>`\n" else "" +
                                if (!status.hasShadowChannel) "• Set shadow channel: `/settings shadow-channel-set <channelId>`" else ""
            } else {
                ""
            }

            statusText + adminInstructions
        }
    }
}
