package su.dunkan._model

/**
 * Represents the classification verdict for a Discord message.
 * Used by LLM classifier to determine message handling.
 */
enum class ScamVerdict {
    SCAM,
    SAFE,
    UNSURE
}