package su.dunkan.migration

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.*
import su.dunkan.database.ConfigurationRepository
import su.dunkan.database.DatabaseInitializer
import su.dunkan.exceptions.ConfigurationException
import su.dunkan.exceptions.ExceptionCategory
import su.dunkan.exceptions.ExceptionSeverity
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val logger = KotlinLogging.logger {}

/**
 * Migrates configuration from JSON files to SQLite database.
 * Provides backup, validation, and rollback capabilities.
 */
class JsonToSqliteMigration(
    private val databaseInitializer: DatabaseInitializer,
    private val objectMapper: ObjectMapper
) {
    
    private val backupDir = Path("migrations/backups")
    private val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
    
    /**
     * Performs the complete migration from JSON to SQLite.
     */
    suspend fun migrate(
        jsonConfigPath: String = "settings.json",
        createBackup: Boolean = true
    ): MigrationResult {
        logger.info { "Starting JSON to SQLite migration from $jsonConfigPath" }
        
        return try {
            // Step 1: Validate prerequisites
            validatePrerequisites(jsonConfigPath)
            
            // Step 2: Create backup if requested
            val backupPath = if (createBackup) {
                createBackupOfJsonFile(jsonConfigPath)
            } else {
                null
            }
            
            // Step 3: Load JSON configuration
            val jsonConfig = loadJsonConfiguration(jsonConfigPath)
            
            // Step 4: Validate JSON configuration
            validateJsonConfiguration(jsonConfig)
            
            // Step 5: Initialize database if needed
            if (!databaseInitializer.initialize()) {
                throw ConfigurationException(
                    message = "Failed to initialize database for migration",
                    category = ExceptionCategory.DATABASE,
                    severity = ExceptionSeverity.CRITICAL,
                    recoveryStrategy = "Check database configuration and permissions"
                )
            }
            
            // Step 6: Migrate configuration to database
            val migrationDetails = migrateConfigurationToDatabase(jsonConfig)
            
            // Step 7: Validate migrated configuration
            validateMigratedConfiguration(migrationDetails)
            
            logger.info { "JSON to SQLite migration completed successfully" }
            
            MigrationResult(
                success = true,
                backupPath = backupPath?.toString(),
                migrationDetails = migrationDetails,
                message = "Migration completed successfully"
            )
            
        } catch (e: Exception) {
            logger.error(e) { "JSON to SQLite migration failed" }
            
            MigrationResult(
                success = false,
                error = e.message,
                cause = e
            )
        }
    }
    
    /**
     * Rolls back a migration by restoring from backup.
     */
    suspend fun rollback(backupPath: String): RollbackResult {
        logger.info { "Starting migration rollback from $backupPath" }
        
        return try {
            val backupFile = Path(backupPath)
            if (!Files.exists(backupFile)) {
                throw IllegalArgumentException("Backup file not found: $backupPath")
            }
            
            // Validate backup file
            validateBackupFile(backupFile)
            
            // Load backup configuration
            val backupConfig = loadJsonConfiguration(backupFile.toString())
            
            // Clear current database configuration
            clearDatabaseConfiguration()
            
            // Restore configuration from backup
            val restoreDetails = migrateConfigurationToDatabase(backupConfig)
            
            logger.info { "Migration rollback completed successfully" }
            
            RollbackResult(
                success = true,
                backupPath = backupPath,
                restoreDetails = restoreDetails,
                message = "Rollback completed successfully"
            )
            
        } catch (e: Exception) {
            logger.error(e) { "Migration rollback failed" }
            
            RollbackResult(
                success = false,
                backupPath = backupPath,
                error = e.message,
                cause = e
            )
        }
    }
    
    /**
     * Validates that migration prerequisites are met.
     */
    private fun validatePrerequisites(jsonConfigPath: String) {
        logger.debug { "Validating migration prerequisites" }
        
        // Check if JSON file exists
        val jsonFile = File(jsonConfigPath)
        if (!jsonFile.exists()) {
            throw ConfigurationException(
                message = "JSON configuration file not found: $jsonConfigPath",
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Ensure the JSON configuration file exists and is readable"
            )
        }
        
        // Check if JSON file is readable
        if (!jsonFile.canRead()) {
            throw ConfigurationException(
                message = "JSON configuration file is not readable: $jsonConfigPath",
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check file permissions"
            )
        }
        
        // Check database connectivity
        val dbHealth = databaseInitializer.healthCheck()
        if (!dbHealth.isHealthy) {
            throw ConfigurationException(
                message = "Database is not healthy for migration",
                category = ExceptionCategory.DATABASE,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check database configuration and connectivity"
            )
        }
        
        logger.debug { "Migration prerequisites validation passed" }
    }
    
    /**
     * Creates a backup of the JSON configuration file.
     */
    private fun createBackupOfJsonFile(jsonConfigPath: String): Path {
        logger.info { "Creating backup of JSON configuration file" }
        
        try {
            // Create backup directory if it doesn't exist
            Files.createDirectories(backupDir)
            
            val sourceFile = Path(jsonConfigPath)
            val fileName = sourceFile.fileName.toString()
            val backupFileName = "${fileName}_backup_$timestamp"
            val backupPath = backupDir.resolve(backupFileName)
            
            // Copy file to backup location
            Files.copy(sourceFile, backupPath, StandardCopyOption.REPLACE_EXISTING)
            
            logger.info { "Backup created at: $backupPath" }
            return backupPath
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to create backup of JSON configuration file" }
            throw ConfigurationException(
                message = "Failed to create backup of JSON configuration file",
                cause = e,
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.HIGH,
                recoveryStrategy = "Check disk space and write permissions"
            )
        }
    }
    
    /**
     * Loads configuration from JSON file.
     */
    private fun loadJsonConfiguration(jsonConfigPath: String): JsonNode {
        logger.debug { "Loading JSON configuration from $jsonConfigPath" }
        
        return try {
            val jsonFile = File(jsonConfigPath)
            objectMapper.readTree(jsonFile)
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to load JSON configuration" }
            throw ConfigurationException(
                message = "Failed to load JSON configuration from $jsonConfigPath",
                cause = e,
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check JSON file format and syntax"
            )
        }
    }
    
    /**
     * Validates the loaded JSON configuration.
     */
    private fun validateJsonConfiguration(jsonConfig: JsonNode) {
        logger.debug { "Validating JSON configuration" }
        
        val validationErrors = mutableListOf<String>()
        
        // Check for required Discord configuration
        val discordNode = jsonConfig.get("discord")
        if (discordNode == null || discordNode.isNull) {
            validationErrors.add("Missing Discord configuration section")
        } else {
            if (discordNode.get("bot_token")?.isNull != false) {
                validationErrors.add("Missing Discord bot token")
            }
            if (discordNode.get("shadow_copy_channel_id")?.isNull != false) {
                validationErrors.add("Missing shadow copy channel ID")
            }
        }
        
        // Check for LLM configuration
        val llmNode = jsonConfig.get("llm")
        if (llmNode == null || llmNode.isNull) {
            validationErrors.add("Missing LLM configuration section")
        } else {
            if (llmNode.get("api_key")?.isNull != false) {
                validationErrors.add("Missing LLM API key")
            }
        }
        
        // Check for logging configuration
        val loggingNode = jsonConfig.get("logging")
        if (loggingNode == null || loggingNode.isNull) {
            validationErrors.add("Missing logging configuration section")
        }
        
        if (validationErrors.isNotEmpty()) {
            throw ConfigurationException(
                message = "JSON configuration validation failed: ${validationErrors.joinToString(", ")}",
                category = ExceptionCategory.VALIDATION,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Fix JSON configuration format and required fields"
            )
        }
        
        logger.debug { "JSON configuration validation passed" }
    }
    
    /**
     * Migrates configuration from JSON to database.
     */
    private suspend fun migrateConfigurationToDatabase(jsonConfig: JsonNode): MigrationDetails {
        logger.info { "Migrating configuration to database" }
        
        val repository = databaseInitializer.getConfigurationRepository()
        val migratedSections = mutableListOf<String>()
        val errors = mutableListOf<String>()
        
        try {
            // Migrate Discord configuration
            migrateDiscordConfiguration(jsonConfig, repository)?.let {
                migratedSections.add("discord")
            }?.let {
                errors.add(it)
            }
            
            // Migrate LLM configuration
            migrateLLMConfiguration(jsonConfig, repository)?.let {
                migratedSections.add("llm")
            }?.let {
                errors.add(it)
            }
            
            // Migrate logging configuration
            migrateLoggingConfiguration(jsonConfig, repository)?.let {
                migratedSections.add("logging")
            }?.let {
                errors.add(it)
            }
            
            // Migrate moderator keys if present
            migrateModeratorKeys(jsonConfig, repository)?.let {
                migratedSections.add("moderator_keys")
            }?.let {
                errors.add(it)
            }
            
            logger.info { "Configuration migration completed. Migrated sections: ${migratedSections.joinToString(", ")}" }
            
            return MigrationDetails(
                migratedSections = migratedSections,
                errors = errors,
                totalSections = 4
            )
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to migrate configuration to database" }
            throw ConfigurationException(
                message = "Failed to migrate configuration to database",
                cause = e,
                category = ExceptionCategory.DATABASE,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check database connectivity and permissions"
            )
        }
    }
    
    /**
     * Migrates Discord configuration.
     */
    private suspend fun migrateDiscordConfiguration(
        jsonConfig: JsonNode,
        repository: ConfigurationRepository
    ): String? {
        return try {
            val discordNode = jsonConfig.get("discord") ?: return "Discord configuration not found"
            
            val discordConfig = DiscordConfiguration(
                botToken = discordNode.get("bot_token")?.asText() ?: "",
                shadowCopyChannelId = discordNode.get("shadow_copy_channel_id")?.asText() ?: "",
                useKoogClassifier = discordNode.get("use_koog_classifier")?.asBoolean() ?: false,
                maxMessageLength = discordNode.get("max_message_length")?.asInt() ?: 2000,
                commandPrefix = discordNode.get("command_prefix")?.asText() ?: "!",
                adminRoleId = discordNode.get("admin_role_id")?.asText(),
                moderatorRoleId = discordNode.get("moderator_role_id")?.asText(),
                koogClassifierEnabled = discordNode.get("use_koog_classifier")?.asBoolean() ?: false,
                koogClassifierProvider = discordNode.get("koog_classifier_provider")?.asText() ?: "openrouter",
                koogClassifierModel = discordNode.get("koog_classifier_model")?.asText() ?: "mistralai/mistral-nemo",
                koogClassifierConfidenceThreshold = discordNode.get("koog_classifier_confidence_threshold")?.asDouble() ?: 0.7,
                koogClassifierTimeoutMs = discordNode.get("koog_classifier_timeout_ms")?.asLong() ?: 30000
            )
            
            repository.saveDiscordConfiguration(discordConfig)
            null
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to migrate Discord configuration" }
            "Failed to migrate Discord configuration: ${e.message}"
        }
    }
    
    /**
     * Migrates LLM configuration.
     */
    private suspend fun migrateLLMConfiguration(
        jsonConfig: JsonNode,
        repository: ConfigurationRepository
    ): String? {
        return try {
            val llmNode = jsonConfig.get("llm") ?: return "LLM configuration not found"
            
            val llmConfig = LLMConfiguration(
                provider = llmNode.get("provider")?.asText() ?: "openrouter",
                model = llmNode.get("model")?.asText() ?: "mistralai/mistral-nemo",
                apiKey = llmNode.get("api_key")?.asText() ?: "",
                baseUrl = llmNode.get("base_url")?.asText() ?: "https://openrouter.ai/api/v1",
                temperature = llmNode.get("temperature")?.asDouble() ?: 0.7,
                maxTokens = llmNode.get("max_tokens")?.asInt() ?: 1000,
                timeoutMs = llmNode.get("timeout_ms")?.asLong() ?: 30000,
                retryAttempts = llmNode.get("retry_attempts")?.asInt() ?: 3,
                retryDelayMs = llmNode.get("retry_delay_ms")?.asLong() ?: 1000
            )
            
            repository.saveLLMConfiguration(llmConfig)
            null
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to migrate LLM configuration" }
            "Failed to migrate LLM configuration: ${e.message}"
        }
    }
    
    /**
     * Migrates logging configuration.
     */
    private suspend fun migrateLoggingConfiguration(
        jsonConfig: JsonNode,
        repository: ConfigurationRepository
    ): String? {
        return try {
            val loggingNode = jsonConfig.get("logging") ?: return "Logging configuration not found"
            
            val loggingConfig = LoggingConfiguration(
                datasetPath = loggingNode.get("dataset_path")?.asText() ?: "dataset",
                logLevel = loggingNode.get("log_level")?.asText() ?: "INFO",
                enableJsonLogging = loggingNode.get("enable_json_logging")?.asBoolean() ?: true,
                maxFileSizeMb = loggingNode.get("max_file_size_mb")?.asInt() ?: 100,
                maxFiles = loggingNode.get("max_files")?.asInt() ?: 10,
                enableConsoleLogging = loggingNode.get("enable_console_logging")?.asBoolean() ?: true,
                enableFileLogging = loggingNode.get("enable_file_logging")?.asBoolean() ?: true,
                logSqlQueries = loggingNode.get("log_sql_queries")?.asBoolean() ?: false,
                logSlowQueriesMs = loggingNode.get("log_slow_queries_ms")?.asLong() ?: 1000
            )
            
            repository.saveLoggingConfiguration(loggingConfig)
            null
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to migrate logging configuration" }
            "Failed to migrate logging configuration: ${e.message}"
        }
    }
    
    /**
     * Migrates moderator keys if present.
     */
    private suspend fun migrateModeratorKeys(
        jsonConfig: JsonNode,
        repository: ConfigurationRepository
    ): String? {
        return try {
            val moderatorNode = jsonConfig.get("moderator_public_keys")
            if (moderatorNode == null || moderatorNode.isNull) {
                return null // No moderator keys to migrate
            }
            
            val keys = mutableListOf<Pair<String, String>>()
            
            if (moderatorNode.isObject) {
                moderatorNode.fields().forEach { (userId, publicKey) ->
                    keys.add(userId to publicKey.asText())
                }
            } else if (moderatorNode.isArray) {
                moderatorNode.forEach { node ->
                    val userId = node.get("user_id")?.asText()
                    val publicKey = node.get("public_key")?.asText()
                    if (userId != null && publicKey != null) {
                        keys.add(userId to publicKey)
                    }
                }
            }
            
            keys.forEach { (userId, publicKey) ->
                repository.saveModeratorPublicKey(userId, publicKey)
            }
            
            null
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to migrate moderator keys" }
            "Failed to migrate moderator keys: ${e.message}"
        }
    }
    
    /**
     * Validates the migrated configuration.
     */
    private suspend fun validateMigratedConfiguration(migrationDetails: MigrationDetails) {
        logger.debug { "Validating migrated configuration" }
        
        if (migrationDetails.errors.isNotEmpty()) {
            logger.warn { "Migration completed with errors: ${migrationDetails.errors.joinToString(", ")}" }
        }
        
        val repository = databaseInitializer.getConfigurationRepository()
        
        try {
            // Validate Discord configuration
            val discordConfig = repository.getDiscordConfiguration()
            if (discordConfig == null) {
                throw ConfigurationException(
                    message = "Discord configuration not found in database after migration",
                    category = ExceptionCategory.DATABASE,
                    severity = ExceptionSeverity.CRITICAL
                )
            }
            
            // Validate LLM configuration
            val llmConfig = repository.getLLMConfiguration()
            if (llmConfig == null) {
                throw ConfigurationException(
                    message = "LLM configuration not found in database after migration",
                    category = ExceptionCategory.DATABASE,
                    severity = ExceptionSeverity.CRITICAL
                )
            }
            
            // Validate logging configuration
            val loggingConfig = repository.getLoggingConfiguration()
            if (loggingConfig == null) {
                throw ConfigurationException(
                    message = "Logging configuration not found in database after migration",
                    category = ExceptionCategory.DATABASE,
                    severity = ExceptionSeverity.CRITICAL
                )
            }
            
            logger.debug { "Migrated configuration validation passed" }
            
        } catch (e: Exception) {
            logger.error(e) { "Migrated configuration validation failed" }
            throw ConfigurationException(
                message = "Migrated configuration validation failed",
                cause = e,
                category = ExceptionCategory.VALIDATION,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check migration process and database state"
            )
        }
    }
    
    /**
     * Validates a backup file.
     */
    private fun validateBackupFile(backupFile: Path) {
        logger.debug { "Validating backup file: $backupFile" }
        
        try {
            val backupConfig = loadJsonConfiguration(backupFile.toString())
            validateJsonConfiguration(backupConfig)
            
            logger.debug { "Backup file validation passed" }
            
        } catch (e: Exception) {
            logger.error(e) { "Backup file validation failed" }
            throw ConfigurationException(
                message = "Backup file validation failed: $backupFile",
                cause = e,
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check backup file integrity and format"
            )
        }
    }
    
    /**
     * Clears current database configuration.
     */
    private suspend fun clearDatabaseConfiguration() {
        logger.info { "Clearing current database configuration" }
        
        try {
            val repository = databaseInitializer.getConfigurationRepository()
            
            // Clear all configuration sections
            repository.deleteDiscordConfiguration()
            repository.deleteLLMConfiguration()
            repository.deleteLoggingConfiguration()
            repository.deleteAllModeratorPublicKeys()
            
            logger.info { "Database configuration cleared successfully" }
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to clear database configuration" }
            throw ConfigurationException(
                message = "Failed to clear database configuration",
                cause = e,
                category = ExceptionCategory.DATABASE,
                severity = ExceptionSeverity.HIGH,
                recoveryStrategy = "Check database permissions and connectivity"
            )
        }
    }
}

/**
 * Result of a migration operation.
 */
data class MigrationResult(
    val success: Boolean,
    val backupPath: String? = null,
    val migrationDetails: MigrationDetails? = null,
    val message: String? = null,
    val error: String? = null,
    val cause: Throwable? = null
)

/**
 * Details of a migration operation.
 */
data class MigrationDetails(
    val migratedSections: List<String>,
    val errors: List<String>,
    val totalSections: Int
) {
    val successRate: Double
        get() = if (totalSections > 0) {
            migratedSections.size.toDouble() / totalSections
        } else 0.0
}

/**
 * Result of a rollback operation.
 */
data class RollbackResult(
    val success: Boolean,
    val backupPath: String,
    val restoreDetails: MigrationDetails? = null,
    val message: String? = null,
    val error: String? = null,
    val cause: Throwable? = null
)