package su.dunkan.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.database.ConfigurationRepository
import su.dunkan.exceptions.ConfigurationException
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

private val logger = KotlinLogging.logger {}
private val objectMapper = ObjectMapper().registerKotlinModule()

/**
 * Migrates configuration from JSON files to database.
 * Handles backup, validation, and rollback of configuration migration.
 */
class ConfigurationMigrator(
    private val repository: ConfigurationRepository,
    private val validator: ConfigurationValidator
) {
    
    /**
     * Migrates configuration from JSON settings file to database.
     */
    suspend fun migrateFromJson(jsonFilePath: String = "settings.json"): MigrationResult {
        return try {
            logger.info { "Starting migration from JSON: $jsonFilePath" }
            
            val jsonFile = Path.of(jsonFilePath)
            if (!Files.exists(jsonFile)) {
                logger.info { "No JSON settings file found, using defaults" }
                return MigrationResult.success("No JSON file found, using defaults")
            }
            
            // Create backup
            val backupPath = createBackup(jsonFile)
            
            // Read and parse JSON
            val jsonContent = Files.readString(jsonFile)
            val jsonSettings = objectMapper.readTree(jsonContent)
            
            // Convert to configuration objects
            val appConfig = convertJsonToConfiguration(jsonSettings)
            
            // Validate configuration
            val validationResult = validator.validateApplicationConfiguration(appConfig)
            if (!validationResult.isValid) {
                val error = "Configuration validation failed: ${validationResult.errors.joinToString(", ")}"
                logger.error { error }
                return MigrationResult.failure(error, backupPath?.toString())
            }
            
            // Log warnings
            if (validationResult.hasWarnings()) {
                logger.warn { "Migration warnings: ${validationResult.warnings.joinToString(", ")}" }
            }
            
            // Save to database
            val success = repository.updateApplicationConfiguration(appConfig)
            if (!success) {
                val error = "Failed to save configuration to database"
                logger.error { error }
                return MigrationResult.failure(error, backupPath?.toString())
            }
            
            logger.info { "Migration completed successfully" }
            MigrationResult.success("Migration completed", backupPath?.toString(), validationResult.warnings)
            
        } catch (e: Exception) {
            logger.error(e) { "Migration failed" }
            MigrationResult.failure("Migration failed: ${e.message}")
        }
    }
    
    /**
     * Migrates configuration from environment variables to database.
     */
    suspend fun migrateFromEnvironment(): MigrationResult {
        return try {
            logger.info { "Starting migration from environment variables" }
            
            val appConfig = createConfigurationFromEnvironment()
            
            // Validate configuration
            val validationResult = validator.validateApplicationConfiguration(appConfig)
            if (!validationResult.isValid) {
                val error = "Environment configuration validation failed: ${validationResult.errors.joinToString(", ")}"
                logger.error { error }
                return MigrationResult.failure(error)
            }
            
            // Log warnings
            if (validationResult.hasWarnings()) {
                logger.warn { "Migration warnings: ${validationResult.warnings.joinToString(", ")}" }
            }
            
            // Save to database
            val success = repository.updateApplicationConfiguration(appConfig)
            if (!success) {
                val error = "Failed to save environment configuration to database"
                logger.error { error }
                return MigrationResult.failure(error)
            }
            
            logger.info { "Environment migration completed successfully" }
            MigrationResult.success("Environment migration completed", warnings = validationResult.warnings)
            
        } catch (e: Exception) {
            logger.error(e) { "Environment migration failed" }
            MigrationResult.failure("Environment migration failed: ${e.message}")
        }
    }
    
    /**
     * Rolls back configuration to JSON file.
     */
    suspend fun rollbackToJson(jsonFilePath: String = "settings.json"): RollbackResult {
        return try {
            logger.info { "Starting rollback to JSON: $jsonFilePath" }
            
            // Get current configuration from database
            val appConfig = repository.getApplicationConfiguration()
            
            // Convert to JSON
            val jsonNode = objectMapper.valueToTree<com.fasterxml.jackson.databind.JsonNode>(appConfig)
            val jsonContent = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonNode)
            
            // Write to file
            val jsonFile = Path.of(jsonFilePath)
            Files.writeString(jsonFile, jsonContent)
            
            logger.info { "Rollback completed successfully" }
            RollbackResult.success("Rollback completed", jsonFilePath)
            
        } catch (e: Exception) {
            logger.error(e) { "Rollback failed" }
            RollbackResult.failure("Rollback failed: ${e.message}")
        }
    }
    
    private fun createBackup(jsonFile: Path): String? {
        return try {
            val timestamp = System.currentTimeMillis()
            val backupFileName = "${jsonFile.fileName.toString()}.backup.$timestamp"
            val backupPath = jsonFile.resolveSibling(backupFileName)
            
            Files.copy(jsonFile, backupPath, StandardCopyOption.REPLACE_EXISTING)
            logger.info { "Created backup: $backupPath" }
            
            backupPath.toString()
        } catch (e: Exception) {
            logger.warn(e) { "Failed to create backup" }
            null
        }
    }
    
    private fun convertJsonToConfiguration(jsonSettings: com.fasterxml.jackson.databind.JsonNode): ApplicationConfiguration {
        // Extract Discord configuration
        val discordNode = jsonSettings.get("shadow_copy")
        val discordConfig = DiscordConfiguration(
            botToken = System.getenv("DISCORD_BOT_TOKEN") ?: "",
            shadowCopyChannelId = discordNode?.get("channel_id")?.asText(),
            useKoogClassifier = System.getenv("USE_KOOG_CLASSIFIER")?.toBoolean() ?: false
        )
        
        // Extract LLM configuration
        val llmNode = jsonSettings.get("llm")
        val llmConfig = LLMConfiguration(
            provider = llmNode?.get("provider")?.asText() ?: "openrouter",
            model = llmNode?.get("model")?.asText() ?: "mistralai/mistral-nemo",
            apiKey = System.getenv("OPENROUTER_API_KEY") ?: "",
            baseUrl = llmNode?.get("base_url")?.asText() ?: "https://openrouter.ai/api/v1"
        )
        
        // Extract logging configuration
        val loggingNode = jsonSettings.get("logging")
        val loggingConfig = LoggingConfiguration(
            datasetPath = loggingNode?.get("dataset_path")?.asText() ?: System.getenv("DATASET_PATH") ?: "dataset",
            logLevel = loggingNode?.get("log_level")?.asText() ?: "INFO",
            enableJsonLogging = loggingNode?.get("enable_json_logging")?.asBoolean() ?: true
        )
        
        return ApplicationConfiguration(
            discord = discordConfig,
            llm = llmConfig,
            logging = loggingConfig,
            database = DatabaseConfiguration.defaults()
        )
    }
    
    /**
     * Creates configuration from environment variables only.
     * @deprecated Use dependency injection with ApplicationConfiguration instead
     */
    @Deprecated("Use dependency injection with ApplicationConfiguration instead")
    private fun createConfigurationFromEnvironment(): ApplicationConfiguration {
        return ApplicationConfiguration(
            discord = DiscordConfiguration(
                botToken = System.getenv("DISCORD_BOT_TOKEN") ?: "",
                shadowCopyChannelId = System.getenv("SHADOW_COPY_CHANNEL_ID"),
                useKoogClassifier = System.getenv("USE_KOOG_CLASSIFIER")?.toBoolean() ?: false
            ),
            llm = LLMConfiguration(
                provider = "openrouter",
                model = "mistralai/mistral-nemo",
                apiKey = System.getenv("OPENROUTER_API_KEY") ?: "",
                baseUrl = "https://openrouter.ai/api/v1"
            ),
            logging = LoggingConfiguration(
                datasetPath = System.getenv("DATASET_PATH") ?: "dataset",
                logLevel = System.getenv("LOG_LEVEL") ?: "INFO",
                enableJsonLogging = System.getenv("ENABLE_JSON_LOGGING")?.toBoolean() ?: true
            ),
            database = DatabaseConfiguration.defaults()
        )
    }
    
    /**
     * Result of migration operation.
     */
    data class MigrationResult(
        val success: Boolean,
        val message: String,
        val backupPath: String? = null,
        val warnings: List<String> = emptyList()
    ) {
        companion object {
            fun success(message: String, backupPath: String? = null, warnings: List<String> = emptyList()): MigrationResult {
                return MigrationResult(true, message, backupPath, warnings)
            }
            
            fun failure(message: String, backupPath: String? = null): MigrationResult {
                return MigrationResult(false, message, backupPath, emptyList())
            }
        }
    }
    
    /**
     * Result of rollback operation.
     */
    data class RollbackResult(
        val success: Boolean,
        val message: String,
        val filePath: String? = null
    ) {
        companion object {
            fun success(message: String, filePath: String): RollbackResult {
                return RollbackResult(true, message, filePath)
            }
            
            fun failure(message: String): RollbackResult {
                return RollbackResult(false, message, null)
            }
        }
    }
}