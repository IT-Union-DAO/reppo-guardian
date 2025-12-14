package su.dunkan.di

import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import su.dunkan._database.DatabaseMigrationService

private val logger = KotlinLogging.logger {}

/**
 * Main database configuration and connection manager.
 * Configures SQLite with Exposed ORM and Exposed migration utilities.
 */
@Module
@Configuration
class DatabaseModule {
    /**
     * Connects to SQLite database and configures performance settings.
     */
    @Single(createdAtStart = true)
    fun connect(): Database {
        // Ensure data directory exists
        val dataDir = java.io.File("data")
        if (!dataDir.exists()) {
            dataDir.mkdirs()
            logger.info { "Created data directory: ${dataDir.absolutePath}" }
        }

        val dbPath = "jdbc:sqlite:data/reppo_guardian.db"
        val dbFile = java.io.File("data/reppo_guardian.db")

        // Create database file if it doesn't exist
        if (!dbFile.exists()) {
            dbFile.createNewFile()
            logger.info { "Created database file: ${dbFile.absolutePath}" }
        }

        logger.info { "Connecting to database at: $dbPath" }
        val db = Database.connect(
            url = dbPath,
            driver = "org.sqlite.JDBC"
        )

        // Configure SQLite for better performance
        // We need to execute PRAGMA statements directly without prepared statements
        try {
            val connection = java.sql.DriverManager.getConnection(dbPath)
            val statement = connection.createStatement()

            // Execute each PRAGMA separately
            statement.execute("PRAGMA foreign_keys = ON")
            statement.execute("PRAGMA journal_mode = WAL")
            statement.execute("PRAGMA synchronous = NORMAL")
            statement.execute("PRAGMA cache_size = 10000")
            statement.execute("PRAGMA temp_store = MEMORY")

            statement.close()
            connection.close()
            logger.debug { "SQLite performance PRAGMAs configured" }
        } catch (e: Exception) {
            logger.warn(e) { "Failed to configure SQLite PRAGMAs: ${e.message}" }
        }

        logger.info { "Database connected successfully at: ${dbPath}" }

        // Test database connection
        transaction(db) {
            val result = exec("SELECT 1") { rs ->
                if (rs.next()) {
                    rs.getInt(1)
                } else {
                    null
                }
            }
            logger.info { "Database connection test successful: $result" }
        }
        return db
    }

    /**
     * Provides database migration service.
     */
    @Single
    fun migrationService(database: Database): DatabaseMigrationService {
        return DatabaseMigrationService(database)
    }

    /**
     * Initializes database with migrations.
     */
    @Single(createdAtStart = true)
    fun initializeDatabase(
        database: Database,
        migrationService: DatabaseMigrationService
    ) {
        logger.info { "Initializing database with Exposed migrations..." }
        try {
            migrationService.runMigrations(safeMode = true)
            logger.info { "Database initialization completed successfully" }
        } catch (e: Exception) {
            logger.error(e) { "Database initialization failed: ${e.message}" }
            throw e
        }
    }
}