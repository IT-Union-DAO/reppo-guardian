package su.dunkan.config

/**
 * Logging configuration settings.
 * Contains all logging related configuration properties.
 */
data class LoggingConfiguration(
    /**
     * Path where dataset files should be stored.
     * Used for RLHF dataset generation and storage.
     */
    val datasetPath: String = "dataset",
    
    /**
     * Log level for application logging.
     * Valid values: TRACE, DEBUG, INFO, WARN, ERROR
     */
    val logLevel: String = "INFO",
    
    /**
     * Whether to enable JSON structured logging.
     * When true, logs are output in JSON format for better parsing.
     */
    val enableJsonLogging: Boolean = true,
    
    /**
     * Whether to enable debug logging for detailed troubleshooting.
     * When true, includes more detailed debug information.
     */
    val enableDebugLogging: Boolean = false,
    
    /**
     * Maximum size of log files in megabytes.
     * When reached, log files are rotated.
     */
    val maxLogFileSizeMb: Int = 100,
    
    /**
     * Maximum number of log files to keep.
     * Older files are deleted when this limit is reached.
     */
    val maxLogFiles: Int = 10,
    
    /**
     * Whether to log to console in addition to files.
     */
    val enableConsoleLogging: Boolean = true,
    
    /**
     * Whether to log performance metrics.
     * When true, includes timing and performance data in logs.
     */
    val enablePerformanceLogging: Boolean = false
) {
    /**
     * Validates logging configuration.
     * @throws ConfigurationException if configuration is invalid
     */
    fun validate() {
        if (datasetPath.isBlank()) {
            throw ConfigurationException("Dataset path cannot be blank")
        }
        
        val validLogLevels = setOf("TRACE", "DEBUG", "INFO", "WARN", "ERROR")
        if (!validLogLevels.contains(logLevel.uppercase())) {
            throw ConfigurationException("Log level must be one of: ${validLogLevels.joinToString()}")
        }
        
        if (maxLogFileSizeMb <= 0) {
            throw ConfigurationException("Max log file size must be positive")
        }
        
        if (maxLogFiles < 0) {
            throw ConfigurationException("Max log files cannot be negative")
        }
    }
    
    /**
     * Checks if configuration is complete and valid for production use.
     */
    fun isProductionReady(): Boolean {
        return try {
            validate()
            true
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Gets the log level as a java.util.logging.Level.
     */
    fun getLogLevel(): java.util.logging.Level {
        return when (logLevel.uppercase()) {
            "TRACE" -> java.util.logging.Level.FINEST
            "DEBUG" -> java.util.logging.Level.FINE
            "INFO" -> java.util.logging.Level.INFO
            "WARN" -> java.util.logging.Level.WARNING
            "ERROR" -> java.util.logging.Level.SEVERE
            else -> java.util.logging.Level.INFO
        }
    }
    
    companion object {
        /**
         * Creates default logging configuration.
         */
        fun defaults(): LoggingConfiguration = LoggingConfiguration()
        
        /**
         * Creates configuration for testing purposes.
         */
        fun forTesting(): LoggingConfiguration = LoggingConfiguration(
            datasetPath = "test-dataset",
            logLevel = "DEBUG",
            enableJsonLogging = false,
            enableDebugLogging = true,
            maxLogFileSizeMb = 10,
            maxLogFiles = 3,
            enableConsoleLogging = true,
            enablePerformanceLogging = true
        )
    }
}