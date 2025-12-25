package su.dunkan.reppo.db.repository

import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.koin.core.annotation.Single
import su.dunkan._database.tables.ManagerTable

private val logger = KotlinLogging.logger {}

/**
 * Data class representing a manager record from the database.
 *
 * @property userId The Discord user ID of the manager
 * @property publicKey The manager's cryptographic public key (may be null or empty)
 */
data class ManagerRecord(
    val userId: String,
    val publicKey: String?
)

/**
 * Repository for CRUD operations on the ManagerTable using Exposed DSL.
 *
 * This repository provides type-safe database access for managing Discord server
 * moderators and their optional cryptographic public keys.
 *
 * **Usage:**
 * ```kotlin
 * // Add or update a manager
 * repository.upsertManager("guild123", "user456", "publicKey123")
 *
 * // Get all managers for a guild
 * val managers = repository.getManagers("guild123")
 *
 * // Remove a manager
 * val removed = repository.deleteManager("guild123", "user456")
 * ```
 *
 * @param database The Exposed database instance injected by Koin
 */
@Single
class ManagerRepository(private val database: Database) {

    /**
     * Inserts or updates a manager record in the database.
     *
     * If a manager with the same guild ID and user ID already exists,
     * their public key will be updated. Otherwise, a new record is created.
     *
     * This operation is atomic - either the entire upsert succeeds or rolls back.
     *
     * @param guildId The Discord guild ID (server ID)
     * @param userId The Discord user ID of the manager
     * @param publicKey The manager's cryptographic public key (null or empty if not provided)
     * @throws Exception if the database operation fails
     */
    fun upsertManager(guildId: String, userId: String, publicKey: String?) = transaction(database) {
        // Check if record exists
        val existing = ManagerTable
            .selectAll()
            .where {
                (ManagerTable.guildId eq guildId) and (ManagerTable.discordUserId eq userId)
            }
            .singleOrNull()

        if (existing != null) {
            // Update existing record
            ManagerTable.update({
                (ManagerTable.guildId eq guildId) and (ManagerTable.discordUserId eq userId)
            }) {
                it[ManagerTable.publicKey] = publicKey ?: ""
            }
            logger.debug { "Updated manager: guild=$guildId, user=$userId" }
        } else {
            // Insert new record
            ManagerTable.insert {
                it[ManagerTable.guildId] = guildId
                it[ManagerTable.discordUserId] = userId
                it[ManagerTable.publicKey] = publicKey ?: ""
            }
            logger.debug { "Inserted manager: guild=$guildId, user=$userId" }
        }
    }

    /**
     * Deletes a manager record from the database.
     *
     * @param guildId The Discord guild ID (server ID)
     * @param userId The Discord user ID of the manager to delete
     * @return true if a record was deleted, false if no record existed
     * @throws Exception if the database operation fails
     */
    fun deleteManager(guildId: String, userId: String): Boolean = transaction(database) {
        val deletedCount = ManagerTable.deleteWhere {
            (ManagerTable.guildId eq guildId) and (ManagerTable.discordUserId eq userId)
        }
        val deleted = deletedCount > 0
        if (deleted) {
            logger.debug { "Deleted manager: guild=$guildId, user=$userId" }
        }
        deleted
    }

    /**
     * Retrieves all manager records for a specific guild.
     *
     * @param guildId The Discord guild ID (server ID)
     * @return List of ManagerRecord objects representing all managers in the guild
     * @return Empty list if no managers exist for the guild
     * @throws Exception if the database operation fails
     */
    fun getManagers(guildId: String): List<ManagerRecord> = transaction(database) {
        ManagerTable
            .selectAll()
            .where { ManagerTable.guildId eq guildId }
            .map { row ->
                ManagerRecord(
                    userId = row[ManagerTable.discordUserId],
                    publicKey = row[ManagerTable.publicKey].takeIf { it.isNotEmpty() }
                )
            }
    }
}