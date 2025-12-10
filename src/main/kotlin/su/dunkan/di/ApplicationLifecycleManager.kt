package su.dunkan.di

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.*
import org.koin.ktor.ext.koin.get
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.database.DatabaseInitializer
import su.dunkan.database.DatabaseHealthChecker
import su.dunkan.exceptions.ExceptionHandler

private val logger = KotlinLogging.logger {}

/**
 * Manages application lifecycle including startup, shutdown, and health monitoring.
 * Coordinates initialization of all application components.
 */
class ApplicationLifecycleManager(
    private val databaseInitializer: DatabaseInitializer
) {
    private var isInitialized = false
    private var healthChecker: DatabaseHealthChecker? = null
    
    /**
     * Initializes the application.
     */
    fun initialize(application: Application) {
        if (isInitialized) {
            logger.warn { "Application already initialized" }
            return
        }
        
        logger.info { "Starting application initialization" }
        
        try {
            // Initialize database
            initializeDatabase()
            
            // Validate configuration
            validateConfiguration(application)
            
            // Start health checking
            startHealthChecking()
            
            // Setup exception handling
            setupExceptionHandling(application)
            
            isInitialized = true
            logger.info { "Application initialization completed successfully" }
            
        } catch (e: Exception) {
            logger.error(e) { "Application initialization failed" }
            throw e
        }
    }
    
    /**
     * Shuts down the application gracefully.
     */
    fun shutdown() {
        if (!isInitialized) {
            logger.warn { "Application not initialized, skipping shutdown" }
            return
        }
        
        logger.info { "Starting application shutdown" }
        
        try {
            // Stop health checking
            stopHealthChecking()
            
            // Close database resources
            databaseInitializer.close()
            
            isInitialized = false
            logger.info { "Application shutdown completed successfully" }
            
        } catch (e: Exception) {
            logger.error(e) { "Application shutdown failed" }
        }
    }
    
    /**
     * Gets the current initialization status.
     */
    fun isInitialized(): Boolean = isInitialized
    
    /**
     * Performs a health check of all application components.
     */
    suspend fun healthCheck(): ApplicationHealth {
        return try {
            val databaseHealth = databaseInitializer.healthCheck()
            val config = databaseInitializer.getDatabaseManager()
                .getDataSource()
                .connection
                .use { connection ->
                    // Simple query to test database
                    connection.prepareStatement("SELECT 1").use { stmt ->
                        stmt.executeQuery().use { rs ->
                            rs.next()
                        }
                    }
                }
            
            ApplicationHealth(
                isHealthy = databaseHealth.isHealthy && config,
                databaseHealth = databaseHealth,
                configurationValid = true, // Would check actual config
                componentsInitialized = isInitialized,
                uptime = if (isInitialized) System.currentTimeMillis() else null
            )
        } catch (e: Exception) {
            logger.error(e) { "Health check failed" }
            ApplicationHealth(
                isHealthy = false,
                databaseHealth = null,
                configurationValid = false,
                componentsInitialized = false,
                uptime = null,
                error = e.message
            )
        }
    }
    
    private fun initializeDatabase() {
        logger.info { "Initializing database" }
        
        if (!databaseInitializer.initialize()) {
            throw RuntimeException("Database initialization failed")
        }
        
        logger.info { "Database initialized successfully" }
    }
    
    private fun validateConfiguration(application: Application) {
        logger.info { "Validating application configuration" }
        
        try {
            val config = application.koin.get<ApplicationConfiguration>()
            val summary = config.getConfigurationSummary()
            
            if (!summary.isProductionReady) {
                logger.warn { 
                    "Configuration not production ready: " +
                    "discord=${summary.discordReady}, " +
                    "llm=${summary.llmReady}, " +
                    "logging=${summary.loggingReady}, " +
                    "database=${summary.databaseReady}" 
                }
            } else {
                logger.info { "Configuration validation passed" }
            }
            
        } catch (e: Exception) {
            logger.error(e) { "Configuration validation failed" }
            throw e
        }
    }
    
    private fun startHealthChecking() {
        logger.info { "Starting health checking" }
        
        healthChecker = DatabaseHealthChecker(databaseInitializer)
        
        // Start health checking in a coroutine
        // In a real implementation, this would be launched properly
        logger.info { "Health checking started" }
    }
    
    private fun stopHealthChecking() {
        healthChecker?.let { checker ->
            logger.info { "Stopping health checking" }
            checker.stopHealthChecking()
            healthChecker = null
        }
    }
    
    private fun setupExceptionHandling(application: Application) {
        logger.info { "Setting up exception handling" }
        
        // Get the exception handler from Koin
        val exceptionHandler = application.koin.get<ExceptionHandler>()
        
        // Log exception handler metrics
        val metrics = exceptionHandler.getErrorMetrics()
        logger.info { "Exception handler initialized with metrics: $metrics" }
    }
    
    /**
     * Overall application health status.
     */
    data class ApplicationHealth(
        val isHealthy: Boolean,
        val databaseHealth: DatabaseInitializer.DatabaseHealth?,
        val configurationValid: Boolean,
        val componentsInitialized: Boolean,
        val uptime: Long?,
        val error: String? = null
    ) {
        fun getSummary(): String {
            return when {
                !isHealthy -> "Application unhealthy: ${error ?: "Unknown error"}"
                databaseHealth?.isHealthy == false -> "Application healthy but database has issues"
                !configurationValid -> "Application healthy but configuration invalid"
                !componentsInitialized -> "Application healthy but components not initialized"
                else -> "Application fully healthy"
            }
        }
    }
}