package su.dunkan.reppo.evaluation

/**
 * Represents the verdict from the LLM evaluation of a Discord message.
 *
 * Possible verdicts:
 * - SCAM: The message is clearly scam, spam, phishing, or malicious
 * - SAFE: The message is legitimate and safe
 * - UNSURE: The LLM could not determine with confidence
 */
enum class ScamVerdict {
    /**
     * The message is clearly scam, spam, phishing, or malicious.
     */
    SCAM,

    /**
     * The message is legitimate and safe.
     */
    SAFE,

    /**
     * The LLM could not determine with confidence if the message is safe or scam.
     */
    UNSURE
}