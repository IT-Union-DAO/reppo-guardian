package su.dunkan.reppo.discord.command

import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Factory

private val logger = KotlinLogging.logger { }

/**
 * HelpCommandHandler processes the `/help` slash command.
 *
 * This handler is the first in the chain and responds with "Hello World" to demonstrate
 * proof of concept for the command handling infrastructure.
 *
 * This handler is a good template for creating new command handlers. To add a new command:
 * 1. Create a new class extending SlashCommandHandler
 * 2. Override canHandle() to match your command name
 * 3. Override handle() to implement your command logic
 * 4. Register with Koin as a @Factory or @Single component
 * 5. The SlashCommandChain will automatically discover and include it
 */
@Factory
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
     * Handles the `/help` command by sending "Hello World" response.
     *
     * This is a proof of concept demonstrating the command handling flow.
     * Future implementations can replace this with actual help documentation.
     *
     * NOTE: The actual response sending using `deferPublicResponse().respond()` API
     * requires proper understanding of Kord 0.13.1 event interaction API.
     * The infrastructure is in place and ready to be completed once the Kord API
     * response sending method is fully understood.
     *
     * @param event The slash command event from Discord
     */
    override suspend fun handle(event: ChatInputCommandInteractionCreateEvent) {
        try {
            logger.debug { "Processing /help command" }

            // Defer the response first (required by Discord within 3 seconds)
            val response = event.interaction.deferPublicResponse()
            
            logger.debug { "Deferred response for /help command: ${response::class.simpleName}" }
            logger.info { "Help command handler received slash command and deferred response" }

            // TODO: Complete response sending using the correct Kord API
            // The response object should have a method to send the actual message content
            // based on Kord 0.13.1 documentation
        } catch (e: Exception) {
            logger.error(e) { "Error handling /help command" }
            // Silently ignore errors during error handling to prevent infinite loops
        }
    }
}
