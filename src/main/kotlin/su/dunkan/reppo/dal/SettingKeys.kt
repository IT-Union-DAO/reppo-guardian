package su.dunkan.reppo.dal

/**
 * Constants for commonly used setting keys in the SettingsTable.
 *
 * These keys map to entries in the SettingCodesTable and are used by
 * SettingsRepository for type-safe setting retrieval and storage.
 *
 * Note: These values must match the IDs in SettingCodesTable.
 */
object SettingKeys {
    /**
     * The AI model used for scam classification.
     * Default value: "gpt-4o-mini"
     *
     * Example values:
     * - "gpt-4o"
     * - "gpt-4o-mini"
     * - "claude-3.5-sonnet"
     * - "claude-3-haiku"
     * - "llama-3.1-405b"
     * - "llama-3.1-70b"
     * - "llama-3.1-8b"
     * - "mixtral-8x22b"
     * - "mixtral-8x7b"
     */
    const val AI_MODEL: Long = 1L

    /**
     * The OpenRouter API key for LLM classification.
     *
     * This setting is automatically encrypted/decrypted by SettingsRepository.
     * Stored value should be a valid OpenRouter API key (e.g., "sk_or_...").
     *
     * Security: This key is encrypted at rest using AES-256-GCM.
     */
    const val OPENROUTER_API_KEY: Long = 2L

    /**
     * The Discord channel ID for shadow copies of removed scam messages.
     *
     * This setting stores the channel ID where removed scam messages are copied
     * for audit and review purposes. Value should be a valid Discord channel ID
     * as a string (e.g., "123456789012345678").
     *
     * Note: Channel IDs are not encrypted as they are not considered sensitive data.
     */
    const val SHADOW_CHANNEL_ID: Long = 3L

    /**
     * The LLM model to use for message evaluation.
     * This setting allows guilds to configure which model they want to use.
     */
    const val LLM_MODEL: Long = 4L
}
