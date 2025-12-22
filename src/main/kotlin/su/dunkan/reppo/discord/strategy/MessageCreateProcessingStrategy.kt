package su.dunkan.reppo.discord.strategy

import dev.kord.common.entity.InteractionType
import dev.kord.core.event.message.MessageCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.evaluation.MessageEvaluator
import su.dunkan.reppo.evaluation.ScamVerdict
import su.dunkan.reppo.shadow.ShadowCopyHandler

private val logger = KotlinLogging.logger { }

/**
 * MessageCreateProcessingStrategy handles Discord message create events.
 *
 * This strategy processes incoming messages for scam detection and removal.
 */
@Single
class MessageCreateProcessingStrategy(
    private val messageEvaluator: MessageEvaluator,
    private val shadowCopyHandler: ShadowCopyHandler
) : ProcessingStrategy<MessageCreateEvent> {
    
    override fun canHandle(event: MessageCreateEvent): Boolean {
        // This strategy handles all message create events
        return true
    }
    
    override suspend fun process(event: MessageCreateEvent) {
        val message = event.message
        val kord = event.kord
        
        // Skip if message is from a bot (including this bot) to avoid loops
        if (message.author?.isBot == true) {
            logger.debug { "Skipping message from bot: ${message.author?.username}" }
            return
        }

        if (message.interaction?.data?.type == InteractionType.ApplicationCommand) {
            logger.debug { "Skipping bot interaction command: ${message.data.content}" }
            return
        }

        if (message.data.content.isBlank()) {
            logger.debug { "Skipping empty message from user: ${message.author?.username}" }
            return
        }

        // Skip if message is not in a guild (DMs)
        val guild = message.getGuildOrNull()
        if (guild == null) {
            logger.debug { "Skipping DM message from ${message.author?.username}" }
            return
        }

        logger.debug { "Processing message: id=${message.id}, author=${message.author?.username}" }

        // Evaluate the message using the LLM
        val evaluationResult = messageEvaluator.evaluate(guild.id.toString(), message.data.content)

        // Check if the message was flagged as SCAM
        if (evaluationResult.verdict == ScamVerdict.SCAM) {
            logger.info { "SCAM_REMOVED: message=${message.id}, channel=${message.channelId}, verdict=SCAM" }
            shadowCopyHandler.createShadowCopy(kord, message, evaluationResult, guild.id.toString())

            // Delete the original message from the channel
            message.delete("Scam message detected and removed by Reppo Guardian")
        } else {
            logger.debug { "Message evaluated as ${evaluationResult.verdict}, no action taken: id=${message.id}" }
        }
    }
}