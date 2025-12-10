package su.dunkan.config

/**
 * Test configuration for unit and integration tests.
 * Provides in-memory database and test-specific settings.
 */
object TestConfiguration {
    
    /**
     * Creates a test Discord configuration.
     */
    fun createTestDiscordConfiguration(): DiscordConfiguration {
        return DiscordConfiguration(
            botToken = "test_bot_token_12345",
            shadowCopyChannelId = "123456789012345678",
            useKoogClassifier = true,
            maxMessageLength = 2000,
            commandPrefix = "!",
            adminRoleId = "987654321098765432",
            moderatorRoleId = "567890123456789012",
            koogClassifierEnabled = true,
            koogClassifierProvider = "openrouter",
            koogClassifierModel = "test-model",
            koogClassifierConfidenceThreshold = 0.7,
            koogClassifierTimeoutMs = 5000
        )
    }
    
    /**
     * Creates a test LLM configuration.
     */
    fun createTestLLMConfiguration(): LLMConfiguration {
        return LLMConfiguration(
            provider = "openrouter",
            model = "test-model",
            apiKey = "test_api_key_12345",
            baseUrl = "https://test.openrouter.ai/api/v1",
            temperature = 0.7,
            maxTokens = 1000,
            timeoutMs = 5000,
            retryAttempts = 3,
            retryDelayMs = 1000
        )
    }
    
    /**
     * Creates a test logging configuration.
     */
    fun createTestLoggingConfiguration(): LoggingConfiguration {
        return LoggingConfiguration(
            datasetPath = "test_dataset",
            logLevel = "DEBUG",
            enableJsonLogging = true,
            maxFileSizeMb = 10,
            maxFiles = 5,
            enableConsoleLogging = true,
            enableFileLogging = true,
            logSqlQueries = true,
            logSlowQueriesMs = 500
        )
    }
    
    /**
     * Creates a test database configuration (in-memory SQLite).
     */
    fun createTestDatabaseConfiguration(): DatabaseConfiguration {
        return DatabaseConfiguration(
            jdbcUrl = "jdbc:sqlite::memory:",
            maximumPoolSize = 5,
            minimumIdle = 1,
            connectionTimeoutMs = 5000,
            idleTimeoutMs = 300000,
            maxLifetimeMs = 900000,
            enableWalMode = false, // Disabled for in-memory
            enableForeignKeys = true,
            synchronousMode = "OFF", // Faster for tests
            cacheSizeKb = 1000,
            tempStore = "MEMORY",
            migrationEnabled = true,
            baselineOnMigrate = false,
            validateOnMigrate = true,
            outOfOrder = false
        )
    }
    
    /**
     * Creates a complete test application configuration.
     */
    fun createTestApplicationConfiguration(): ApplicationConfiguration {
        return ApplicationConfiguration(
            discordConfiguration = createTestDiscordConfiguration(),
            llmConfiguration = createTestLLMConfiguration(),
            loggingConfiguration = createTestLoggingConfiguration(),
            databaseConfiguration = createTestDatabaseConfiguration()
        )
    }
    
    /**
     * Creates a production-like test configuration (file-based database).
     */
    fun createProductionLikeTestConfiguration(): ApplicationConfiguration {
        return ApplicationConfiguration(
            discordConfiguration = createTestDiscordConfiguration(),
            llmConfiguration = createTestLLMConfiguration(),
            loggingConfiguration = createTestLoggingConfiguration(),
            databaseConfiguration = DatabaseConfiguration(
                jdbcUrl = "jdbc:sqlite:test_reppo_guardian.db",
                maximumPoolSize = 10,
                minimumIdle = 2,
                connectionTimeoutMs = 30000,
                idleTimeoutMs = 600000,
                maxLifetimeMs = 1800000,
                enableWalMode = true,
                enableForeignKeys = true,
                synchronousMode = "NORMAL",
                cacheSizeKb = 2000,
                tempStore = "MEMORY",
                migrationEnabled = true,
                baselineOnMigrate = false,
                validateOnMigrate = true,
                outOfOrder = false
            )
        )
    }
    
    /**
     * Creates an invalid configuration for testing validation.
     */
    fun createInvalidConfiguration(): ApplicationConfiguration {
        return ApplicationConfiguration(
            discordConfiguration = DiscordConfiguration(
                botToken = "", // Invalid: empty
                shadowCopyChannelId = "invalid", // Invalid: not a snowflake
                useKoogClassifier = true,
                maxMessageLength = 2000,
                commandPrefix = "!",
                adminRoleId = null,
                moderatorRoleId = null,
                koogClassifierEnabled = true,
                koogClassifierProvider = "openrouter",
                koogClassifierModel = "test-model",
                koogClassifierConfidenceThreshold = 0.7,
                koogClassifierTimeoutMs = 5000
            ),
            llmConfiguration = LLMConfiguration(
                provider = "", // Invalid: empty
                model = "", // Invalid: empty
                apiKey = "", // Invalid: empty
                baseUrl = "invalid-url", // Invalid: not a URL
                temperature = 2.0, // Invalid: out of range
                maxTokens = -1, // Invalid: negative
                timeoutMs = 0, // Invalid: zero
                retryAttempts = -1, // Invalid: negative
                retryDelayMs = -1 // Invalid: negative
            ),
            loggingConfiguration = LoggingConfiguration(
                datasetPath = "", // Invalid: empty
                logLevel = "INVALID", // Invalid: not a valid level
                enableJsonLogging = true,
                maxFileSizeMb = -1, // Invalid: negative
                maxFiles = 0, // Invalid: zero
                enableConsoleLogging = true,
                enableFileLogging = true,
                logSqlQueries = true,
                logSlowQueriesMs = -1 // Invalid: negative
            ),
            databaseConfiguration = DatabaseConfiguration(
                jdbcUrl = "invalid-url", // Invalid: not a JDBC URL
                maximumPoolSize = -1, // Invalid: negative
                minimumIdle = -1, // Invalid: negative
                connectionTimeoutMs = -1, // Invalid: negative
                idleTimeoutMs = -1, // Invalid: negative
                maxLifetimeMs = -1, // Invalid: negative
                enableWalMode = true,
                enableForeignKeys = true,
                synchronousMode = "INVALID", // Invalid: not a valid mode
                cacheSizeKb = -1, // Invalid: negative
                tempStore = "INVALID", // Invalid: not a valid store
                migrationEnabled = true,
                baselineOnMigrate = false,
                validateOnMigrate = true,
                outOfOrder = false
            )
        )
    }
}