package su.dunkan.database

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.delay
import su.dunkan.exceptions.ExceptionHandler

private val logger = KotlinLogging.logger {}

/**
 * Periodic health checker for database connectivity and performance.
 * Monitors database health and provides alerts for issues.
 */
class DatabaseHealthChecker(
    private val databaseInitializer: DatabaseInitializer
) {
    private var isRunning = false
    private var lastHealthCheck: DatabaseInitializer.DatabaseHealth? = null
    
    /**
     * Starts periodic health checking.
     */
    suspend fun startHealthChecking(intervalMs: Long = 60000) { // 1 minute default
        if (isRunning) {
            logger.warn { "Health checking is already running" }
            return
        }
        
        isRunning = true
        logger.info { "Starting database health checking with interval ${intervalMs}ms" }
        
        while (isRunning) {
            try {
                val health = databaseInitializer.healthCheck()
                lastHealthCheck = health
                
                if (!health.isHealthy) {
                    handleUnhealthyDatabase(health)
                } else {
                    logger.debug { "Database health check passed" }
                }
                
                delay(intervalMs)
            } catch (e: Exception) {
                logger.error(e) { "Health check failed" }
                ExceptionHandler.handleException(e, mapOf("operation" to "healthCheck"))
            }
        }
    }
    
    /**
     * Stops periodic health checking.
     */
    fun stopHealthChecking() {
        isRunning = false
        logger.info { "Stopped database health checking" }
    }
    
    /**
     * Gets the last health check result.
     */
    fun getLastHealthCheck(): DatabaseInitializer.DatabaseHealth? = lastHealthCheck
    
    /**
     * Performs an immediate health check.
     */
    suspend fun checkHealthNow(): DatabaseInitializer.DatabaseHealth {
        return try {
            val health = databaseInitializer.healthCheck()
            lastHealthCheck = health
            health
        } catch (e: Exception) {
            logger.error(e) { "Immediate health check failed" }
            ExceptionHandler.handleException(e, mapOf("operation" to "immediateHealthCheck"))
            DatabaseInitializer.DatabaseHealth(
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
    
    private fun handleUnhealthyDatabase(health: DatabaseInitializer.DatabaseHealth) {
        logger.warn { 
            "Database health check failed: " +
            "connection=${health.connectionTest}, " +
            "schema=${health.schemaValid}, " +
            "version=${health.currentVersion}, " +
            "error=${health.error}" 
        }
        
        when {
            !health.connectionTest -> {
                logger.error { "Database connection failed - check database server and network" }
                // Could trigger alerts here
            }
            !health.schemaValid -> {
                logger.error { "Database schema validation failed - run migrations" }
                // Could trigger migration here
            }
            health.pendingMigrations.isNotEmpty() -> {
                logger.warn { "Pending migrations: ${health.pendingMigrations}" }
                // Could trigger migration here
            }
            health.poolStats?.let { stats ->
                if (stats.threadsAwaitingConnection > 0) {
                    logger.warn { "Database pool under pressure: ${stats.threadsAwaitingConnection} threads waiting" }
                }
            }
        }
    }
}