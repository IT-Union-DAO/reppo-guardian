package su.dunkan.reppo.dal

import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.core.annotation.Single
import su.dunkan._database.tables.ScamLogTable
import su.dunkan.reppo.util.hash.Sha256Util
import java.time.OffsetDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Repository for performing CRUD operations on the ScamLogTable.
 *
 * This repository handles all database interactions for scam log entries,
 * including persistence of evaluated messages for audit trail and future
 * moderator manipulation. User IDs are automatically hashed for privacy.
 *
 * The repository provides methods for inserting new scam logs as well as
 * retrieving existing logs for review purposes.
 *
 * @property database The database instance to operate on
 */
@Single
class ScamLogRepository(
    private val database: Database
) {
    private val logger = KotlinLogging.logger {}

    /**
     * Data class representing a scam log entry retrieved from the database.
     * Maps all fields from the ScamLogTable for easy access and processing.
     *
     * @property id The auto-generated ID of the log entry
     * @property messageId The original Discord message ID
     * @property channelId The Discord channel ID where the message was posted
     * @property userHash The SHA256 hash of the user ID for privacy
     * @property timestamp The time when the original message was posted
     * @property text The text content of the message
     * @property attachments JSON array of attachment URLs or metadata
     * @property llmPrompt The prompt sent to the LLM for evaluation
     * @property llmRawResponse The raw response from the LLM
     * @property llmVerdict The verdict from the LLM (SCAM, SAFE, or UNSURE)
     * @property actionTaken The action taken by the system (SHADOW_DELETE, IGNORE, etc.)
     * @property actionTimestamp The time when the action was taken
     * @property modelName The name of the LLM model used for evaluation
     * @property humanVerdict Optional verdict from human moderator
     * @property humanComment Optional comment from human moderator
     * @property moderatorPublicKey Optional public key of the moderating user (for encryption)
     * @property moderatorDiscordId Optional Discord ID of the moderating user
     * @property moderationTimestamp Optional time when human moderation occurred
     */
    data class ScamLogEntry @OptIn(ExperimentalTime::class) constructor(
        val id: Int,
        val messageId: String,
        val channelId: String,
        val userHash: String,
        val timestamp: Instant,
        val text: String,
        val attachments: String,
        val llmPrompt: String,
        val llmRawResponse: String,
        val llmVerdict: String,
        val actionTaken: String,
        val actionTimestamp: java.time.OffsetDateTime,
        val modelName: String,
        val humanVerdict: String?,
        val humanComment: String?,
        val moderatorPublicKey: String?,
        val moderatorDiscordId: String?,
        val moderationTimestamp: Instant?
    )

    /**
     * Inserts a new scam log entry into the database.
     *
     * This method persists the evaluation data for a message that was processed
     * by the system, providing an audit trail for future review and analysis.
     *
     * User ID is automatically hashed using SHA-256 for privacy preservation.
     *
     * @param messageId The ID of the Discord message
     * @param channelId The ID of the Discord channel where the message was posted
     * @param userId The ID of the user who posted the message (will be hashed)
     * @param timestamp The time when the original message was posted
     * @param text The text content of the message
     * @param attachments JSON array of attachment URLs or metadata
     * @param llmPrompt The prompt sent to the LLM for evaluation
     * @param llmRawResponse The raw response from the LLM
     * @param llmVerdict The verdict from the LLM as a string (SCAM, SAFE, or UNSURE)
     * @param actionTaken The action taken by the system (e.g., SHADOW_DELETE)
     * @param modelName The name of the LLM model used for evaluation
     * @return The auto-generated ID of the inserted scam log entry
     */
    fun insertScamLog(
        messageId: String,
        channelId: String,
        userId: String,
        timestamp: OffsetDateTime,
        text: String,
        attachments: String,
        llmPrompt: String,
        llmRawResponse: String,
        llmVerdict: String,
        actionTaken: String,
        modelName: String
    ): Int {
        val userHash = Sha256Util.hash(userId)

        val insertedId = transaction(database) {
            // Insert the record
            val insertStatement = ScamLogTable.insert {
                it[ScamLogTable.messageId] = messageId
                it[ScamLogTable.channelId] = channelId
                it[ScamLogTable.userHash] = userHash
                it[ScamLogTable.timestamp] = timestamp
                it[ScamLogTable.text] = text
                it[ScamLogTable.attachments] = attachments
                it[ScamLogTable.llmPrompt] = llmPrompt
                it[ScamLogTable.llmRawResponse] = llmRawResponse
                it[ScamLogTable.llmVerdict] = llmVerdict
                it[ScamLogTable.actionTaken] = actionTaken
                it[ScamLogTable.modelName] = modelName
                // actionTimestamp will use clientDefault
            }

            // Get the generated ID
            val generatedId = insertStatement[ScamLogTable.id]

            // If the database didn't return the generated ID, we need to query for it
            if (generatedId == 0) {
                // This approach works for SQLite which may not return the generated key immediately
                ScamLogTable.selectAll()
                    .where { ScamLogTable.messageId eq messageId and (ScamLogTable.timestamp eq timestamp) }
                    .orderBy(ScamLogTable.id, org.jetbrains.exposed.v1.core.SortOrder.DESC)
                    .limit(1)
                    .firstOrNull()?.get(ScamLogTable.id) ?: 0
            } else {
                generatedId
            }
        }

        logger.debug { "Inserted scam log entry with ID: $insertedId, message: $messageId, channel: $channelId" }

        return insertedId
    }

    /**
     * Retrieves scam log entries for a specific channel, ordered by timestamp descending.
     *
     * This method is useful for moderators who need to review recent scam detections
     * in a particular channel, or for analysis of scam patterns in specific channels.
     *
     * @param channelId The Discord channel ID to filter logs for
     * @param limit Maximum number of entries to return (defaults to 100)
     * @return List of ScamLogEntry objects matching the criteria
     */
    fun getScamLogs(channelId: String, limit: Int = 100): List<ScamLogEntry> {
        val result = transaction(database) {
            ScamLogTable.selectAll()
                .where { ScamLogTable.channelId eq channelId }
                .orderBy(ScamLogTable.timestamp, SortOrder.DESC)
                .limit(limit)
                .map { row ->
                    ScamLogEntry(
                        id = row[ScamLogTable.id],
                        messageId = row[ScamLogTable.messageId],
                        channelId = row[ScamLogTable.channelId],
                        userHash = row[ScamLogTable.userHash],
                        timestamp = row[ScamLogTable.timestamp],
                        text = row[ScamLogTable.text],
                        attachments = row[ScamLogTable.attachments],
                        llmPrompt = row[ScamLogTable.llmPrompt],
                        llmRawResponse = row[ScamLogTable.llmRawResponse],
                        llmVerdict = row[ScamLogTable.llmVerdict],
                        actionTaken = row[ScamLogTable.actionTaken],
                        actionTimestamp = row[ScamLogTable.actionTimestamp],
                        modelName = row[ScamLogTable.modelName],
                        humanVerdict = row[ScamLogTable.humanVerdict],
                        humanComment = row[ScamLogTable.humanComment],
                        moderatorPublicKey = row[ScamLogTable.moderatorPublicKey],
                        moderatorDiscordId = row[ScamLogTable.moderatorDiscordId],
                        moderationTimestamp = row[ScamLogTable.moderationTimestamp]
                    )
                }
        }

        logger.debug { "Retrieved ${'$'}{result.size} scam log entries for channel: ${'$'}channelId" }

        return result
    }
}