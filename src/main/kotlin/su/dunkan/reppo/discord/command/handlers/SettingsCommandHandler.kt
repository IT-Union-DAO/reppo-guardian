package su.dunkan.reppo.discord.command.handlers

import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.DeferredEphemeralMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.dal.ManagerRepository
import su.dunkan.reppo.dal.SettingKeys
import su.dunkan.reppo.dal.SettingsRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private val logger = KotlinLogging.logger { }

/**
 * SettingsCommandHandler processes the `/settings` slash command and its subcommands.
 *
 * This handler manages configuration changes for moderators and API integrations:
 * - `/settings moderator-set <@user> [publicKey]` - Assign a Discord user as moderator (Admin only)
 * - `/settings openrouter-key-set <key>` - Configure OpenRouter API key (Admin only)
 *
 * **Permission Requirements:**
 * - All `/settings` commands require the Administrator permission
 * - Non-admin users receive an ephemeral error message
 * - Commands cannot be used in DMs (guild context required)
 *
 * All responses are sent as ephemeral messages (visible only to the command caller).
 * Configuration changes and permission denials are logged for audit trail.
 *
 * This handler is a singleton component registered with Koin.
 */
@Single
class SettingsCommandHandler(
    private val settingsRepository: SettingsRepository,
    private val managerRepository: ManagerRepository
) : SlashCommandHandler {

    /**
     * Determines if this handler can process the command.
     *
     * @param event The slash command interaction event
     * @return true if the command is `/settings`, false otherwise
     */
    override fun canHandle(event: ChatInputCommandInteractionCreateEvent): Boolean {
        return event.interaction.command.rootName == "settings"
    }

    /**
     * Handles the `/settings` command with admin permission verification.
     *
     * This method first verifies that the user has Administrator permission before
     * processing any subcommands. Non-admin users receive an error message.
     *
     * For now, this sends a simple acknowledgment. Full subcommand parsing will be
     * implemented after verifying the command registration works correctly.
     *
     * @param event The slash command interaction event
     */
    @ExperimentalTime
    override suspend fun handle(event: ChatInputCommandInteractionCreateEvent) {
        logger.debug { "Processing /settings command" }

        // Defer an ephemeral response first (visible only to caller, required by Discord within 3 seconds)
        val response = event.interaction.deferEphemeralResponse()

        // Get guild ID (null if in DM context)
        val guildIdValue = event.interaction.data.guildId.value

        // Check if command was used in a guild (not DM)
        if (guildIdValue == null) {
            logger.info { "Settings command denied: used in DM by user=${event.interaction.user.id}" }
            response.respond {
                content = "❌ This command can only be used in a server."
            }
            return
        }

        // Convert to Snowflake for permission check  
        // Note: Using toString() as Kotlin flow analysis doesn't recognize the null check
        val guildId = Snowflake(guildIdValue.toString())

        // Verify user has Administrator permission
        if (!isGuildAdmin(event, guildId)) {
            val userId = event.interaction.user.id
            logger.info { "Permission denied for /settings: userId=$userId, guildId=$guildId" }
            response.respond {
                content = "⚠️ This command requires Administrator permission."
            }
            return
        }

        // User is authorized - log and process command
        val timestamp = Clock.System.now()
        logger.info { "SETTINGS_COMMAND: user=${event.interaction.user.id}, guild=$guildId, timestamp=$timestamp" }

        // Route to appropriate subcommand handler
        when (val subcommand = getSubcommandName(event)) {
            "moderator-set" -> handleModeratorSet(event, response)
            "openrouter-key-set" -> handleOpenRouterKeySet(event, response)
            "shadow-channel-set" -> handleShadowChannelSet(event, response)
            else -> handleUnknownSubcommand(event, response, subcommand)
        }

        logger.debug { "Settings command processing completed" }
    }

    /**
     * Handles the moderator-set subcommand.
     *
     * Sets a Discord user as a moderator for the guild with an optional public key.
     *
     * @param event The slash command interaction event
     * @param response The ephemeral response behavior for sending replies
     */
    @ExperimentalTime
    private suspend fun handleModeratorSet(
        event: ChatInputCommandInteractionCreateEvent,
        response: DeferredEphemeralMessageInteractionResponseBehavior
    ) {
        val guildId = event.interaction.data.guildId.value?.toString()
        if (guildId == null) {
            logger.error { "Missing guild ID in moderator-set command" }
            response.respond {
                content = "❌ Failed to set moderator: Guild context missing"
            }
            return
        }

        val params = extractModeratorSetParams(event)
        if (params == null) {
            response.respond {
                content = "❌ Failed to set moderator: Invalid parameters"
            }
            return
        }

        try {
            managerRepository.upsertManager(guildId, params.userId, params.publicKey)

            // Log the successful operation (without sensitive data)
            logger.info {
                "SETTINGS_CHANGE: type=moderator_set, guild=$guildId, moderator=${params.userId}, " +
                        "changedBy=${event.interaction.user.id}, timestamp=${Clock.System.now()}"
            }

            response.respond {
                content = "✅ Moderator set: <@${params.userId}>"
            }
        } catch (e: Exception) {
            logger.error(e) { "Failed to set moderator for guild=$guildId, user=${params.userId}" }
            response.respond {
                content = "❌ Failed to set moderator. Please try again."
            }
        }
    }

    /**
     * Handles the openrouter-key-set subcommand.
     *
     * Configures the OpenRouter API key for LLM classification.
     * The key is automatically encrypted before storage.
     *
     * @param event The slash command interaction event
     * @param response The ephemeral response behavior for sending replies
     */
    @ExperimentalTime
    private suspend fun handleOpenRouterKeySet(
        event: ChatInputCommandInteractionCreateEvent,
        response: DeferredEphemeralMessageInteractionResponseBehavior
    ) {
        val guildId = event.interaction.data.guildId.value?.toString()
        if (guildId == null) {
            logger.error { "Missing guild ID in openrouter-key-set command" }
            response.respond {
                content = "❌ Failed to configure API key: Guild context missing"
            }
            return
        }

        val apiKey = extractOpenRouterKeySetParams(event)
        if (apiKey == null) {
            response.respond {
                content = "❌ Failed to configure API key: Invalid parameters"
            }
            return
        }

        try {
            settingsRepository.upsertSetting(guildId, SettingKeys.OPENROUTER_API_KEY, apiKey)

            // Log the successful operation (without the actual key)
            logger.info {
                "SETTINGS_CHANGE: type=api_key_set, guild=$guildId, setting=OPENROUTER_API_KEY, " +
                        "changedBy=${event.interaction.user.id}, timestamp=${Clock.System.now()}"
            }

            response.respond {
                content = "✅ OpenRouter API key configured"
            }
        } catch (e: Exception) {
            logger.error(e) { "Failed to configure API key for guild=$guildId" }
            response.respond {
                content = "❌ Failed to configure API key. Please try again."
            }
        }
    }

    /**
     * Handles unknown subcommands.
     *
     * This should never happen with proper command registration, but provides
     * a fallback for unexpected cases.
     *
     * @param event The slash command interaction event
     * @param response The ephemeral response behavior for sending replies
     * @param subcommand The unknown subcommand name
     */
    private suspend fun handleUnknownSubcommand(
        event: ChatInputCommandInteractionCreateEvent,
        response: DeferredEphemeralMessageInteractionResponseBehavior,
        subcommand: String?
    ) {
        logger.warn { "Unknown settings subcommand: $subcommand, userId=${event.interaction.user.id}" }
        response.respond {
            content = "❌ Unknown settings subcommand"
        }
    }

    /**
     * Checks if the user executing the command has Administrator permission in the guild.
     *
     * @param event The command interaction event
     * @param guildId The Discord guild ID as Snowflake
     * @return true if the user has Administrator permission, false otherwise
     */
    private suspend fun isGuildAdmin(event: ChatInputCommandInteractionCreateEvent, guildId: Snowflake): Boolean {
        return try {
            // Get the member object from the guild
            val member = event.interaction.user.asMember(guildId)

            // Check if user has Administrator permission
            val permissions = member.getPermissions()
            permissions.contains(Permission.Administrator)
        } catch (e: Exception) {
            logger.error(e) { "Failed to check permissions for user=${event.interaction.user.id}, guild=$guildId" }
            false // Fail closed - deny access on error
        }
    }

    /**
     * Extracts the subcommand name from the Discord interaction.
     *
     * @param event The slash command interaction event
     * @return The subcommand name, or null if no subcommand is present
     */
    private fun getSubcommandName(event: ChatInputCommandInteractionCreateEvent): String? {
        // Check if the command is a SubCommand instance
        val command = event.interaction.command
        if (command is dev.kord.core.entity.interaction.SubCommand) {
            return command.name
        }

        logger.warn { "Command is not a SubCommand: ${command::class.simpleName}" }
        return null
    }

    /**
     * Data class representing parameters for the moderator-set subcommand.
     *
     * @property userId The Discord user ID of the moderator to set
     * @property publicKey The optional cryptographic public key for the moderator
     */
    private data class ModeratorSetParams(
        val userId: String,
        val publicKey: String?
    )

    /**
     * Extracts parameters for the moderator-set subcommand from the Discord interaction.
     *
     * Expected parameters:
     * - user (required): The Discord user to assign as moderator
     * - public-key (optional): Cryptographic public key for the moderator
     *
     * @param event The slash command interaction event
     * @return ModeratorSetParams if extraction succeeds, null if required parameters are missing
     */
    private fun extractModeratorSetParams(event: ChatInputCommandInteractionCreateEvent): ModeratorSetParams? {
        try {
            // Check if the command is a SubCommand instance
            val command = event.interaction.command
            if (command !is dev.kord.core.entity.interaction.SubCommand) {
                logger.error { "Command is not a SubCommand for moderator-set" }
                return null
            }

            // Extract user parameter (required) - should be in users map
            val userEntry = command.users.entries.firstOrNull()
            if (userEntry == null) {
                logger.error { "Missing required 'user' parameter for moderator-set" }
                return null
            }
            val userId = userEntry.value.id.toString()

            // Extract public-key parameter (optional) - should be in strings map
            val publicKey = command.strings["publickey"] // Note: registered as "publickey" in command registrar

            return ModeratorSetParams(userId, publicKey)
        } catch (e: Exception) {
            logger.error(e) { "Failed to extract moderator-set parameters" }
            return null
        }
    }

    /**
     * Extracts the API key parameter for the openrouter-key-set subcommand.
     *
     * Expected parameters:
     * - key (required): The OpenRouter API key (never trimmed or modified)
     *
     * @param event The slash command interaction event
     * @return The API key string if extraction succeeds, null if parameter is missing
     */
    private fun extractOpenRouterKeySetParams(event: ChatInputCommandInteractionCreateEvent): String? {
        try {
            // Check if the command is a SubCommand instance
            val command = event.interaction.command
            if (command !is dev.kord.core.entity.interaction.SubCommand) {
                logger.error { "Command is not a SubCommand for openrouter-key-set" }
                return null
            }

            // Extract key parameter (required) - should be in strings map
            val key = command.strings["key"]
            if (key == null) {
                logger.error { "Missing required 'key' parameter for openrouter-key-set" }
                return null
            }

            // Return key as-is without modification
            return key
        } catch (e: Exception) {
            logger.error(e) { "Failed to extract openrouter-key-set parameters" }
            return null
        }
    }

    /**
     * Handles the shadow-channel-set subcommand.
     *
     * Configures the Discord channel ID for shadow copies of removed scam messages.
     *
     * @param event The slash command interaction event
     * @param response The ephemeral response behavior for sending replies
     */
    @ExperimentalTime
    private suspend fun handleShadowChannelSet(
        event: ChatInputCommandInteractionCreateEvent,
        response: DeferredEphemeralMessageInteractionResponseBehavior
    ) {
        val guildId = event.interaction.data.guildId.value?.toString()
        if (guildId == null) {
            logger.error { "Missing guild ID in shadow-channel-set command" }
            response.respond {
                content = "❌ Failed to configure shadow channel: Guild context missing"
            }
            return
        }

        val channelId = extractShadowChannelSetParams(event)
        if (channelId == null) {
            response.respond {
                content = "❌ Failed to configure shadow channel: Invalid parameters"
            }
            return
        }

        // Validate the channel ID format (Discord Snowflake: 18-19 digits)
        if (!isValidSnowflake(channelId)) {
            response.respond {
                content = "❌ Invalid channel ID format. Must be a valid Discord channel ID."
            }
            return
        }

        settingsRepository.upsertSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID, channelId)

        // Log the successful operation
        logger.info {
            "SETTINGS_CHANGE: type=shadow_channel_set, guild=$guildId, channel=$channelId, " +
                    "changedBy=${event.interaction.user.id}, timestamp=${Clock.System.now()}"
        }

        response.respond {
            content = "✅ Shadow copy channel configured: <#$channelId>"
        }
    }

    /**
     * Extracts the channel ID parameter for the shadow-channel-set subcommand.
     *
     * Expected parameters:
     * - channelid (required): The Discord channel ID for shadow copies
     *
     * @param event The slash command interaction event
     * @return The channel ID string if extraction succeeds, null if parameter is missing
     */
    private fun extractShadowChannelSetParams(event: ChatInputCommandInteractionCreateEvent): String? {
        try {
            // Check if the command is a SubCommand instance
            val command = event.interaction.command
            if (command !is dev.kord.core.entity.interaction.SubCommand) {
                logger.error { "Command is not a SubCommand for shadow-channel-set" }
                return null
            }

            // Extract channel ID parameter (required) - should be in strings map
            val channelId = command.strings["channelid"]
            if (channelId == null) {
                logger.error { "Missing required 'channelid' parameter for shadow-channel-set" }
                return null
            }

            // Return the channel ID as-is
            return channelId
        } catch (e: Exception) {
            logger.error(e) { "Failed to extract shadow-channel-set parameters" }
            return null
        }
    }

    /**
     * Validates if a string matches the Discord Snowflake format.
     * Discord channel IDs are typically 18 or 19 digits long.
     *
     * @param id The ID string to validate
     * @return true if the ID is a valid Discord Snowflake format, false otherwise
     */
    private fun isValidSnowflake(id: String): Boolean {
        return id.all { it.isDigit() } && (id.length == 18 || id.length == 19)
    }
}
