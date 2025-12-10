package su.dunkan.config

/**
 * Discord-specific configuration settings.
 * Contains all Discord bot related configuration properties.
 */
data class DiscordConfiguration(
    /**
     * Discord bot token for authentication.
     * Required for bot to connect to Discord API.
     */
    val botToken: String = "",
    
    /**
     * Channel ID for shadow copy storage.
     * Messages flagged as potential scams will be copied here for moderator review.
     */
    val shadowCopyChannelId: String? = null,
    
    /**
     * Whether to use Koog classifier for message classification.
     * If false, falls back to legacy LLM classifier.
     */
    val useKoogClassifier: Boolean = false,
    
    /**
     * Maximum number of messages to process per batch.
     * Helps prevent rate limiting and performance issues.
     */
    val maxMessagesPerBatch: Int = 100,
    
    /**
     * Timeout in milliseconds for Discord API operations.
     */
    val apiTimeout: Long = 30000,
    
    /**
     * Whether to enable debug logging for Discord operations.
     */
    val enableDebugLogging: Boolean = false
) {
    /**
     * Validates the Discord configuration.
     * @throws ConfigurationException if configuration is invalid
     */
    fun validate() {
        if (botToken.isBlank()) {
            throw ConfigurationException("Discord bot token cannot be blank")
        }
        
        if (maxMessagesPerBatch <= 0) {
            throw ConfigurationException("Max messages per batch must be positive")
        }
        
        if (apiTimeout <= 0) {
            throw ConfigurationException("API timeout must be positive")
        }
        
        shadowCopyChannelId?.let { channelId ->
            if (channelId.isBlank()) {
                throw ConfigurationException("Shadow copy channel ID cannot be blank if provided")
            }
            // Basic Discord snowflake ID validation (should be numeric)
            if (!channelId.matches(Regex("^\\d+$"))) {
                throw ConfigurationException("Shadow copy channel ID must be a valid Discord snowflake ID")
            }
        }
    }
    
    /**
     * Checks if the configuration is complete and valid for production use.
     */
    fun isProductionReady(): Boolean {
        return try {
            validate()
            botToken.isNotBlank() && shadowCopyChannelId != null
        } catch (e: Exception) {
            false
        }
    }
    
    companion object {
        /**
         * Creates default Discord configuration.
         */
        fun defaults(): DiscordConfiguration = DiscordConfiguration()
        
        /**
         * Creates configuration for testing purposes.
         */
        fun forTesting(): DiscordConfiguration = DiscordConfiguration(
            botToken = "test-token",
            shadowCopyChannelId = "123456789",
            useKoogClassifier = true,
            maxMessagesPerBatch = 10,
            apiTimeout = 5000,
            enableDebugLogging = true
        )
    }
}