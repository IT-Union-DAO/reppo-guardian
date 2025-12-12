package su.dunkan._llm

import su.dunkan._model.MessageClassification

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