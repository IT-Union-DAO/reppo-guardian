package su.dunkan.reppo.discord.command.handlers

import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import java.time.Instant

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
class SettingsCommandHandler : SlashCommandHandler {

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
        val timestamp = Instant.now()
        logger.info { "SETTINGS_COMMAND: user=${event.interaction.user.id}, guild=$guildId, timestamp=$timestamp" }

        // Send response acknowledging the command
        response.respond {
            content = """
                ⚙️ **Settings Command Received**
                
                Available subcommands:
                • `/settings moderator-set <@user> [publicKey]` - Set moderator for the guild
                • `/settings openrouter-key-set <key>` - Configure OpenRouter API key
                
                _Note: This is a placeholder implementation. Full subcommand handling is being implemented._
            """.trimIndent()
        }

        logger.debug { "Settings command response sent" }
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
}
