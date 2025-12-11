# Design: Replace System.getenv with Koin Configuration Injection

## Architecture Overview

This design introduces a centralized configuration system using Koin dependency injection to replace scattered `System.getenv` calls throughout the codebase.

## Configuration Architecture

### 1. Configuration Data Classes

Configuration will be organized into logical groups, each with its own data class:

```kotlin
// Main configuration container
data class AppConfig(
    val discord: DiscordConfig,
    val llm: LLMConfig,
    val logging: LoggingConfig,
    val bot: BotConfig
)

// Discord-specific configuration
data class DiscordConfig(
    val botToken: String,
    val shadowCopyChannelId: String?
)

// LLM-specific configuration
data class LLMConfig(
    val openRouterApiKey: String,
    val openRouterBaseUrl: String = "https://openrouter.ai/api/v1",
    val modelName: String = "mistralai/mistral-nemo"
)

// Logging-specific configuration
data class LoggingConfig(
    val datasetPath: String = "dataset",
    val logLevel: String = "INFO",
    val enableJsonLogging: Boolean = true
)

// Bot behavior configuration
data class BotConfig(
    val useKoogClassifier: Boolean = false
)
```

### 2. Configuration Provider

A centralized provider that loads configuration from multiple sources:

```kotlin
class ConfigurationProvider {
    fun loadConfig(): AppConfig {
        return AppConfig(
            discord = DiscordConfig(
                botToken = getEnvVar("DISCORD_BOT_TOKEN"),
                shadowCopyChannelId = getEnvVar("SHADOW_COPY_CHANNEL_ID")
            ),
            llm = LLMConfig(
                openRouterApiKey = getEnvVar("OPENROUTER_API_KEY"),
                openRouterBaseUrl = getEnvVar("OPENROUTER_BASE_URL") ?: "https://openrouter.ai/api/v1"
            ),
            logging = LoggingConfig(
                datasetPath = getEnvVar("DATASET_PATH") ?: "dataset"
            ),
            bot = BotConfig(
                useKoogClassifier = getEnvVar("USE_KOOG_CLASSIFIER")?.toBoolean() ?: false
            )
        )
    }
    
    private fun getEnvVar(name: String): String {
        return System.getenv(name) ?: error("Required environment variable $name not set")
    }
}
```

### 3. Koin Module

Koin module to provide configuration and configured components:

```kotlin
val configurationModule = module {
    single<ConfigurationProvider> { ConfigurationProvider() }
    single<AppConfig> { get<ConfigurationProvider>().loadConfig() }
    
    // Configure components with injected configuration
    single<JsonlLogger> { JsonlLogger(get<AppConfig>().logging) }
    single<LLMClassifier> { LLMClassifier(get<AppConfig>().llm) }
    single<KoogLLMClassifier> { KoogLLMClassifier(get<AppConfig>().llm) }
}
```

## Component Updates

### 1. LLMClassifier

Before:
```kotlin
val apiKey = System.getenv("OPENROUTER_API_KEY") ?: error("OPENROUTER_API_KEY not set")
val baseUrl = System.getenv("OPENROUTER_BASE_URL") ?: "https://openrouter.ai/api/v1"
```

After:
```kotlin
class LLMClassifier(private val config: LLMConfig) {
    private val apiKey = config.openRouterApiKey
    private val baseUrl = config.openRouterBaseUrl
}
```

### 2. JsonlLogger

Before:
```kotlin
private val datasetPath = System.getenv("DATASET_PATH") ?: "dataset"
```

After:
```kotlin
class JsonlLogger(private val config: LoggingConfig) {
    private val datasetPath = config.datasetPath
}
```

### 3. DiscordBot

Before:
```kotlin
private val useKoogClassifier = System.getenv("USE_KOOG_CLASSIFIER")?.toBoolean() ?: false
```

After:
```kotlin
class DiscordBot(
    private val config: AppConfig,
    // ... other dependencies
) {
    private val useKoogClassifier = config.bot.useKoogClassifier
}
```

## Integration Points

### 1. Application Startup

```kotlin
fun main(args: Array<String>) = runBlocking {
    // Initialize Koin
    startKoin {
        modules(configurationModule)
    }
    
    // Get configured components
    val discordBot: DiscordBot by inject()
    val botManager = DiscordBotManager(discordBot, settingsManager)
    
    botManager.start()
}
```

### 2. SettingsManager Integration

The existing SettingsManager will be enhanced to work with the new configuration system:

```kotlin
class SettingsManager(
    private val appConfig: AppConfig,
    private val settingsFilePath: String = "settings.json"
) {
    fun getShadowCopyChannelId(): String? {
        val settings = getSettings()
        return settings.shadowCopy.channelId ?: appConfig.discord.shadowCopyChannelId
    }
}
```

## Migration Strategy

### Phase 1: Infrastructure
1. Add Koin dependencies
2. Create configuration data classes
3. Implement ConfigurationProvider
4. Create Koin module

### Phase 2: Component Migration
1. Update LLMClassifier
2. Update KoogLLMClassifier
3. Update JsonlLogger
4. Update DiscordBot
5. Update Application.kt

### Phase 3: Cleanup
1. Remove System.getenv calls from SettingsManager
2. Update tests
3. Update documentation

## Testing Strategy

### Unit Tests
- Mock configuration for component testing
- Test configuration loading logic
- Test default value handling

### Integration Tests
- Test full application startup with configuration
- Test environment variable loading
- Test configuration validation

## Error Handling

### Missing Required Configuration
- Clear error messages for missing required environment variables
- Graceful startup failure with helpful error information

### Invalid Configuration
- Type validation for boolean values
- URL validation for API endpoints
- Path validation for file system paths

## Benefits Achieved

1. **Testability**: Components can be tested with mock configurations
2. **Type Safety**: All configuration properties are strongly typed
3. **Centralization**: All configuration logic in one place
4. **Flexibility**: Easy to add new configuration sources
5. **Maintainability**: Clear separation of configuration concerns