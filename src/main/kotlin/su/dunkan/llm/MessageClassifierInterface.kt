package su.dunkan.llm

import su.dunkan.model.MessageClassification
import su.dunkan.model.ScamVerdict

/**
 * Common interface for all LLM classifiers.
 * Allows switching between original and Koog implementations.
 */
interface MessageClassifierInterface {
    /**
     * Classifies a Discord message and returns classification result.
     */
    suspend fun classifyMessage(message: String): MessageClassification
}