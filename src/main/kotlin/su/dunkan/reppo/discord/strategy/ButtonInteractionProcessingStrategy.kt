package su.dunkan.reppo.discord.strategy

import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.command.handlers.ButtonInteractionHandler

private val logger = KotlinLogging.logger { }

/**
 * ButtonInteractionProcessingStrategy handles Discord button interaction events.
 *
 * This strategy processes button clicks for SAFE/SCAM selections and other
 * interactive components.
 */
@Single
class ButtonInteractionProcessingStrategy(
    private val buttonInteractionHandler: ButtonInteractionHandler
) : ProcessingStrategy<ButtonInteractionCreateEvent> {
    
    override fun canHandle(event: ButtonInteractionCreateEvent): Boolean {
        // Delegate to the button interaction handler's canHandle method
        return buttonInteractionHandler.canHandle(event)
    }
    
    override suspend fun process(event: ButtonInteractionCreateEvent) {
        logger.debug { "Processing button interaction event: ${event.interaction.componentId}" }
        buttonInteractionHandler.handle(event)
    }
}