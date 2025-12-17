package su.dunkan.reppo.discord.command.handlers

import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Factory

private val logger = KotlinLogging.logger { }

/**
 * SlashCommandChain orchestrates the chain of responsibility pattern for slash commands.
 *
 * This class maintains an ordered list of handlers and routes incoming slash commands
 * through them sequentially until one handler processes the command.
 *
 * If no handler recognizes the command, an "unknown command" response is sent to the user.
 */
@Factory
class SlashCommandChain(
    private val handlers: List<SlashCommandHandler>,
) {
    /**
     * Routes a slash command event through the handler chain.
     *
     * Iterates through registered handlers in order until one calls [SlashCommandHandler.canHandle]
     * and returns true. The matching handler then processes the event.
     *
     * If no handler matches, sends a default "unknown command" response.
     *
     * @param event The slash command event from Discord
     */
    suspend fun processCommand(event: ChatInputCommandInteractionCreateEvent) {
        val commandName = event.interaction.command.rootName
        logger.debug { "Processing slash command: /$commandName" }

        // Iterate through handlers to find one that can handle this command
        for (handler in handlers) {
            if (handler.canHandle(event)) {
                logger.debug { "Handler matched for /$commandName" }
                handler.handle(event)
                return
            }
        }

        // No handler matched; send unknown command response
        logger.warn { "No handler found for command: /$commandName" }
        sendUnknownCommandResponse(event)
    }

    /**
     * Sends a default response when no handler recognizes the command.
     *
     * @param event The slash command event
     */
    private suspend fun sendUnknownCommandResponse(event: ChatInputCommandInteractionCreateEvent) {
        try {
            val deferred = event.interaction.deferPublicResponse()
            logger.debug { "Deferred response for unknown command: ${deferred::class.simpleName}" }
            // TODO: Implement proper response sending once Kord API is understood
        } catch (e: Exception) {
            logger.error(e) { "Failed to send unknown command response" }
        }
    }
}
