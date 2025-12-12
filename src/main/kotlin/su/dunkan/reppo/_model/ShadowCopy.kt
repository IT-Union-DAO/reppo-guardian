package su.dunkan._model

/**
 * Represents a shadow copy of a removed message for moderator review.
 * Follows the YAML structure specified in README.md.
 */
data class ShadowCopy(
    val originalUser: String,
    val originalMessageId: String,
    val originalChannel: String,
    val text: String,
    val attachments: List<String>,
    val llmVerdict: String,
    val timestamp: String
) {
    /**
     * Converts shadow copy to YAML format for Discord message posting.
     */
    fun toYaml(): String {
        return buildString {
            appendLine("# [SHADOW COPY]")
            appendLine("OriginalUser: $originalUser")
            appendLine("OriginalMessageId: $originalMessageId")
            appendLine("OriginalChannel: $originalChannel")
            appendLine("Text: \"$text\"")
            appendLine("Attachments: $attachments")
            appendLine("LLM Verdict: $llmVerdict")
            appendLine("Timestamp: $timestamp")
        }
    }
}