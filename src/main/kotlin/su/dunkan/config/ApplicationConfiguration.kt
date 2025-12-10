package su.dunkan.config

/**
 * Main application configuration that aggregates all domain-specific configurations.
 * Provides a single point of access for all application settings.
 */
data class ApplicationConfiguration(
    /**
     * Discord bot configuration.
     */
    val discord: DiscordConfiguration = DiscordConfiguration.defaults(),
    
    /**
     * LLM provider configuration.
     */
    val llm: LLMConfiguration = LLMConfiguration.defaults(),
    
    /**
     * Logging configuration.
     */
    val logging: LoggingConfiguration = LoggingConfiguration.defaults(),
    
    /**
     * Database configuration.
     */
    val database: DatabaseConfiguration = DatabaseConfiguration.defaults(),
    
    /**
     * Application metadata.
     */
    val metadata: MetadataConfiguration = MetadataConfiguration.defaults()
) {
    /**
     * Validates the entire application configuration.
     * @throws ConfigurationException if any configuration is invalid
     */
    fun validate() {
        discord.validate()
        llm.validate()
        logging.validate()
        database.validate()
        metadata.validate()
    }
    
    /**
     * Checks if the entire configuration is production-ready.
     */
    fun isProductionReady(): Boolean {
        return try {
            validate()
            discord.isProductionReady() &&
            llm.isProductionReady() &&
            logging.isProductionReady() &&
            database.isProductionReady() &&
            metadata.isProductionReady()
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Gets a summary of configuration status.
     */
    fun getConfigurationSummary(): ConfigurationSummary {
        return ConfigurationSummary(
            isProductionReady = isProductionReady(),
            discordReady = discord.isProductionReady(),
            llmReady = llm.isProductionReady(),
            loggingReady = logging.isProductionReady(),
            databaseReady = database.isProductionReady(),
            metadataReady = metadata.isProductionReady(),
            version = metadata.version
        )
    }
    
    /**
     * Creates a copy with updated Discord configuration.
     */
    fun withDiscord(discord: DiscordConfiguration): ApplicationConfiguration {
        return copy(discord = discord)
    }
    
    /**
     * Creates a copy with updated LLM configuration.
     */
    fun withLLM(llm: LLMConfiguration): ApplicationConfiguration {
        return copy(llm = llm)
    }
    
    /**
     * Creates a copy with updated logging configuration.
     */
    fun withLogging(logging: LoggingConfiguration): ApplicationConfiguration {
        return copy(logging = logging)
    }
    
    /**
     * Creates a copy with updated database configuration.
     */
    fun withDatabase(database: DatabaseConfiguration): ApplicationConfiguration {
        return copy(database = database)
    }
    
    companion object {
        /**
         * Creates default application configuration.
         */
        fun defaults(): ApplicationConfiguration = ApplicationConfiguration()
        
        /**
         * Creates configuration for testing purposes.
         */
        fun forTesting(): ApplicationConfiguration = ApplicationConfiguration(
            discord = DiscordConfiguration.forTesting(),
            llm = LLMConfiguration.forTesting(),
            logging = LoggingConfiguration.forTesting(),
            database = DatabaseConfiguration.forTesting(),
            metadata = MetadataConfiguration.forTesting()
        )
        
        /**
         * Creates configuration for development purposes.
         */
        fun forDevelopment(): ApplicationConfiguration = ApplicationConfiguration(
            discord = DiscordConfiguration.defaults().copy(enableDebugLogging = true),
            llm = LLMConfiguration.defaults().copy(enableDebugLogging = true),
            logging = LoggingConfiguration.defaults().copy(
                logLevel = "DEBUG",
                enableDebugLogging = true,
                enableConsoleLogging = true
            ),
            database = DatabaseConfiguration.defaults().copy(
                enableQueryLogging = true,
                maximumPoolSize = 5
            ),
            metadata = MetadataConfiguration.defaults().copy(environment = "development")
        )
    }
    
    /**
     * Summary of configuration readiness status.
     */
    data class ConfigurationSummary(
        val isProductionReady: Boolean,
        val discordReady: Boolean,
        val llmReady: Boolean,
        val loggingReady: Boolean,
        val databaseReady: Boolean,
        val metadataReady: Boolean,
        val version: String
    )
}

/**
 * Application metadata configuration.
 */
data class MetadataConfiguration(
    /**
     * Application version.
     */
    val version: String = "1.0.0",
    
    /**
     * Environment name (development, staging, production).
     */
    val environment: String = "development",
    
    /**
     * Application name.
     */
    val applicationName: String = "Reppo Guardian",
    
    /**
     * Application description.
     */
    val description: String = "Discord anti-scam bot with LLM classification",
    
    /**
     * Whether to enable metrics collection.
     */
    val enableMetrics: Boolean = false,
    
    /**
     * Whether to enable health check endpoints.
     */
    val enableHealthChecks: Boolean = true
) {
    /**
     * Validates metadata configuration.
     */
    fun validate() {
        if (version.isBlank()) {
            throw ConfigurationException("Version cannot be blank")
        }
        
        if (environment.isBlank()) {
            throw ConfigurationException("Environment cannot be blank")
        }
        
        if (applicationName.isBlank()) {
            throw ConfigurationException("Application name cannot be blank")
        }
        
        val validEnvironments = setOf("development", "staging", "production", "test")
        if (!validEnvironments.contains(environment.lowercase())) {
            throw ConfigurationException("Environment must be one of: ${validEnvironments.joinToString()}")
        }
    }
    
    /**
     * Checks if configuration is production-ready.
     */
    fun isProductionReady(): Boolean {
        return try {
            validate()
            environment.lowercase() == "production"
        } catch (e: Exception) {
            false
        }
    }
    
    companion object {
        /**
         * Creates default metadata configuration.
         */
        fun defaults(): MetadataConfiguration = MetadataConfiguration()
        
        /**
         * Creates configuration for testing purposes.
         */
        fun forTesting(): MetadataConfiguration = MetadataConfiguration(
            version = "test-version",
            environment = "test",
            applicationName = "Test Reppo Guardian",
            description = "Test instance of Reppo Guardian",
            enableMetrics = true,
            enableHealthChecks = true
        )
    }
}