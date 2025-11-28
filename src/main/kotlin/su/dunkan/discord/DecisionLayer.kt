package su.dunkan.discord

import dev.kord.core.entity.Message
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.llm.MessageClassification
import su.dunkan.model.ScamVerdict

private val logger = KotlinLogging.logger {}

/**
 * Decision layer that determines actions based on LLM classification.
 * Implements the decision matrix from README.md.
 */
class DecisionLayer {
    
    /**
     * Determines the required action based on LLM verdict.
     * 
     * @param classification The LLM classification result
     * @return Action to take (DELETE, IGNORE, SHADOW_DELETE)
     */
    fun determineAction(classification: MessageClassification): BotAction {
        return when (classification.verdict) {
            ScamVerdict.SAFE -> BotAction.IGNORE
            ScamVerdict.SCAM -> BotAction.SHADOW_DELETE
            ScamVerdict.UNSURE -> BotAction.SHADOW_DELETE
        }
    }

    /**
     * Checks if message should be deleted from public view.
     */
    fun shouldDeleteMessage(verdict: ScamVerdict): Boolean {
        return verdict == ScamVerdict.SCAM || verdict == ScamVerdict.UNSURE
    }

    /**
     * Checks if shadow copy should be created.
     */
    fun shouldCreateShadowCopy(verdict: ScamVerdict): Boolean {
        return verdict == ScamVerdict.SCAM || verdict == ScamVerdict.UNSURE
    }

    /**
     * Executes the determined action on a message.
     */
    suspend fun executeAction(
        message: Message,
        classification: MessageClassification,
        action: BotAction
    ): ActionResult {
        return try {
            when (action) {
                BotAction.IGNORE -> {
                    logger.debug { "Ignoring message from ${message.author?.username}" }
                    ActionResult.Success("Message ignored")
                }
                
                BotAction.SHADOW_DELETE -> {
                    logger.info { "Shadow deleting message from ${message.author?.username}" }
                    message.delete("Content flagged by moderation system")
                    ActionResult.Success("Message shadow deleted")
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Failed to execute action: ${e.message}" }
            ActionResult.Error("Action execution failed: ${e.message}")
        }
    }
}

/**
 * Represents possible bot actions.
 */
enum class BotAction {
    IGNORE,
    SHADOW_DELETE
}

/**
 * Represents result of action execution.
 */
sealed class ActionResult {
    data class Success(val message: String) : ActionResult()
    data class Error(val message: String) : ActionResult()
}