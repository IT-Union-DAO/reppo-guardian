package su.dunkan.model

/**
 * Represents the result of message classification.
 */
data class MessageClassification(
    val verdict: ScamVerdict,
    val prompt: String,
    val rawResponse: String,
    val modelName: String,
    val latencyMs: Long
)