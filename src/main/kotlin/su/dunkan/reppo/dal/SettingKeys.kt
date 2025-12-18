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
     * Default value: "xiaomi/mimo-v2-flash:free"
     *
     * Example values:
     * - "xiaomi/mimo-v2-flash:free"
     * - "gpt-4-turbo"
     * - "claude-3-opus"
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
}
