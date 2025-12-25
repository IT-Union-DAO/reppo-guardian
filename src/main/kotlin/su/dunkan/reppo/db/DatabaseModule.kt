package su.dunkan.di

import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import su.dunkan._database.DatabaseMigrationService
import su.dunkan._database.tables.SettingCodesTable
import su.dunkan._database.tables.SettingCodesTable.key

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

            // Initialize SettingCodesTable with required entries
            initializeSettingCodesTable(database)

            logger.info { "Database initialization completed successfully" }
        } catch (e: Exception) {
            logger.error(e) { "Database initialization failed: ${e.message}" }
            throw e
        }
    }

    /**
     * Initializes the SettingCodesTable with required setting entries if they don't exist.
     * This ensures the required settings are available in the setting dictionary.
     */
    private fun initializeSettingCodesTable(database: Database) {
        transaction(database) {
            logger.info { "Initializing SettingCodesTable entries..." }

            // Insert AI_MODEL setting (key = 1)
            if (SettingCodesTable.select(key).where { key eq 1L }.empty()) {
                SettingCodesTable.insert {
                    it[key] = 1L
                    it[description] =
                        "The AI model used for scam classification (e.g., xiaomi/mimo-v2-flash:free, gpt-4-turbo, claude-3-opus)"
                }
                logger.info { "Inserted AI_MODEL setting entry (key=1)" }
            } else {
                logger.debug { "AI_MODEL setting entry (key=1) already exists" }
            }

            // Insert OPENROUTER_API_KEY setting (key = 2)
            if (SettingCodesTable.select(key).where { key eq 2L }.empty()) {
                SettingCodesTable.insert {
                    it[key] = 2L
                    it[description] = "The OpenRouter API key for LLM classification (encrypted at rest)"
                }
                logger.info { "Inserted OPENROUTER_API_KEY setting entry (key=2)" }
            } else {
                logger.debug { "OPENROUTER_API_KEY setting entry (key=2) already exists" }
            }

            // Insert SHADOW_CHANNEL_ID setting (key = 3)
            if (SettingCodesTable.select(key).where { key eq 3L }.empty()) {
                SettingCodesTable.insert {
                    it[key] = 3L
                    it[description] = "The Discord channel ID for shadow copies of removed scam messages"
                }
                logger.info { "Inserted SHADOW_CHANNEL_ID setting entry (key=3)" }
            } else {
                logger.debug { "SHADOW_CHANNEL_ID setting entry (key=3) already exists" }
            }

            logger.info { "SettingCodesTable initialization completed" }
        }
    }
}