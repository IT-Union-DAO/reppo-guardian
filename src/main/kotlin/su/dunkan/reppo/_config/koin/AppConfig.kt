package su.dunkan._config.koin

/**
 * Main application configuration container.
 * Groups all configuration into logical sections.
 */
data class AppConfig(
    val discord: DiscordConfig,
    val llm: LLMConfig,
    val logging: LoggingConfig,
    val bot: BotConfig
)

/**
 * Discord-specific configuration.
 */
data class DiscordConfig(
    val botToken: String,
    val shadowCopyChannelId: String?
)

/**
 * LLM-specific configuration for AI classifiers.
 */
data class LLMConfig(
    val openRouterApiKey: String,
    val openRouterBaseUrl: String = "https://openrouter.ai/api/v1",
    val modelName: String = "mistralai/mistral-nemo"
)

/**
 * Logging-specific configuration.
 */
data class LoggingConfig(
    val datasetPath: String = "dataset",
    val logLevel: String = "INFO",
    val enableJsonLogging: Boolean = true
)

/**
 * Bot behavior configuration.
 */
data class BotConfig(
    val useKoogClassifier: Boolean = false
)