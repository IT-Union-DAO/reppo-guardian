package su.dunkan.config.yaml

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.config.*
import su.dunkan.config.*

private val logger = KotlinLogging.logger {}

/**
 * Binds YAML configuration properties to application configuration data classes.
 * Provides validation and type conversion for all configuration properties.
 */
class YamlConfigurationBindings(private val config: ApplicationConfig) {
    
    /**
     * Loads and binds all configuration from YAML.
     */
    fun loadConfiguration(): ApplicationConfiguration {
        logger.info { "Loading configuration from YAML" }
        
        try {
            val discordConfig = loadDiscordConfiguration()
            val llmConfig = loadLLMConfiguration()
            val loggingConfig = loadLoggingConfiguration()
            val databaseConfig = loadDatabaseConfiguration()
            
            val applicationConfig = ApplicationConfiguration(
                discordConfiguration = discordConfig,
                llmConfiguration = llmConfig,
                loggingConfiguration = loggingConfig,
                databaseConfiguration = databaseConfig
            )
            
            // Validate the complete configuration
            applicationConfig.validate()
            
            logger.info { "Configuration loaded and validated successfully" }
            return applicationConfig
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to load configuration from YAML" }
            throw ConfigurationException(
                message = "Failed to load configuration from YAML",
                cause = e,
                category = ExceptionCategory.VALIDATION,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check YAML syntax and environment variables"
            )
        }
    }
    
    /**
     * Loads Discord-specific configuration.
     */
    private fun loadDiscordConfiguration(): DiscordConfiguration {
        val discordConfig = config.config("discord")
        
        return DiscordConfiguration(
            botToken = discordConfig.property("bot.token").getString(),
            shadowCopyChannelId = discordConfig.property("bot.shadow_copy_channel_id").getString(),
            useKoogClassifier = discordConfig.property("bot.use_koog_classifier").getString().toBoolean(),
            maxMessageLength = discordConfig.property("bot.max_message_length").getString().toInt(),
            commandPrefix = discordConfig.property("bot.command_prefix").getString(),
            adminRoleId = discordConfig.propertyOrNull("bot.admin_role_id")?.getString(),
            moderatorRoleId = discordConfig.propertyOrNull("bot.moderator_role_id")?.getString(),
            koogClassifierEnabled = discordConfig.property("koog_classifier.enabled").getString().toBoolean(),
            koogClassifierProvider = discordConfig.property("koog_classifier.provider").getString(),
            koogClassifierModel = discordConfig.property("koog_classifier.model").getString(),
            koogClassifierConfidenceThreshold = discordConfig.property("koog_classifier.confidence_threshold").getString().toDouble(),
            koogClassifierTimeoutMs = discordConfig.property("koog_classifier.timeout_ms").getString().toLong()
        )
    }
    
    /**
     * Loads LLM-specific configuration.
     */
    private fun loadLLMConfiguration(): LLMConfiguration {
        val llmConfig = config.config("llm")
        
        return LLMConfiguration(
            provider = llmConfig.property("provider").getString(),
            model = llmConfig.property("model").getString(),
            apiKey = llmConfig.property("api_key").getString(),
            baseUrl = llmConfig.property("base_url").getString(),
            temperature = llmConfig.property("temperature").getString().toDouble(),
            maxTokens = llmConfig.property("max_tokens").getString().toInt(),
            timeoutMs = llmConfig.property("timeout_ms").getString().toLong(),
            retryAttempts = llmConfig.property("retry_attempts").getString().toInt(),
            retryDelayMs = llmConfig.property("retry_delay_ms").getString().toLong()
        )
    }
    
    /**
     * Loads logging-specific configuration.
     */
    private fun loadLoggingConfiguration(): LoggingConfiguration {
        val loggingConfig = config.config("logging")
        
        return LoggingConfiguration(
            datasetPath = loggingConfig.property("dataset_path").getString(),
            logLevel = loggingConfig.property("log_level").getString(),
            enableJsonLogging = loggingConfig.property("enable_json_logging").getString().toBoolean(),
            maxFileSizeMb = loggingConfig.property("max_file_size_mb").getString().toInt(),
            maxFiles = loggingConfig.property("max_files").getString().toInt(),
            enableConsoleLogging = loggingConfig.property("enable_console_logging").getString().toBoolean(),
            enableFileLogging = loggingConfig.property("enable_file_logging").getString().toBoolean(),
            logSqlQueries = loggingConfig.property("log_sql_queries").getString().toBoolean(),
            logSlowQueriesMs = loggingConfig.property("log_slow_queries_ms").getString().toLong()
        )
    }
    
