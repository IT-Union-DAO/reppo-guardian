package su.dunkan.database

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.DatabaseConfiguration

private val logger = KotlinLogging.logger {}

/**
 * Initializes the database with proper schema and migrations.
 * Handles database creation, migration, and validation.
 */
class DatabaseInitializer(
    private val config: DatabaseConfiguration
) {
    private val databaseManager: DatabaseManager by lazy {
        DatabaseManager(config)
    }

    private val migrationManager: MigrationManager by lazy {
        MigrationManager(databaseManager.getDataSource())
    }

    /**
     * Initializes the database with schema and migrations.
     * @return true if initialization was successful, false otherwise
     */
    fun initialize(): Boolean {
        return try {
            logger.info { "Initializing database: ${config.jdbcUrl}" }
            
            // Test database connectivity first
            if (!databaseManager.testConnection()) {
                logger.error { "Database connectivity test failed" }
                return false
            }
            
            // Run migrations
            if (!migrationManager.migrate()) {
                logger.error { "Database migration failed" }
                return false
            }
            
            // Validate schema
            if (!migrationManager.validateSchema()) {
                logger.error { "Database schema validation failed" }
                return false
            }
            
            // Log migration info
            val migrationInfo = migrationManager.getCurrentVersion()
            logger.info { 
                "Database initialization completed. " +
                "Current version: ${migrationInfo.current}, " +
                "Applied migrations: ${migrationInfo.applied.size}" 
            }
            
            true
        } catch (e: Exception) {
            logger.error(e) { "Database initialization failed: ${e.message}" }
            false
        }
    }

    /**
     * Gets the database manager for further operations.
     */
    fun getDatabaseManager(): DatabaseManager = databaseManager

    /**
     * Gets the migration manager for migration operations.
     */
    fun getMigrationManager(): MigrationManager = migrationManager

    /**
     * Closes database resources.
     */
    fun close() {
        try {
            databaseManager.close()
            logger.info { "Database resources closed" }
        } catch (e: Exception) {
            logger.error(e) { "Error closing database resources: ${e.message}" }
        }
    }

    /**
     * Performs health check on the database.
     */
    fun healthCheck(): DatabaseHealth {
        return try {
            val connectionTest = databaseManager.testConnection()
            val schemaValid = migrationManager.validateSchema()
            val poolStats = databaseManager.getPoolStats()
            val migrationInfo = migrationManager.getCurrentVersion()
            
            DatabaseHealth(
                isHealthy = connectionTest && schemaValid,
                connectionTest = connectionTest,
                schemaValid = schemaValid,
                currentVersion = migrationInfo.current,
                pendingMigrations = migrationInfo.pending,
                poolStats = poolStats
            )
        } catch (e: Exception) {
            logger.error(e) { "Database health check failed: ${e.message}" }
            DatabaseHealth(
                isHealthy = false,
                connectionTest = false,
                schemaValid = false,
                currentVersion = "unknown",
                pendingMigrations = emptyList(),
                poolStats = null,
                error = e.message
            )
        }
    }

    /**
     * Health status of the database.
     */
    data class DatabaseHealth(
        val isHealthy: Boolean,
        val connectionTest: Boolean,
        val schemaValid: Boolean,
        val currentVersion: String,
        val pendingMigrations: List<String>,
        val poolStats: DatabaseManager.PoolStats?,
        val error: String? = null
    )
}