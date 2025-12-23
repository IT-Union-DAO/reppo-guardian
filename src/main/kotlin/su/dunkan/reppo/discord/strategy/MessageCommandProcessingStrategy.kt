package su.dunkan.reppo.discord.strategy

import dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.command.handlers.MessageCommandChain

private val logger = KotlinLogging.logger { }

/**
 * MessageCommandProcessingStrategy handles Discord message command events.
 *
 * This strategy routes message commands to the appropriate handlers
 * through the MessageCommandChain.
 */
@Single
class MessageCommandProcessingStrategy(
    private val messageCommandChain: MessageCommandChain
) : ProcessingStrategy<MessageCommandInteractionCreateEvent> {
    
    override fun canHandle(event: MessageCommandInteractionCreateEvent): Boolean {
        // This strategy handles all message command events
        return true
    }
    
    override suspend fun process(event: MessageCommandInteractionCreateEvent) {
        logger.debug { "Processing message command event: ${event.interaction.command.name}" }
        messageCommandChain.processCommand(event)
    }
}