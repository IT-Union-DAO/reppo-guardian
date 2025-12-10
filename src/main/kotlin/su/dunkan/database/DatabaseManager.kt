package su.dunkan.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.DatabaseConfiguration
import javax.sql.DataSource

private val logger = KotlinLogging.logger {}

/**
 * Manages database connections using HikariCP connection pooling.
 * Provides reliable connection management with proper configuration and monitoring.
 */
class DatabaseManager(
    private val config: DatabaseConfiguration
) {
    private val dataSource: HikariDataSource by lazy {
        createDataSource()
    }

    /**
     * Gets the configured DataSource for database operations.
     */
    fun getDataSource(): DataSource = dataSource

    /**
     * Closes the database connection pool.
     */
    fun close() {
        try {
            dataSource.close()
            logger.info { "Database connection pool closed" }
        } catch (e: Exception) {
            logger.error(e) { "Error closing database connection pool: ${e.message}" }
        }
    }

    /**
     * Gets connection pool statistics for monitoring.
     */
    fun getPoolStats(): PoolStats {
        return PoolStats(
            activeConnections = dataSource.hikariPoolMXBean.activeConnections,
            idleConnections = dataSource.hikariPoolMXBean.idleConnections,
            totalConnections = dataSource.hikariPoolMXBean.totalConnections,
            threadsAwaitingConnection = dataSource.hikariPoolMXBean.threadsAwaitingConnection,
            maxPoolSize = dataSource.hikariConfig.maximumPoolSize,
            minIdle = dataSource.hikariConfig.minimumIdle
        )
    }

    /**
     * Tests database connectivity.
     */
    fun testConnection(): Boolean {
        return try {
            dataSource.connection.use { connection ->
                connection.isValid(5) // 5 second timeout
            }.also { isValid ->
                if (isValid) {
                    logger.info { "Database connection test successful" }
                } else {
                    logger.error { "Database connection test failed" }
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Database connection test failed: ${e.message}" }
            false
        }
    }

    private fun createDataSource(): HikariDataSource {
        val hikariConfig = HikariConfig().apply {
            // Connection configuration
            jdbcUrl = config.jdbcUrl
            driverClassName = "org.sqlite.JDBC"
            
            // Pool configuration
            maximumPoolSize = config.maximumPoolSize
            minimumIdle = 1
            connectionTimeout = config.connectionTimeout
            idleTimeout = 600000 // 10 minutes
            maxLifetime = 1800000 // 30 minutes
            
            // SQLite specific configuration
            addDataSourceProperty("journal_mode", "WAL")
            addDataSourceProperty("synchronous", "NORMAL")
            addDataSourceProperty("cache_size", "10000")
            addDataSourceProperty("temp_store", "MEMORY")
            
            // Connection testing
            connectionTestQuery = "SELECT 1"
            validationTimeout = 5000
            
            // Pool naming for monitoring
            poolName = "ReppoGuardianPool"
            
            // Performance tuning
            leakDetectionThreshold = 60000 // 1 minute
        }

        return HikariDataSource(hikariConfig).also { dataSource ->
            logger.info { 
                "Database connection pool initialized: " +
                "url=${config.jdbcUrl}, " +
                "maxPoolSize=${config.maximumPoolSize}, " +
                "timeout=${config.connectionTimeout}ms" 
            }
        }
    }

    /**
     * Statistics about the connection pool.
     */
    data class PoolStats(
        val activeConnections: Int,
        val idleConnections: Int,
        val totalConnections: Int,
        val threadsAwaitingConnection: Int,
        val maxPoolSize: Int,
        val minIdle: Int
    )
}