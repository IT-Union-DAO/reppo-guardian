package su.dunkan.config

/**
 * LLM provider configuration settings.
 * Contains all LLM classification related configuration properties.
 */
data class LLMConfiguration(
    /**
     * LLM provider name (e.g., "openrouter", "openai", "anthropic").
     */
    val provider: String = "openrouter",
    
    /**
     * Model name to use for classification.
     * Examples: "mistralai/mistral-nemo", "gpt-4", "claude-3-sonnet"
     */
    val model: String = "mistralai/mistral-nemo",
    
    /**
     * API key for LLM provider authentication.
     */
    val apiKey: String = "",
    
    /**
     * Base URL for LLM provider API.
     */
    val baseUrl: String = "https://openrouter.ai/api/v1",
    
    /**
     * Maximum tokens to generate in response.
     */
    val maxTokens: Int = 100,
    
    /**
     * Temperature for response generation (0.0 to 1.0).
     * Lower values make responses more deterministic.
     */
    val temperature: Double = 0.1,
    
    /**
     * Timeout in milliseconds for LLM API calls.
     */
    val apiTimeout: Long = 30000,
    
    /**
     * Maximum number of retry attempts for failed API calls.
     */
    val maxRetries: Int = 3,
    
    /**
     * Delay between retry attempts in milliseconds.
     */
    val retryDelay: Long = 1000
) {
    /**
     * Validates the LLM configuration.
     * @throws ConfigurationException if configuration is invalid
     */
    fun validate() {
        if (provider.isBlank()) {
            throw ConfigurationException("LLM provider cannot be blank")
        }
        
        if (model.isBlank()) {
            throw ConfigurationException("LLM model cannot be blank")
        }
        
        if (apiKey.isBlank()) {
            throw ConfigurationException("LLM API key cannot be blank")
        }
        
        if (baseUrl.isBlank()) {
            throw ConfigurationException("LLM base URL cannot be blank")
        }
        
        if (maxTokens <= 0) {
            throw ConfigurationException("Max tokens must be positive")
        }
        
        if (temperature < 0.0 || temperature > 1.0) {
            throw ConfigurationException("Temperature must be between 0.0 and 1.0")
        }
        
        if (apiTimeout <= 0) {
            throw ConfigurationException("API timeout must be positive")
        }
        
        if (maxRetries < 0) {
            throw ConfigurationException("Max retries cannot be negative")
        }
        
        if (retryDelay < 0) {
            throw ConfigurationException("Retry delay cannot be negative")
        }
        
        // Validate URL format
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            throw ConfigurationException("Base URL must start with http:// or https://")
        }
    }
    
    /**
     * Checks if the configuration is complete and valid for production use.
     */
    fun isProductionReady(): Boolean {
        return try {
            validate()
            apiKey.isNotBlank()
        } catch (e: Exception) {
            false
        }
    }
    
    companion object {
        /**
         * Creates default LLM configuration.
         */
        fun defaults(): LLMConfiguration = LLMConfiguration()
        
        /**
         * Creates configuration for testing purposes.
         */
        fun forTesting(): LLMConfiguration = LLMConfiguration(
            provider = "test-provider",
            model = "test-model",
            apiKey = "test-api-key",
            baseUrl = "https://test-api.example.com",
            maxTokens = 50,
            temperature = 0.0,
            apiTimeout = 5000,
            maxRetries = 1,
            retryDelay = 100
        )
    }
}