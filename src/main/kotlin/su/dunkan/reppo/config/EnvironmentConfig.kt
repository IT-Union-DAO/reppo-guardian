package su.dunkan.reppo.config

import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.component.KoinComponent

/**
 * Centralized configuration for environment variables with proper defaults and validation.
 * 
 * This class provides a single point of access for all environment variables used by the application,
 * with clear documentation of required vs optional variables and their expected formats.
 */
@Module
@Single
class EnvironmentConfig : KoinComponent {
    
    /**
     * Discord bot token for authentication with Discord API.
     * 
     * Required: Yes
     * Format: Standard Discord bot token
     * Environment variable: DISCORD_BOT_TOKEN
     */
    val discordBotToken: String? = System.getenv("DISCORD_BOT_TOKEN")
    
    /**
     * Channel ID for shadow copies of detected scam messages.
     * 
     * Required: Yes (can be configured per-guild via settings)
     * Format: Discord Snowflake ID
     * Environment variable: SHADOW_COPY_CHANNEL_ID
     * Note: This is a fallback/default value. Guild-specific values are stored in settings.
     */
    val shadowCopyChannelId: String? = System.getenv("SHADOW_COPY_CHANNEL_ID")
    
    /**
     * OpenRouter API key for LLM access.
     * 
     * Required: Yes
     * Format: Standard API key
     * Environment variable: OPENROUTER_API_KEY
     */
    val openRouterApiKey: String? = System.getenv("OPENROUTER_API_KEY")
    
    /**
     * Base URL for OpenRouter API.
     * 
     * Required: No
     * Default: https://openrouter.ai/api/v1
     * Environment variable: OPENROUTER_BASE_URL
     */
    val openRouterBaseUrl: String = System.getenv("OPENROUTER_BASE_URL") ?: "https://openrouter.ai/api/v1"
    
    /**
     * Path to dataset directory for logging and training data.
     * 
     * Required: No
     * Default: dataset
     * Environment variable: DATASET_PATH
     */
    val datasetPath: String = System.getenv("DATASET_PATH") ?: "dataset"
    
    /**
     * Master encryption key for sensitive settings at rest.
     * 
     * Required: Yes
     * Format: Base64-encoded 256-bit (32-byte) key
     * Environment variable: SETTINGS_ENCRYPTION_KEY
     * Generation command: openssl rand -base64 32
     */
    val settingsEncryptionKey: String? = System.getenv("SETTINGS_ENCRYPTION_KEY")
    
    /**
     * Validates that all required environment variables are present.
     * 
     * @throws IllegalStateException if any required environment variables are missing
     */
    fun validateRequiredVariables() {
        if (discordBotToken.isNullOrBlank()) {
            throw IllegalStateException(
                "DISCORD_BOT_TOKEN environment variable is required. " +
                        "Set it to your Discord bot token."
            )
        }
        
        if (openRouterApiKey.isNullOrBlank()) {
            throw IllegalStateException(
                "OPENROUTER_API_KEY environment variable is required. " +
                        "Set it to your OpenRouter API key."
            )
        }
        
        if (settingsEncryptionKey.isNullOrBlank()) {
            throw IllegalStateException(
                "SETTINGS_ENCRYPTION_KEY environment variable is required. " +
                        "Generate a key with: openssl rand -base64 32"
            )
        }
    }
    
    /**
     * Checks if all required environment variables are present.
     * 
     * @return true if all required variables are present, false otherwise
     */
    fun hasRequiredVariables(): Boolean {
        return !discordBotToken.isNullOrBlank() &&
                !openRouterApiKey.isNullOrBlank() &&
                !settingsEncryptionKey.isNullOrBlank()
    }
}