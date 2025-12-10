package su.dunkan.database

import su.dunkan.config.*

/**
 * Repository interface for configuration database operations.
 * Provides CRUD operations for all configuration entities with transaction support.
 */
interface ConfigurationRepository {
    
    // Discord Configuration Operations
    suspend fun getDiscordConfiguration(): DiscordConfiguration
    suspend fun updateDiscordConfiguration(config: DiscordConfiguration): Boolean
    suspend fun resetDiscordConfiguration(): Boolean
    
    // LLM Configuration Operations
    suspend fun getLLMConfiguration(): LLMConfiguration
    suspend fun updateLLMConfiguration(config: LLMConfiguration): Boolean
    suspend fun resetLLMConfiguration(): Boolean
    
    // Logging Configuration Operations
    suspend fun getLoggingConfiguration(): LoggingConfiguration
    suspend fun updateLoggingConfiguration(config: LoggingConfiguration): Boolean
    suspend fun resetLoggingConfiguration(): Boolean
    
    // Database Configuration Operations
    suspend fun getDatabaseConfiguration(): DatabaseConfiguration
    suspend fun updateDatabaseConfiguration(config: DatabaseConfiguration): Boolean
    suspend fun resetDatabaseConfiguration(): Boolean
    
    // Application Configuration Operations
    suspend fun getApplicationConfiguration(): ApplicationConfiguration
    suspend fun updateApplicationConfiguration(config: ApplicationConfiguration): Boolean
    suspend fun resetApplicationConfiguration(): Boolean
    
    // Moderator Public Keys Operations
    suspend fun getAllModeratorPublicKeys(): Map<String, String>
    suspend fun getModeratorPublicKey(discordUserId: String): String?
    suspend fun addModeratorPublicKey(discordUserId: String, publicKey: String): Boolean
    suspend fun removeModeratorPublicKey(discordUserId: String): Boolean
    suspend fun updateModeratorPublicKey(discordUserId: String, publicKey: String): Boolean
    
    // Transaction Operations
    suspend fun <T> inTransaction(block: suspend () -> T): T
    
    // Validation Operations
    suspend fun validateAllConfigurations(): ValidationResult
    suspend fun validateDiscordConfiguration(): ValidationResult
    suspend fun validateLLMConfiguration(): ValidationResult
    suspend fun validateLoggingConfiguration(): ValidationResult
    suspend fun validateDatabaseConfiguration(): ValidationResult
    
    // Audit Operations
    suspend fun getConfigurationAuditLog(limit: Int = 100): List<AuditEntry>
    suspend fun getConfigurationAuditLog(tableName: String, limit: Int = 100): List<AuditEntry>
    
    // Health Check Operations
    suspend fun healthCheck(): RepositoryHealth
    
    /**
     * Result of configuration validation.
     */
    data class ValidationResult(
        val isValid: Boolean,
        val errors: List<String>,
        val warnings: List<String>
    ) {
        companion object {
            fun valid(): ValidationResult = ValidationResult(true, emptyList(), emptyList())
            fun invalid(errors: List<String>, warnings: List<String> = emptyList()): ValidationResult = 
                ValidationResult(false, errors, warnings)
        }
    }
    
    /**
     * Audit log entry for configuration changes.
     */
    data class AuditEntry(
        val id: Long,
        val tableName: String,
        val operation: String, // INSERT, UPDATE, DELETE
        val oldValues: String?, // JSON representation
        val newValues: String?, // JSON representation
        val changedBy: String?,
        val createdAt: java.time.LocalDateTime
    )
    
    /**
     * Health status of the repository.
     */
    data class RepositoryHealth(
        val isHealthy: Boolean,
        val databaseConnected: Boolean,
        val tablesExist: Boolean,
        val canRead: Boolean,
        val canWrite: Boolean,
        val error: String? = null
    )
}