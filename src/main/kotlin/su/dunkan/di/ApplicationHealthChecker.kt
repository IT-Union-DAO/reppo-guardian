package su.dunkan.di

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.database.DatabaseHealthChecker
import su.dunkan.database.DatabaseInitializer
import su.dunkan.exceptions.ExceptionHandler
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private val logger = KotlinLogging.logger {}

/**
 * Comprehensive application health checker that monitors all system components.
 * Provides periodic health checks and real-time status reporting.
 */
class ApplicationHealthChecker(
    private val databaseInitializer: DatabaseInitializer,
    private val applicationConfiguration: ApplicationConfiguration,
    private val exceptionHandler: ExceptionHandler
) {
    private val isRunning = AtomicBoolean(false)
    private val lastHealthCheck = AtomicReference<HealthCheckResult>(HealthCheckResult.uninitialized())
    private val scheduler: ScheduledExecutorService = Executors.newScheduledThreadPool(2)
    
    private val databaseHealthChecker = DatabaseHealthChecker(databaseInitializer)
    
    /**
     * Starts periodic health checking.
     */
    fun startHealthChecking(intervalSeconds: Long = 60) {
        if (isRunning.compareAndSet(false, true)) {
            logger.info { "Starting application health checking with ${intervalSeconds}s interval" }
            
            // Schedule periodic health checks
            scheduler.scheduleAtFixedRate(
                { performHealthCheck() },
                intervalSeconds,
                intervalSeconds,
                TimeUnit.SECONDS
            )
            
            // Perform initial health check
            scheduler.submit { performHealthCheck() }
        } else {
            logger.warn { "Health checking already running" }
        }
    }
    
    /**
     * Stops health checking.
     */
    fun stopHealthChecking() {
        if (isRunning.compareAndSet(true, false)) {
            logger.info { "Stopping application health checking" }
            
            databaseHealthChecker.stopHealthChecking()
            scheduler.shutdown()
            
            try {
                if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow()
                }
            } catch (e: InterruptedException) {
                scheduler.shutdownNow()
                Thread.currentThread().interrupt()
            }
        }
    }
    
    /**
     * Gets the current health status.
     */
    fun getCurrentHealth(): HealthCheckResult = lastHealthCheck.get()
    
    /**
     * Performs an immediate health check.
     */
    suspend fun performHealthCheck(): HealthCheckResult {
        logger.debug { "Performing application health check" }
        
        val startTime = System.currentTimeMillis()
        val componentResults = mutableMapOf<String, ComponentHealth>()
        
        try {
            // Check database health
            componentResults["database"] = checkDatabaseHealth()
            
            // Check configuration health
            componentResults["configuration"] = checkConfigurationHealth()
            
            // Check exception handler health
            componentResults["exception_handler"] = checkExceptionHandlerHealth()
            
            // Determine overall health
            val overallHealth = determineOverallHealth(componentResults)
            val duration = System.currentTimeMillis() - startTime
            
            val result = HealthCheckResult(
                timestamp = startTime,
                isHealthy = overallHealth.isHealthy,
                overallStatus = overallHealth.status,
                componentResults = componentResults,
                durationMs = duration,
                uptime = if (overallHealth.isHealthy) startTime else null
            )
            
            lastHealthCheck.set(result)
            logger.info { "Health check completed in ${duration}ms: ${overallHealth.status}" }
            
            return result
            
        } catch (e: Exception) {
            logger.error(e) { "Health check failed" }
            
            val result = HealthCheckResult(
                timestamp = startTime,
                isHealthy = false,
                overallStatus = HealthStatus.CRITICAL,
                componentResults = componentResults,
                durationMs = System.currentTimeMillis() - startTime,
                error = e.message
            )
            
            lastHealthCheck.set(result)
            return result
        }
    }
    
    /**
     * Gets health metrics for monitoring.
     */
    fun getHealthMetrics(): HealthMetrics {
        val current = lastHealthCheck.get()
        val exceptionMetrics = exceptionHandler.getErrorMetrics()
        
        return HealthMetrics(
            lastCheckTimestamp = current.timestamp,
            isHealthy = current.isHealthy,
            uptime = current.uptime,
            componentCount = current.componentResults.size,
            healthyComponents = current.componentResults.values.count { it.isHealthy },
            totalExceptions = exceptionMetrics.totalExceptions,
            criticalExceptions = exceptionMetrics.criticalExceptions,
            recoveryAttempts = exceptionMetrics.recoveryAttempts
        )
    }
    
    private suspend fun checkDatabaseHealth(): ComponentHealth {
        return try {
            val dbHealth = databaseInitializer.healthCheck()
            ComponentHealth(
                name = "database",
                isHealthy = dbHealth.isHealthy,
                status = if (dbHealth.isHealthy) ComponentStatus.HEALTHY else ComponentStatus.DEGRADED,
                details = mapOf(
                    "connection_valid" to dbHealth.isHealthy,
                    "connection_pool_size" to dbHealth.activeConnections,
                    "idle_connections" to dbHealth.idleConnections,
                    "total_connections" to dbHealth.totalConnections
                ),
                error = if (!dbHealth.isHealthy) "Database connection issues" else null
            )
        } catch (e: Exception) {
            ComponentHealth(
                name = "database",
                isHealthy = false,
                status = ComponentStatus.UNHEALTHY,
                error = e.message
            )
        }
    }
    
    private fun checkConfigurationHealth(): ComponentHealth {
        return try {
            val summary = applicationConfiguration.getConfigurationSummary()
            val isHealthy = summary.isProductionReady
            
            ComponentHealth(
                name = "configuration",
                isHealthy = isHealthy,
                status = if (isHealthy) ComponentStatus.HEALTHY else ComponentStatus.DEGRADED,
                details = mapOf(
                    "discord_ready" to summary.discordReady,
                    "llm_ready" to summary.llmReady,
                    "logging_ready" to summary.loggingReady,
                    "database_ready" to summary.databaseReady,
                    "production_ready" to summary.isProductionReady
                ),
                error = if (!isHealthy) "Configuration not production ready" else null
            )
        } catch (e: Exception) {
            ComponentHealth(
                name = "configuration",
                isHealthy = false,
                status = ComponentStatus.UNHEALTHY,
                error = e.message
            )
        }
    }
    
    private fun checkExceptionHandlerHealth(): ComponentHealth {
        return try {
            val metrics = exceptionHandler.getErrorMetrics()
            val isHealthy = metrics.criticalExceptions == 0
            
            ComponentHealth(
                name = "exception_handler",
                isHealthy = isHealthy,
                status = if (isHealthy) ComponentStatus.HEALTHY else ComponentStatus.DEGRADED,
                details = mapOf(
                    "total_exceptions" to metrics.totalExceptions,
                    "critical_exceptions" to metrics.criticalExceptions,
                    "recovery_attempts" to metrics.recoveryAttempts,
                    "successful_recoveries" to metrics.successfulRecoveries
                ),
                error = if (!isHealthy) "Critical exceptions detected" else null
            )
        } catch (e: Exception) {
            ComponentHealth(
                name = "exception_handler",
                isHealthy = false,
                status = ComponentStatus.UNHEALTHY,
                error = e.message
            )
        }
    }
    
    private fun determineOverallHealth(components: Map<String, ComponentHealth>): OverallHealth {
        val healthyCount = components.values.count { it.isHealthy }
        val totalCount = components.size
        val hasUnhealthy = components.values.any { it.status == ComponentStatus.UNHEALTHY }
        val hasDegraded = components.values.any { it.status == ComponentStatus.DEGRADED }
        
        return when {
            hasUnhealthy -> OverallHealth(false, HealthStatus.CRITICAL)
            healthyCount == totalCount -> OverallHealth(true, HealthStatus.HEALTHY)
            hasDegraded -> OverallHealth(true, HealthStatus.DEGRADED)
            else -> OverallHealth(false, HealthStatus.UNKNOWN)
        }
    }
    
    /**
     * Result of a health check operation.
     */
    data class HealthCheckResult(
        val timestamp: Long,
        val isHealthy: Boolean,
        val overallStatus: HealthStatus,
        val componentResults: Map<String, ComponentHealth>,
        val durationMs: Long,
        val uptime: Long? = null,
        val error: String? = null
    ) {
        companion object {
            fun uninitialized() = HealthCheckResult(
                timestamp = 0,
                isHealthy = false,
                overallStatus = HealthStatus.UNKNOWN,
                componentResults = emptyMap(),
                durationMs = 0
            )
        }
        
        fun getSummary(): String {
            return when (overallStatus) {
                HealthStatus.HEALTHY -> "All systems operational"
                HealthStatus.DEGRADED -> "Some systems degraded but functional"
                HealthStatus.CRITICAL -> "Critical system failures detected"
                HealthStatus.UNKNOWN -> "Health status unknown"
            }
        }
    }
    
    /**
     * Health status of a specific component.
     */
    data class ComponentHealth(
        val name: String,
        val isHealthy: Boolean,
        val status: ComponentStatus,
        val details: Map<String, Any> = emptyMap(),
        val error: String? = null
    )
    
    /**
     * Overall health assessment.
     */
    private data class OverallHealth(
        val isHealthy: Boolean,
        val status: HealthStatus
    )
    
    /**
     * Health metrics for monitoring dashboards.
     */
    data class HealthMetrics(
        val lastCheckTimestamp: Long,
        val isHealthy: Boolean,
        val uptime: Long?,
        val componentCount: Int,
        val healthyComponents: Int,
        val totalExceptions: Long,
        val criticalExceptions: Long,
        val recoveryAttempts: Long
    )
    
    /**
     * Overall health status levels.
     */
    enum class HealthStatus {
        HEALTHY,
        DEGRADED,
        CRITICAL,
        UNKNOWN
    }
    
    /**
     * Component health status levels.
     */
    enum class ComponentStatus {
        HEALTHY,
        DEGRADED,
        UNHEALTHY
    }
}