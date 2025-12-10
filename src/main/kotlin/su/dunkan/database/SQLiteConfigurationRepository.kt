package su.dunkan.database

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.*
import su.dunkan.exceptions.ConfigurationException
import su.dunkan.exceptions.DatabaseException
import java.sql.*
import java.time.LocalDateTime
import javax.sql.DataSource

private val logger = KotlinLogging.logger {}
private val objectMapper = ObjectMapper().registerKotlinModule()

/**
 * SQLite implementation of ConfigurationRepository.
 * Provides thread-safe configuration operations with proper transaction handling.
 */
class SQLiteConfigurationRepository(
    private val dataSource: DataSource
) : ConfigurationRepository {
    
    override suspend fun getDiscordConfiguration(): DiscordConfiguration {
        return executeQuery(
            sql = "SELECT bot_token, shadow_copy_channel_id, use_koog_classifier FROM discord_configuration WHERE id = 1",
            mapper = { rs ->
                DiscordConfiguration(
                    botToken = rs.getString("bot_token") ?: "",
                    shadowCopyChannelId = rs.getString("shadow_copy_channel_id"),
                    useKoogClassifier = rs.getBoolean("use_koog_classifier")
                )
            }
        ) ?: DiscordConfiguration.defaults()
    }
    
    override suspend fun updateDiscordConfiguration(config: DiscordConfiguration): Boolean {
        return executeUpdate(
            sql = """
                UPDATE discord_configuration 
                SET bot_token = ?, shadow_copy_channel_id = ?, use_koog_classifier = ?
                WHERE id = 1
            """.trimIndent(),
            params = listOf(
                config.botToken,
                config.shadowCopyChannelId,
                config.useKoogClassifier
            ),
            tableName = "discord_configuration",
            operation = "UPDATE"
        )
    }
    
    override suspend fun resetDiscordConfiguration(): Boolean {
        val defaultConfig = DiscordConfiguration.defaults()
        return updateDiscordConfiguration(defaultConfig)
    }
    
    override suspend fun getLLMConfiguration(): LLMConfiguration {
        return executeQuery(
            sql = "SELECT provider, model, api_key, base_url FROM llm_configuration WHERE id = 1",
            mapper = { rs ->
                LLMConfiguration(
                    provider = rs.getString("provider") ?: "openrouter",
                    model = rs.getString("model") ?: "mistralai/mistral-nemo",
                    apiKey = rs.getString("api_key") ?: "",
                    baseUrl = rs.getString("base_url") ?: "https://openrouter.ai/api/v1"
                )
            }
        ) ?: LLMConfiguration.defaults()
    }
    
    override suspend fun updateLLMConfiguration(config: LLMConfiguration): Boolean {
        return executeUpdate(
            sql = """
                UPDATE llm_configuration 
                SET provider = ?, model = ?, api_key = ?, base_url = ?
                WHERE id = 1
            """.trimIndent(),
            params = listOf(
                config.provider,
                config.model,
                config.apiKey,
                config.baseUrl
            ),
            tableName = "llm_configuration",
            operation = "UPDATE"
        )
    }
    
    override suspend fun resetLLMConfiguration(): Boolean {
        val defaultConfig = LLMConfiguration.defaults()
        return updateLLMConfiguration(defaultConfig)
    }
    
    override suspend fun getLoggingConfiguration(): LoggingConfiguration {
        return executeQuery(
            sql = "SELECT dataset_path, log_level, enable_json_logging FROM logging_configuration WHERE id = 1",
            mapper = { rs ->
                LoggingConfiguration(
                    datasetPath = rs.getString("dataset_path") ?: "dataset",
                    logLevel = rs.getString("log_level") ?: "INFO",
                    enableJsonLogging = rs.getBoolean("enable_json_logging")
                )
            }
        ) ?: LoggingConfiguration.defaults()
    }
    
    override suspend fun updateLoggingConfiguration(config: LoggingConfiguration): Boolean {
        return executeUpdate(
            sql = """
                UPDATE logging_configuration 
                SET dataset_path = ?, log_level = ?, enable_json_logging = ?
                WHERE id = 1
            """.trimIndent(),
            params = listOf(
                config.datasetPath,
                config.logLevel,
                config.enableJsonLogging
            ),
            tableName = "logging_configuration",
            operation = "UPDATE"
        )
    }
    
    override suspend fun resetLoggingConfiguration(): Boolean {
        val defaultConfig = LoggingConfiguration.defaults()
        return updateLoggingConfiguration(defaultConfig)
    }
    
    override suspend fun getDatabaseConfiguration(): DatabaseConfiguration {
        return executeQuery(
            sql = "SELECT jdbc_url, maximum_pool_size, connection_timeout FROM database_configuration WHERE id = 1",
            mapper = { rs ->
                DatabaseConfiguration(
                    jdbcUrl = rs.getString("jdbc_url") ?: "jdbc:sqlite:reppo-guardian.db",
                    maximumPoolSize = rs.getInt("maximum_pool_size"),
                    connectionTimeout = rs.getLong("connection_timeout")
                )
            }
        ) ?: DatabaseConfiguration.defaults()
    }
    
    override suspend fun updateDatabaseConfiguration(config: DatabaseConfiguration): Boolean {
        return executeUpdate(
            sql = """
                UPDATE database_configuration 
                SET jdbc_url = ?, maximum_pool_size = ?, connection_timeout = ?
                WHERE id = 1
            """.trimIndent(),
            params = listOf(
                config.jdbcUrl,
                config.maximumPoolSize,
                config.connectionTimeout
            ),
            tableName = "database_configuration",
            operation = "UPDATE"
        )
    }
    
    override suspend fun resetDatabaseConfiguration(): Boolean {
        val defaultConfig = DatabaseConfiguration.defaults()
        return updateDatabaseConfiguration(defaultConfig)
    }
    
    override suspend fun getApplicationConfiguration(): ApplicationConfiguration {
        return ApplicationConfiguration(
            discord = getDiscordConfiguration(),
            llm = getLLMConfiguration(),
            logging = getLoggingConfiguration(),
            database = getDatabaseConfiguration()
        )
    }
    
    override suspend fun updateApplicationConfiguration(config: ApplicationConfiguration): Boolean {
        return inTransaction {
            val discordSuccess = updateDiscordConfiguration(config.discord)
            val llmSuccess = updateLLMConfiguration(config.llm)
            val loggingSuccess = updateLoggingConfiguration(config.logging)
            val databaseSuccess = updateDatabaseConfiguration(config.database)
            
            discordSuccess && llmSuccess && loggingSuccess && databaseSuccess
        }
    }
    
    override suspend fun resetApplicationConfiguration(): Boolean {
        return inTransaction {
            resetDiscordConfiguration() &&
            resetLLMConfiguration() &&
            resetLoggingConfiguration() &&
            resetDatabaseConfiguration()
        }
    }
    
    override suspend fun getAllModeratorPublicKeys(): Map<String, String> {
        return executeQueryList(
            sql = "SELECT discord_user_id, public_key FROM moderator_public_keys",
            mapper = { rs ->
                rs.getString("discord_user_id") to rs.getString("public_key")
            }
        ).toMap()
    }
    
    override suspend fun getModeratorPublicKey(discordUserId: String): String? {
        return executeQuery(
            sql = "SELECT public_key FROM moderator_public_keys WHERE discord_user_id = ?",
            params = listOf(discordUserId),
            mapper = { rs -> rs.getString("public_key") }
        )
    }
    
    override suspend fun addModeratorPublicKey(discordUserId: String, publicKey: String): Boolean {
        return executeUpdate(
            sql = "INSERT OR REPLACE INTO moderator_public_keys (discord_user_id, public_key) VALUES (?, ?)",
            params = listOf(discordUserId, publicKey),
            tableName = "moderator_public_keys",
            operation = "INSERT"
        )
    }
    
    override suspend fun removeModeratorPublicKey(discordUserId: String): Boolean {
        return executeUpdate(
            sql = "DELETE FROM moderator_public_keys WHERE discord_user_id = ?",
            params = listOf(discordUserId),
            tableName = "moderator_public_keys",
            operation = "DELETE"
        )
    }
    
    override suspend fun updateModeratorPublicKey(discordUserId: String, publicKey: String): Boolean {
        return executeUpdate(
            sql = "UPDATE moderator_public_keys SET public_key = ? WHERE discord_user_id = ?",
            params = listOf(publicKey, discordUserId),
            tableName = "moderator_public_keys",
            operation = "UPDATE"
        )
    }
    
    override suspend fun <T> inTransaction(block: suspend () -> T): T {
        return dataSource.connection.use { connection ->
            try {
                connection.autoCommit = false
                val result = block()
                connection.commit()
                result
            } catch (e: Exception) {
                try {
                    connection.rollback()
                } catch (rollbackException: Exception) {
                    logger.error(rollbackException) { "Failed to rollback transaction" }
                }
                throw DatabaseException("Transaction failed", e)
            } finally {
                connection.autoCommit = true
            }
        }
    }
    
    override suspend fun validateAllConfigurations(): ConfigurationRepository.ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        try {
            getDiscordConfiguration().validate()
        } catch (e: ConfigurationException) {
            errors.add("Discord configuration: ${e.message}")
        }
        
        try {
            getLLMConfiguration().validate()
        } catch (e: ConfigurationException) {
            errors.add("LLM configuration: ${e.message}")
        }
        
        try {
            getLoggingConfiguration().validate()
        } catch (e: ConfigurationException) {
            errors.add("Logging configuration: ${e.message}")
        }
        
        try {
            getDatabaseConfiguration().validate()
        } catch (e: ConfigurationException) {
            errors.add("Database configuration: ${e.message}")
        }
        
        return if (errors.isEmpty()) {
            ConfigurationRepository.ValidationResult.valid()
        } else {
            ConfigurationRepository.ValidationResult.invalid(errors, warnings)
        }
    }
    
    override suspend fun validateDiscordConfiguration(): ConfigurationRepository.ValidationResult {
        return try {
            getDiscordConfiguration().validate()
            ConfigurationRepository.ValidationResult.valid()
        } catch (e: ConfigurationException) {
            ConfigurationRepository.ValidationResult.invalid(listOf(e.message ?: "Unknown error"))
        }
    }
    
    override suspend fun validateLLMConfiguration(): ConfigurationRepository.ValidationResult {
        return try {
            getLLMConfiguration().validate()
            ConfigurationRepository.ValidationResult.valid()
        } catch (e: ConfigurationException) {
            ConfigurationRepository.ValidationResult.invalid(listOf(e.message ?: "Unknown error"))
        }
    }
    
    override suspend fun validateLoggingConfiguration(): ConfigurationRepository.ValidationResult {
        return try {
            getLoggingConfiguration().validate()
            ConfigurationRepository.ValidationResult.valid()
        } catch (e: ConfigurationException) {
            ConfigurationRepository.ValidationResult.invalid(listOf(e.message ?: "Unknown error"))
        }
    }
    
    override suspend fun validateDatabaseConfiguration(): ConfigurationRepository.ValidationResult {
        return try {
            getDatabaseConfiguration().validate()
            ConfigurationRepository.ValidationResult.valid()
        } catch (e: ConfigurationException) {
            ConfigurationRepository.ValidationResult.invalid(listOf(e.message ?: "Unknown error"))
        }
    }
    
    override suspend fun getConfigurationAuditLog(limit: Int): List<ConfigurationRepository.AuditEntry> {
        return executeQueryList(
            sql = """
                SELECT id, table_name, operation, old_values, new_values, changed_by, created_at 
                FROM configuration_audit_log 
                ORDER BY created_at DESC 
                LIMIT ?
            """.trimIndent(),
            params = listOf(limit),
            mapper = ::mapAuditEntry
        )
    }
    
    override suspend fun getConfigurationAuditLog(tableName: String, limit: Int): List<ConfigurationRepository.AuditEntry> {
        return executeQueryList(
            sql = """
                SELECT id, table_name, operation, old_values, new_values, changed_by, created_at 
                FROM configuration_audit_log 
                WHERE table_name = ? 
                ORDER BY created_at DESC 
                LIMIT ?
            """.trimIndent(),
            params = listOf(tableName, limit),
            mapper = ::mapAuditEntry
        )
    }
    
    override suspend fun healthCheck(): ConfigurationRepository.RepositoryHealth {
        return try {
            val connected = dataSource.connection.use { connection ->
                connection.isValid(5)
            }
            
            val tablesExist = executeQuery(
                sql = """
                    SELECT COUNT(*) as count FROM sqlite_master 
                    WHERE type = 'table' AND name IN (
                        'discord_configuration', 'llm_configuration', 'logging_configuration', 
                        'database_configuration', 'moderator_public_keys'
                    )
                """.trimIndent(),
                mapper = { rs -> rs.getInt("count") }
            ) == 5
            
            val canRead = try {
                getDiscordConfiguration()
                true
            } catch (e: Exception) {
                logger.warn(e) { "Cannot read from database" }
                false
            }
            
            val canWrite = try {
                updateDiscordConfiguration(getDiscordConfiguration())
                true
            } catch (e: Exception) {
                logger.warn(e) { "Cannot write to database" }
                false
            }
            
            ConfigurationRepository.RepositoryHealth(
                isHealthy = connected && tablesExist && canRead && canWrite,
                databaseConnected = connected,
                tablesExist = tablesExist,
                canRead = canRead,
                canWrite = canWrite
            )
        } catch (e: Exception) {
            logger.error(e) { "Database health check failed" }
            ConfigurationRepository.RepositoryHealth(
                isHealthy = false,
                databaseConnected = false,
                tablesExist = false,
                canRead = false,
                canWrite = false,
                error = e.message
            )
        }
    }
    
    // Private helper methods
    
    private suspend fun <T> executeQuery(
        sql: String,
        params: List<Any> = emptyList(),
        mapper: (ResultSet) -> T
    ): T? {
        return dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                params.forEachIndexed { index, param ->
                    statement.setObject(index + 1, param)
                }
                
                statement.executeQuery().use { resultSet ->
                    if (resultSet.next()) {
                        mapper(resultSet)
                    } else {
                        null
                    }
                }
            }
        }
    }
    
    private suspend fun <T> executeQueryList(
        sql: String,
        params: List<Any> = emptyList(),
        mapper: (ResultSet) -> T
    ): List<T> {
        return dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                params.forEachIndexed { index, param ->
                    statement.setObject(index + 1, param)
                }
                
                statement.executeQuery().use { resultSet ->
                    val results = mutableListOf<T>()
                    while (resultSet.next()) {
                        results.add(mapper(resultSet))
                    }
                    results
                }
            }
        }
    }
    
    private suspend fun executeUpdate(
        sql: String,
        params: List<Any> = emptyList(),
        tableName: String? = null,
        operation: String? = null
    ): Boolean {
        return dataSource.connection.use { connection ->
            try {
                connection.prepareStatement(sql).use { statement ->
                    params.forEachIndexed { index, param ->
                        statement.setObject(index + 1, param)
                    }
                    
                    val rowsAffected = statement.executeUpdate()
                    
                    // Log audit entry if table and operation are provided
                    if (tableName != null && operation != null) {
                        logAuditEntry(connection, tableName, operation, null, null, "system")
                    }
                    
                    rowsAffected > 0
                }
            } catch (e: SQLException) {
                throw DatabaseException("Failed to execute update: $sql", e)
            }
        }
    }
    
    private fun logAuditEntry(
        connection: Connection,
        tableName: String,
        operation: String,
        oldValues: String?,
        newValues: String?,
        changedBy: String
    ) {
        try {
            connection.prepareStatement(
                """
                INSERT INTO configuration_audit_log 
                (table_name, operation, old_values, new_values, changed_by) 
                VALUES (?, ?, ?, ?, ?)
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, tableName)
                statement.setString(2, operation)
                statement.setString(3, oldValues)
                statement.setString(4, newValues)
                statement.setString(5, changedBy)
                statement.executeUpdate()
            }
        } catch (e: Exception) {
            logger.warn(e) { "Failed to log audit entry" }
        }
    }
    
    private fun mapAuditEntry(rs: ResultSet): ConfigurationRepository.AuditEntry {
        return ConfigurationRepository.AuditEntry(
            id = rs.getLong("id"),
            tableName = rs.getString("table_name"),
            operation = rs.getString("operation"),
            oldValues = rs.getString("old_values"),
            newValues = rs.getString("new_values"),
            changedBy = rs.getString("changed_by"),
            createdAt = rs.getTimestamp("created_at").toLocalDateTime()
        )
    }
}