    /**
     * Loads database-specific configuration.
     */
    private fun loadDatabaseConfiguration(): DatabaseConfiguration {
        val dbConfig = config.config("database")
        val poolConfig = dbConfig.config("connection_pool")
        val sqliteConfig = dbConfig.config("sqlite")
        val migrationConfig = dbConfig.config("migration")
        
        return DatabaseConfiguration(
            jdbcUrl = dbConfig.property("jdbc_url").getString(),
            maximumPoolSize = poolConfig.property("maximum_pool_size").getString().toInt(),
            minimumIdle = poolConfig.property("minimum_idle").getString().toInt(),
            connectionTimeoutMs = poolConfig.property("connection_timeout_ms").getString().toLong(),
            idleTimeoutMs = poolConfig.property("idle_timeout_ms").getString().toLong(),
            maxLifetimeMs = poolConfig.property("max_lifetime_ms").getString().toLong(),
            enableWalMode = sqliteConfig.property("enable_wal_mode").getString().toBoolean(),
            enableForeignKeys = sqliteConfig.property("enable_foreign_keys").getString().toBoolean(),
            synchronousMode = sqliteConfig.property("synchronous_mode").getString(),
            cacheSizeKb = sqliteConfig.property("cache_size_kb").getString().toInt(),
            tempStore = sqliteConfig.property("temp_store").getString(),
            migrationEnabled = migrationConfig.property("enabled").getString().toBoolean(),
            baselineOnMigrate = migrationConfig.property("baseline_on_migrate").getString().toBoolean(),
            validateOnMigrate = migrationConfig.property("validate_on_migrate").getString().toBoolean(),
            outOfOrder = migrationConfig.property("out_of_order").getString().toBoolean()
        )
    }
    
    /**
     * Validates that all required environment variables are present.
     */
    fun validateEnvironmentVariables(): List<String> {
        val missingVariables = mutableListOf<String>()
        
        // Required Discord variables
        if (config.property("discord.bot.token").getString().isBlank()) {
            missingVariables.add("DISCORD_BOT_TOKEN")
        }
        
        if (config.property("discord.bot.shadow_copy_channel_id").getString().isBlank()) {
            missingVariables.add("SHADOW_COPY_CHANNEL_ID")
        }
        
        // Required LLM variables
        if (config.property("llm.api_key").getString().isBlank()) {
            missingVariables.add("OPENROUTER_API_KEY")
        }
        
        // Optional but recommended variables
        val optionalVars = mapOf(
            "DISCORD_ADMIN_ROLE_ID" to config.propertyOrNull("discord.bot.admin_role_id")?.getString(),
            "DISCORD_MODERATOR_ROLE_ID" to config.propertyOrNull("discord.bot.moderator_role_id")?.getString(),
            "DATABASE_URL" to config.property("database.jdbc_url").getString(),
            "DATASET_PATH" to config.property("logging.dataset_path").getString()
        )
        
        optionalVars.forEach { (varName, value) ->
            if (value.isNullOrBlank()) {
                logger.warn { "Optional environment variable $varName is not set, using default" }
            }
        }
        
        return missingVariables
    }
    
    /**
     * Gets configuration summary for logging and monitoring.
     */
    fun getConfigurationSummary(): Map<String, Any> {
        return mapOf(
            "discord" to mapOf(
                "bot_configured" to config.property("discord.bot.token").getString().isNotBlank(),
                "shadow_copy_configured" to config.property("discord.bot.shadow_copy_channel_id").getString().isNotBlank(),
                "koog_enabled" to config.property("discord.bot.use_koog_classifier").getString().toBoolean()
            ),
            "llm" to mapOf(
                "provider" to config.property("llm.provider").getString(),
                "model" to config.property("llm.model").getString(),
                "api_configured" to config.property("llm.api_key").getString().isNotBlank()
            ),
            "database" to mapOf(
                "jdbc_url" to config.property("database.jdbc_url").getString(),
                "pool_size" to config.property("database.connection_pool.maximum_pool_size").getString(),
                "migration_enabled" to config.property("database.migration.enabled").getString().toBoolean()
            ),
            "logging" to mapOf(
                "dataset_path" to config.property("logging.dataset_path").getString(),
                "log_level" to config.property("logging.log_level").getString(),
                "json_logging" to config.property("logging.enable_json_logging").getString().toBoolean()
            )
        )
    }
}

/**
 * Extension function to safely get string properties with default values.
 */
private fun ApplicationConfig.getString(path: String, defaultValue: String = ""): String {
    return try {
        property(path).getString()
    } catch (e: Exception) {
        logger.warn { "Missing configuration property '$path', using default: $defaultValue" }
        defaultValue
    }
}

/**
 * Extension function to safely get boolean properties with default values.
 */
private fun ApplicationConfig.getBoolean(path: String, defaultValue: Boolean = false): Boolean {
    return try {
        property(path).getString().toBoolean()
    } catch (e: Exception) {
        logger.warn { "Missing configuration property '$path', using default: $defaultValue" }
        defaultValue
    }
}

/**
 * Extension function to safely get integer properties with default values.
 */
private fun ApplicationConfig.getInt(path: String, defaultValue: Int = 0): Int {
    return try {
        property(path).getString().toInt()
    } catch (e: Exception) {
        logger.warn { "Missing configuration property '$path', using default: $defaultValue" }
        defaultValue
    }
}

/**
 * Extension function to safely get long properties with default values.
 */
private fun ApplicationConfig.getLong(path: String, defaultValue: Long = 0L): Long {
    return try {
        property(path).getString().toLong()
    } catch (e: Exception) {
        logger.warn { "Missing configuration property '$path', using default: $defaultValue" }
        defaultValue
    }
}

/**
 * Extension function to safely get double properties with default values.
 */
private fun ApplicationConfig.getDouble(path: String, defaultValue: Double = 0.0): Double {
    return try {
        property(path).getString().toDouble()
    } catch (e: Exception) {
        logger.warn { "Missing configuration property '$path', using default: $defaultValue" }
        defaultValue
    }
}