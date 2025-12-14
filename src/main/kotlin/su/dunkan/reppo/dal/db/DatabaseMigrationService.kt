package su.dunkan._database

import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.migration.jdbc.MigrationUtils
import su.dunkan._database.tables.ScamLogTable
import su.dunkan._database.tables.SettingsTable
import su.dunkan._database.tables.SettingKeysTable
import su.dunkan._database.tables.SettingTypesTable

private val logger = KotlinLogging.logger {}

/**
 * Database migration service using Exposed MigrationUtils.
 * Handles database schema migrations with SQLite-specific safety constraints.
 */
class DatabaseMigrationService(private val database: Database) {

    /**
     * Runs database migrations to align schema with Exposed table definitions.
     *
     * @param safeMode If true, filters out destructive operations (DROP COLUMN, DROP TABLE)
     *                 for SQLite compatibility. Recommended to keep enabled.
     */
    fun runMigrations(safeMode: Boolean = true) {
        transaction(database) {
            logger.info { "Starting database migrations with Exposed MigrationUtils..." }

            // Get all required migration statements from MigrationUtils
            val allStatements =
                MigrationUtils.statementsRequiredForDatabaseMigration(
                    ScamLogTable,
                    SettingsTable,
                    SettingKeysTable,
                    SettingTypesTable,
                    withLogs = true
                )

            // Filter statements based on safe mode
            val statementsToExecute = if (safeMode) {
                filterSafeStatements(allStatements)
            } else {
                allStatements
            }

            if (statementsToExecute.isEmpty()) {
                logger.info { "Database schema is already up to date. No migrations needed." }
                return@transaction
            }

            // Execute migration statements
            logger.info { "Executing ${statementsToExecute.size} migration statement(s)..." }
            statementsToExecute.forEachIndexed { index, statement ->
                try {
                    logger.debug { "Executing migration ${index + 1}/${statementsToExecute.size}: $statement" }
                    exec(statement)
                    logger.debug { "Migration ${index + 1} executed successfully" }
                } catch (e: Exception) {
                    logger.error(e) { "Failed to execute migration ${index + 1}: $statement" }
                    throw e
                }
            }

            logger.info { "All ${statementsToExecute.size} migration(s) executed successfully" }
        }
    }

    /**
     * Validates database schema and logs warnings for potential issues.
     * Does not fail on validation errors - only for informational purposes.
     */
    fun validateSchema() {
        transaction(database) {
            logger.info { "Validating database schema..." }

            try {
                // Check for unmapped columns (columns in DB but not in table definitions)
                val dropStatements = MigrationUtils.dropUnmappedColumnsStatements(
                    ScamLogTable,
                    SettingsTable,
                    SettingKeysTable,
                    SettingTypesTable,
                    withLogs = false
                )

                if (dropStatements.isNotEmpty()) {
                    logger.warn { "Found ${dropStatements.size} unmapped column(s) that could be dropped:" }
                    dropStatements.forEach { statement ->
                        logger.warn { "  - $statement" }
                    }
                    logger.warn { "SQLite has limited ALTER TABLE support. Review these statements carefully before executing." }
                }

                logger.info { "Schema validation completed" }
            } catch (e: Exception) {
                logger.warn(e) { "Schema validation encountered an error (non-fatal): ${e.message}" }
            }
        }
    }

    /**
     * Filters out destructive SQL operations that may not be supported by SQLite.
     * SQLite has limited ALTER TABLE support, particularly:
     * - Cannot drop columns directly
     * - Cannot perform complex ALTER TABLE operations
     *
     * This filter allows safe operations only:
     * - CREATE TABLE
     * - CREATE INDEX
     * - ALTER TABLE ADD COLUMN
     * - ALTER TABLE RENAME COLUMN (SQLite 3.25.0+)
     */
    private fun filterSafeStatements(statements: Collection<String>): List<String> {
        return statements.filter { statement ->
            val upperStatement = statement.uppercase()

            // Allow CREATE operations (safe)
            if (upperStatement.startsWith("CREATE")) {
                return@filter true
            }

            // Allow safe ALTER TABLE operations
            if (upperStatement.startsWith("ALTER TABLE")) {
                return@filter (upperStatement.contains("ADD COLUMN") ||
                        upperStatement.contains("RENAME COLUMN") ||
                        upperStatement.contains("RENAME TO"))
            }

            // Block all other operations (DROP, DELETE, etc.)
            false
        }.also { filtered ->
            val blockedCount = statements.size - filtered.size
            if (blockedCount > 0) {
                logger.info { "Filtered out $blockedCount unsafe operation(s) for SQLite compatibility (safe mode enabled)" }
            }
        }
    }
}
