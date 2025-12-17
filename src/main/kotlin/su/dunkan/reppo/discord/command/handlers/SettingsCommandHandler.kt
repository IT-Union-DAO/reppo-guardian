package su.dunkan.reppo.discord.command.handlers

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
 * - `/settings moderator-set <@user> [publicKey]` - Assign a Discord user as moderator
 * - `/settings openrouter-key-set <key>` - Configure OpenRouter API key
 *
 * All responses are sent as ephemeral messages (visible only to the command caller).
 * Configuration changes are logged for audit trail.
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
     * Handles the `/settings` command with placeholder subcommand support.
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

        // Log that we received the settings command
        logger.info { "Settings command invoked by user: ${event.interaction.user.id}" }

        // Log audit entry
        val timestamp = Instant.now()
        logger.info { "SETTINGS_COMMAND: user=${event.interaction.user.id}, timestamp=$timestamp" }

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
}
