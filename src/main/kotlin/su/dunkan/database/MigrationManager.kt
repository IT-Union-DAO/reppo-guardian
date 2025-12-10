package su.dunkan.database

import io.github.oshai.kotlinlogging.KotlinLogging
import org.flywaydb.core.Flyway
import org.flywaydb.core.api.configuration.FluentConfiguration
import javax.sql.DataSource

private val logger = KotlinLogging.logger {}

/**
 * Manages database migrations using Flyway.
 * Provides automatic schema migration with versioning and rollback capabilities.
 */
class MigrationManager(
    private val dataSource: DataSource
) {
    private val flyway: Flyway = createFlywayConfiguration()

    /**
     * Runs all pending migrations to bring database to latest version.
     * @return true if migrations were successful, false otherwise
     */
    fun migrate(): Boolean {
        return try {
            logger.info { "Starting database migration" }
            
            val result = flyway.migrate()
            logger.info { "Database migration completed. ${result.migrationsExecuted} migrations executed." }
            
            // Validate schema after migration
            validateSchema()
            
            true
        } catch (e: Exception) {
            logger.error(e) { "Database migration failed: ${e.message}" }
            false
        }
    }

    /**
     * Gets current migration version information.
     */
    fun getCurrentVersion(): MigrationInfo {
        return try {
            val info = flyway.info()
            MigrationInfo(
                current = info.current()?.version?.description ?: "0",
                pending = info.pending()?.map { it.version?.description ?: "unknown" } ?: emptyList(),
                applied = info.applied()?.map { it.version?.description ?: "unknown" } ?: emptyList()
            )
        } catch (e: Exception) {
            logger.error(e) { "Failed to get migration info: ${e.message}" }
            MigrationInfo("0", emptyList(), emptyList())
        }
    }

    /**
     * Validates the current database schema against migrations.
     */
    fun validateSchema(): Boolean {
        return try {
            val validationResult = flyway.validateWithResult()
            if (validationResult.validationSuccessful) {
                logger.info { "Database schema validation successful" }
                true
            } else {
                logger.error { "Database schema validation failed: ${validationResult.validationDetails}" }
                false
            }
        } catch (e: Exception) {
            logger.error(e) { "Schema validation failed: ${e.message}" }
            false
        }
    }

    /**
     * Creates a clean database (for testing purposes).
     * WARNING: This will delete all data!
     */
    fun clean(): Boolean {
        return try {
            logger.warn { "Cleaning database - all data will be deleted" }
            flyway.clean()
            true
        } catch (e: Exception) {
            logger.error(e) { "Database clean failed: ${e.message}" }
            false
        }
    }

    /**
     * Repairs the Flyway schema history table.
     */
    fun repair(): Boolean {
        return try {
            logger.info { "Repairing Flyway schema history" }
            flyway.repair()
            true
        } catch (e: Exception) {
            logger.error(e) { "Flyway repair failed: ${e.message}" }
            false
        }
    }

    private fun createFlywayConfiguration(): Flyway {
        return FluentConfiguration()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .baselineOnMigrate(true)
            .baselineVersion("0")
            .validateOnMigrate(true)
            .outOfOrder(false)
            .load()
    }

    /**
     * Information about migration state.
     */
    data class MigrationInfo(
        val current: String,
        val pending: List<String>,
        val applied: List<String>
    )
}