package su.dunkan.config

/**
 * Database configuration settings.
 * Contains all database related configuration properties.
 */
data class DatabaseConfiguration(
    /**
     * JDBC URL for database connection.
     * Examples: "jdbc:sqlite:reppo-guardian.db", "jdbc:sqlite:/path/to/database.db"
     */
    val jdbcUrl: String = "jdbc:sqlite:reppo-guardian.db",
    
    /**
     * Maximum number of connections in the connection pool.
     * Controls how many concurrent database connections can be created.
     */
    val maximumPoolSize: Int = 10,
    
    /**
     * Connection timeout in milliseconds.
     * How long to wait for a connection from the pool.
     */
    val connectionTimeout: Long = 30000,
    
    /**
     * Maximum time a connection can be idle before being closed.
     * Helps prevent connection leaks.
     */
    val idleTimeout: Long = 600000, // 10 minutes
    
    /**
     * Maximum lifetime of a connection in milliseconds.
     * Connections are closed and recreated after this time.
     */
    val maxLifetime: Long = 1800000, // 30 minutes
    
    /**
     * Minimum number of idle connections to maintain in the pool.
     * Helps with performance by keeping connections ready.
     */
    val minimumIdle: Int = 1,
    
    /**
     * Whether to enable connection leak detection.
     * When enabled, logs warnings for connections that are not closed.
     */
    val enableLeakDetection: Boolean = true,
    
    /**
     * Leak detection threshold in milliseconds.
     * How long a connection can be open before being considered a leak.
     */
    val leakDetectionThreshold: Long = 60000, // 1 minute
    
    /**
     * Whether to enable database query logging.
     * When true, logs all SQL queries for debugging.
     */
    val enableQueryLogging: Boolean = false,
    
    /**
     * Whether to run database in memory mode for testing.
     * When true, uses in-memory SQLite database.
     */
    val inMemory: Boolean = false
) {
    /**
     * Validates database configuration.
     * @throws ConfigurationException if configuration is invalid
     */
    fun validate() {
        if (jdbcUrl.isBlank()) {
            throw ConfigurationException("JDBC URL cannot be blank")
        }
        
        if (!jdbcUrl.startsWith("jdbc:sqlite:")) {
            throw ConfigurationException("JDBC URL must start with 'jdbc:sqlite:'")
        }
        
        if (maximumPoolSize <= 0) {
            throw ConfigurationException("Maximum pool size must be positive")
        }
        
        if (connectionTimeout <= 0) {
            throw ConfigurationException("Connection timeout must be positive")
        }
        
        if (idleTimeout <= 0) {
            throw ConfigurationException("Idle timeout must be positive")
        }
        
        if (maxLifetime <= 0) {
            throw ConfigurationException("Max lifetime must be positive")
        }
        
        if (minimumIdle < 0) {
            throw ConfigurationException("Minimum idle cannot be negative")
        }
        
        if (minimumIdle > maximumPoolSize) {
            throw ConfigurationException("Minimum idle cannot be greater than maximum pool size")
        }
        
        if (leakDetectionThreshold <= 0) {
            throw ConfigurationException("Leak detection threshold must be positive")
        }
    }
    
    /**
     * Checks if configuration is complete and valid for production use.
     */
    fun isProductionReady(): Boolean {
        return try {
            validate()
            !inMemory // In-memory databases are not for production
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Gets the actual JDBC URL to use (handles in-memory mode).
     */
    fun getEffectiveJdbcUrl(): String {
        return if (inMemory) {
            "jdbc:sqlite::memory:"
        } else {
            jdbcUrl
        }
    }
    
    companion object {
        /**
         * Creates default database configuration.
         */
        fun defaults(): DatabaseConfiguration = DatabaseConfiguration()
        
        /**
         * Creates configuration for testing purposes.
         */
        fun forTesting(): DatabaseConfiguration = DatabaseConfiguration(
            jdbcUrl = "jdbc:sqlite::memory:",
            maximumPoolSize = 5,
            connectionTimeout = 5000,
            idleTimeout = 30000,
            maxLifetime = 60000,
            minimumIdle = 1,
            enableLeakDetection = false,
            leakDetectionThreshold = 30000,
            enableQueryLogging = true,
            inMemory = true
        )
        
        /**
         * Creates configuration for in-memory testing.
         */
        fun inMemory(): DatabaseConfiguration = DatabaseConfiguration(
            jdbcUrl = "jdbc:sqlite::memory:",
            maximumPoolSize = 1,
            connectionTimeout = 5000,
            idleTimeout = 10000,
            maxLifetime = 30000,
            minimumIdle = 0,
            enableLeakDetection = false,
            leakDetectionThreshold = 30000,
            enableQueryLogging = false,
            inMemory = true
        )
    }
}