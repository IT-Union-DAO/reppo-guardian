package su.dunkan._database

import io.github.oshai.kotlinlogging.KotlinLogging
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.transactions.transaction

private val logger = KotlinLogging.logger {}

/**
 * Main database configuration and connection manager.
 * Configures SQLite with Expose ORM and runs Flyway migrations.
 */
object Database {
    private var database: Database? = null

    /**
     * Connects to SQLite database and configures performance settings.
     */
    fun connect(): Database {
        if (database == null) {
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

            database = db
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
        }
        return database!!
    }

    /**
     * Gets the current database instance.
     */
    fun getDatabase(): Database {
        return database ?: connect()
    }

    /**
     * Runs Flyway migrations on the database.
     */
    fun runMigrations() {
        try {
            Class.forName("org.sqlite.JDBC")

            // Ensure data directory exists before Flyway runs
            val dataDir = java.io.File("data")
            if (!dataDir.exists()) {
                dataDir.mkdirs()
                logger.info { "Created data directory for migrations: ${dataDir.absolutePath}" }
            }

            // Ensure database file exists before Flyway runs
            val dbFile = java.io.File("data/reppo_guardian.db")
            if (!dbFile.exists()) {
                dbFile.createNewFile()
                logger.info { "Created database file for migrations: ${dbFile.absolutePath}" }
            }

            val flyway = Flyway.configure()
                .dataSource("jdbc:sqlite:data/reppo_guardian.db", null, null)
                .locations("classpath:db/migration")
                .load()

            val result = flyway.migrate()
            logger.info { "Database migrations completed: ${result.migrationsExecuted} migrations applied" }
        } catch (e: Exception) {
            logger.error(e) { "Database migration failed: ${e.message}" }
            throw e
        }
    }
}