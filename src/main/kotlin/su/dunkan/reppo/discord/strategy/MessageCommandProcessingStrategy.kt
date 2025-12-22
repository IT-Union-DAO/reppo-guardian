package su.dunkan.reppo.discord.strategy

import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.command.handlers.MessageCommandHandler

private val logger = KotlinLogging.logger { }

/**
 * MessageCommandProcessingStrategy handles Discord message command events.
 *
 * This strategy routes message commands to the appropriate handlers
 * through the MessageCommandHandler chain.
 */
@Single
class MessageCommandProcessingStrategy(
    private val handlers: List<MessageCommandHandler>
) : ProcessingStrategy<MessageCommandInteractionCreateEvent> {
    
    override fun canHandle(event: MessageCommandInteractionCreateEvent): Boolean {
        // This strategy handles all message command events
        return true
    }
    
    override suspend fun process(event: MessageCommandInteractionCreateEvent) {
        val commandName = event.interaction.invokedCommandName
        logger.debug { "Processing message command event: $commandName" }
        
        // Iterate through handlers to find one that can handle this command
        for (handler in handlers) {
            if (handler.canHandle(event)) {
                logger.debug { "Handler matched for message command: $commandName" }
                handler.handle(event)
                return
            }
        }
        
        // If no handler matched, send a default response
        logger.debug { "No handler found for message command: $commandName" }
        event.interaction.respondEphemeral {
            content = "Unknown message command: $commandName"
        }
    }
}