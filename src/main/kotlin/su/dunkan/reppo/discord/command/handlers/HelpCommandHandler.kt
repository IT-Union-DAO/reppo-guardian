package su.dunkan.reppo.discord.command.handlers

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single

private val logger = KotlinLogging.logger { }

/**
 * HelpCommandHandler processes the `/help` slash command.
 *
 * This handler sends a welcome message and brief command instructions as an ephemeral response
 * visible only to the command caller. The response is sent within Discord's 3-second requirement.
 *
 * This handler is a good template for creating new command handlers. To add a new command:
 * 1. Create a new class extending SlashCommandHandler
 * 2. Override canHandle() to match your command name
 * 3. Override handle() to implement your command logic
 * 4. Register with Koin as a @Single component (not @Factory)
 * 5. The SlashCommandChain will automatically discover and include it
 */
@Single
class HelpCommandHandler : SlashCommandHandler {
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
     *
     * @param event The slash command event from Discord
     */
    override suspend fun handle(event: ChatInputCommandInteractionCreateEvent) {
        logger.debug { "Processing /help command" }

        // Defer an ephemeral response (visible only to caller, required by Discord within 3 seconds)
        val response = event.interaction.deferEphemeralResponse()

        logger.debug { "Deferred ephemeral response for /help command" }

        // Log help command execution
        logger.info { "Help command executed by user: ${event.interaction.user.id}" }

        // Build and send welcome message with bot purpose and command instructions
        response.respond {
            content = """
                **Welcome to Reppo Guardian** 👋
                
                An intelligent Discord anti-scam bot that detects and removes scam messages while preserving them for moderator review.
                
                **Available Commands:**
                • `/help` - Show this welcome message and command instructions
                • `/settings moderator-set <@user> [publicKey]` - Set moderator for the guild
                • `/settings openrouter-key-set <key>` - Configure OpenRouter API key
                
                **For more information**, contact your server administrators.
            """.trimIndent()
        }

        logger.debug { "Help command response sent" }
    }
}
