package su.dunkan._config.koin

import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Centralized configuration provider that loads configuration from environment variables.
 * Provides clear error messages for missing required variables and sensible defaults for optional ones.
 */
class ConfigurationProvider {
    
    /**
     * Loads application configuration from environment variables.
     * @return AppConfig with all configuration values
     * @throws IllegalStateException if required environment variables are missing
     */
    fun loadConfig(): AppConfig {
        logger.info { "Loading configuration from environment variables..." }
        
        return AppConfig(
            discord = DiscordConfig(
                botToken = getRequiredEnvVar("DISCORD_BOT_TOKEN"),
                shadowCopyChannelId = getOptionalEnvVar("SHADOW_COPY_CHANNEL_ID")
            ),
            llm = LLMConfig(
                openRouterApiKey = getRequiredEnvVar("OPENROUTER_API_KEY"),
                openRouterBaseUrl = getOptionalEnvVar("OPENROUTER_BASE_URL") ?: "https://openrouter.ai/api/v1",
                modelName = getOptionalEnvVar("OPENROUTER_MODEL") ?: "mistralai/mistral-nemo"
            ),
            logging = LoggingConfig(
                datasetPath = getOptionalEnvVar("DATASET_PATH") ?: "dataset",
                logLevel = getOptionalEnvVar("LOG_LEVEL") ?: "INFO",
                enableJsonLogging = getOptionalEnvVar("ENABLE_JSON_LOGGING")?.toBoolean() ?: true
            ),
            bot = BotConfig(
                useKoogClassifier = getOptionalEnvVar("USE_KOOG_CLASSIFIER")?.toBoolean() ?: false
            )
        ).also {
            logger.info { "Configuration loaded successfully" }
            logger.debug { "Configuration details: $it" }
        }
    }
    
    /**
     * Gets a required environment variable.
     * @param name Environment variable name
     * @return The environment variable value
     * @throws IllegalStateException if the variable is not set
     */
    private fun getRequiredEnvVar(name: String): String {
        return System.getenv(name) ?: run {
            val errorMessage = "Required environment variable '$name' is not set. " +
                              "Please set it before starting the application."
            logger.error { errorMessage }
            throw IllegalStateException(errorMessage)
        }
    }
    
    /**
     * Gets an optional environment variable.
     * @param name Environment variable name
     * @return The environment variable value or null if not set
     */
    private fun getOptionalEnvVar(name: String): String? {
        return System.getenv(name).also { value ->
            if (value == null) {
                logger.debug { "Optional environment variable '$name' not set, using default value" }
            } else {
                logger.debug { "Environment variable '$name' = '$value'" }
            }
        }
    }
    
    /**
     * Validates the loaded configuration.
     * @param config The configuration to validate
     * @return true if configuration is valid, false otherwise
     */
    fun validateConfig(config: AppConfig): Boolean {
        logger.info { "Validating configuration..." }
        
        val validations = listOf(
            "DISCORD_BOT_TOKEN" to config.discord.botToken.isNotBlank(),
            "OPENROUTER_API_KEY" to config.llm.openRouterApiKey.isNotBlank(),
            "OPENROUTER_BASE_URL" to config.llm.openRouterBaseUrl.isNotBlank(),
            "DATASET_PATH" to config.logging.datasetPath.isNotBlank()
        )
        
        val failedValidations = validations.filter { !it.second }
        
        if (failedValidations.isNotEmpty()) {
            val errorMessage = "Configuration validation failed for: " +
                              failedValidations.joinToString { it.first }
            logger.error { errorMessage }
            return false
        }
        
        logger.info { "Configuration validation passed" }
        return true
    }
}