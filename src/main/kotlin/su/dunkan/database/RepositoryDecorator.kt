package su.dunkan.database

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.exceptions.ExceptionHandler
import su.dunkan.exceptions.DatabaseException
import su.dunkan.exceptions.BaseException
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext

private val logger = KotlinLogging.logger {}

/**
 * Decorator for repository operations that adds exception handling and logging.
 * Provides consistent error handling across all repository operations.
 */
class RepositoryDecorator(
    private val repository: ConfigurationRepository
) : ConfigurationRepository {
    
    override suspend fun getDiscordConfiguration(): DiscordConfiguration {
        return handleRepositoryOperation("getDiscordConfiguration") {
            repository.getDiscordConfiguration()
        }
    }
    
    override suspend fun updateDiscordConfiguration(config: DiscordConfiguration): Boolean {
        return handleRepositoryOperation("updateDiscordConfiguration") {
            repository.updateDiscordConfiguration(config)
        }
    }
    
    override suspend fun resetDiscordConfiguration(): Boolean {
        return handleRepositoryOperation("resetDiscordConfiguration") {
            repository.resetDiscordConfiguration()
        }
    }
    
    override suspend fun getLLMConfiguration(): LLMConfiguration {
        return handleRepositoryOperation("getLLMConfiguration") {
            repository.getLLMConfiguration()
        }
    }
    
    override suspend fun updateLLMConfiguration(config: LLMConfiguration): Boolean {
        return handleRepositoryOperation("updateLLMConfiguration") {
            repository.updateLLMConfiguration(config)
        }
    }
    
    override suspend fun resetLLMConfiguration(): Boolean {
        return handleRepositoryOperation("resetLLMConfiguration") {
            repository.resetLLMConfiguration()
        }
    }
    
    override suspend fun getLoggingConfiguration(): LoggingConfiguration {
        return handleRepositoryOperation("getLoggingConfiguration") {
            repository.getLoggingConfiguration()
        }
    }
    
    override suspend fun updateLoggingConfiguration(config: LoggingConfiguration): Boolean {
        return handleRepositoryOperation("updateLoggingConfiguration") {
            repository.updateLoggingConfiguration(config)
        }
    }
    
    override suspend fun resetLoggingConfiguration(): Boolean {
        return handleRepositoryOperation("resetLoggingConfiguration") {
            repository.resetLoggingConfiguration()
        }
    }
    
    override suspend fun getDatabaseConfiguration(): su.dunkan.config.DatabaseConfiguration {
        return handleRepositoryOperation("getDatabaseConfiguration") {
            repository.getDatabaseConfiguration()
        }
    }
    
    override suspend fun updateDatabaseConfiguration(config: su.dunkan.config.DatabaseConfiguration): Boolean {
        return handleRepositoryOperation("updateDatabaseConfiguration") {
            repository.updateDatabaseConfiguration(config)
        }
    }
    
    override suspend fun resetDatabaseConfiguration(): Boolean {
        return handleRepositoryOperation("resetDatabaseConfiguration") {
            repository.resetDatabaseConfiguration()
        }
    }
    
    override suspend fun getApplicationConfiguration(): su.dunkan.config.ApplicationConfiguration {
        return handleRepositoryOperation("getApplicationConfiguration") {
            repository.getApplicationConfiguration()
        }
    }
    
    override suspend fun updateApplicationConfiguration(config: su.dunkan.config.ApplicationConfiguration): Boolean {
        return handleRepositoryOperation("updateApplicationConfiguration") {
            repository.updateApplicationConfiguration(config)
        }
    }
    
    override suspend fun resetApplicationConfiguration(): Boolean {
        return handleRepositoryOperation("resetApplicationConfiguration") {
            repository.resetApplicationConfiguration()
        }
    }
    
    override suspend fun getAllModeratorPublicKeys(): Map<String, String> {
        return handleRepositoryOperation("getAllModeratorPublicKeys") {
            repository.getAllModeratorPublicKeys()
        }
    }
    
    override suspend fun getModeratorPublicKey(discordUserId: String): String? {
        return handleRepositoryOperation("getModeratorPublicKey") {
            repository.getModeratorPublicKey(discordUserId)
        }
    }
    
    override suspend fun addModeratorPublicKey(discordUserId: String, publicKey: String): Boolean {
        return handleRepositoryOperation("addModeratorPublicKey") {
            repository.addModeratorPublicKey(discordUserId, publicKey)
        }
    }
    
    override suspend fun removeModeratorPublicKey(discordUserId: String): Boolean {
        return handleRepositoryOperation("removeModeratorPublicKey") {
            repository.removeModeratorPublicKey(discordUserId)
        }
    }
    
    override suspend fun updateModeratorPublicKey(discordUserId: String, publicKey: String): Boolean {
        return handleRepositoryOperation("updateModeratorPublicKey") {
            repository.updateModeratorPublicKey(discordUserId, publicKey)
        }
    }
    
    override suspend fun <T> inTransaction(block: suspend () -> T): T {
        return handleRepositoryOperation("inTransaction") {
            repository.inTransaction(block)
        }
    }
    
    override suspend fun validateAllConfigurations(): ConfigurationRepository.ValidationResult {
        return handleRepositoryOperation("validateAllConfigurations") {
            repository.validateAllConfigurations()
        }
    }
    
    override suspend fun validateDiscordConfiguration(): ConfigurationRepository.ValidationResult {
        return handleRepositoryOperation("validateDiscordConfiguration") {
            repository.validateDiscordConfiguration()
        }
    }
    
    override suspend fun validateLLMConfiguration(): ConfigurationRepository.ValidationResult {
        return handleRepositoryOperation("validateLLMConfiguration") {
            repository.validateLLMConfiguration()
        }
    }
    
    override suspend fun validateLoggingConfiguration(): ConfigurationRepository.ValidationResult {
        return handleRepositoryOperation("validateLoggingConfiguration") {
            repository.validateLoggingConfiguration()
        }
    }
    
    override suspend fun validateDatabaseConfiguration(): ConfigurationRepository.ValidationResult {
        return handleRepositoryOperation("validateDatabaseConfiguration") {
            repository.validateDatabaseConfiguration()
        }
    }
    
    override suspend fun getConfigurationAuditLog(limit: Int): List<ConfigurationRepository.AuditEntry> {
        return handleRepositoryOperation("getConfigurationAuditLog") {
            repository.getConfigurationAuditLog(limit)
        }
    }
    
    override suspend fun getConfigurationAuditLog(tableName: String, limit: Int): List<ConfigurationRepository.AuditEntry> {
        return handleRepositoryOperation("getConfigurationAuditLog") {
            repository.getConfigurationAuditLog(tableName, limit)
        }
    }
    
    override suspend fun healthCheck(): ConfigurationRepository.RepositoryHealth {
        return handleRepositoryOperation("healthCheck") {
            repository.healthCheck()
        }
    }
    
    /**
     * Handles repository operations with consistent exception handling and logging.
     */
    private suspend fun <T> handleRepositoryOperation(
        operation: String,
        context: Map<String, Any> = emptyMap(),
        block: suspend () -> T
    ): T {
        val operationContext = context + mapOf(
            "repository" to "ConfigurationRepository",
            "operation" to operation,
            "timestamp" to System.currentTimeMillis()
        )
        
        return try {
            logger.debug { "Starting repository operation: $operation" }
            val result = block()
            logger.debug { "Completed repository operation: $operation" }
            result
        } catch (e: Exception) {
            logger.error(e) { "Repository operation failed: $operation" }
            
            // Handle through centralized exception handler
            val handlingResult = ExceptionHandler.handleException(
                exception = e,
                context = operationContext,
                severity = BaseException.ErrorSeverity.ERROR
            )
            
            // If it's not a DatabaseException, wrap it
            if (e !is DatabaseException && e !is BaseException) {
                throw DatabaseException(
                    message = "Repository operation '$operation' failed",
                    cause = e,
                    sql = null
                )
            } else {
                throw e
            }
        }
    }
    
    /**
     * Creates a decorated repository with exception handling.
     */
    companion object {
        fun decorate(repository: ConfigurationRepository): ConfigurationRepository {
            return RepositoryDecorator(repository)
        }
    }
}