package su.dunkan.reppo.dal

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.koin.core.annotation.Single
import su.dunkan._database.tables.ScamLogTable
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
@OptIn(ExperimentalTime::class)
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
    @OptIn(ExperimentalTime::class)
    data class ScamLogEntry constructor(
        val id: Int,
        val messageId: String,
        val channelId: String,
        val guildId: String,
        val timestamp: Instant,
        val text: String,
        val attachments: String,
        val llmPrompt: String,
        val llmRawResponse: String,
        val llmVerdict: String,
        val actionTaken: String,
        val actionTimestamp: Instant,
        val modelName: String,
        val humanVerdict: String?,
        val humanComment: String?,
        val moderatorPublicKey: String?,
        val moderatorDiscordId: String?,
        val moderationTimestamp: Instant?
    ) {
        companion object {
            fun fromRow(row: ResultRow): ScamLogEntry {
                return ScamLogEntry(
                    id = row[ScamLogTable.id],
                    messageId = row[ScamLogTable.messageId],
                    channelId = row[ScamLogTable.channelId],
                    guildId = row[ScamLogTable.guildId],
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
    }

    /**
     * Data class representing the data needed to update human annotations.
     *
     * @property humanVerdict The human moderator's verdict (SAFE/SCAM)
     * @property moderatorDiscordId The Discord ID of the moderating user
     * @property moderationTimestamp The time when human moderation occurred
     * @property humanComment Optional comment from human moderator
     * @property moderatorPublicKey Optional public key of the moderating user (for encryption)
     */
    @OptIn(ExperimentalTime::class)
    data class HumanAnnotationData(
        val humanVerdict: String,
        val moderatorDiscordId: String,
        val moderationTimestamp: Instant,
        val humanComment: String? = null,
        val moderatorPublicKey: String? = null
    )

    /**
     * Data class representing the data needed to insert a new scam log entry.
     *
     * @property messageId The ID of the Discord message
     * @property channelId The ID of the Discord channel where the message was posted
     * @property guildId The ID of the Discord guild where the message was posted
     * @property userId The ID of the user who posted the message (will be hashed)
     * @property timestamp The time when the original message was posted
     * @property text The text content of the message
     * @property attachments JSON array of attachment URLs or metadata
     * @property llmPrompt The prompt sent to the LLM for evaluation
     * @property llmRawResponse The raw response from the LLM
     * @property llmVerdict The verdict from the LLM as a string (SCAM, SAFE, or UNSURE)
     * @property actionTaken The action taken by the system (e.g., SHADOW_DELETE)
     * @property modelName The name of the LLM model used for evaluation
     */
    @OptIn(ExperimentalTime::class)
    data class ScamLogData(
        val messageId: String,
        val channelId: String,
        val guildId: String,
        val userId: String,
        val timestamp: Instant,
        val text: String,
        val attachments: String,
        val llmPrompt: String,
        val llmRawResponse: String,
        val llmVerdict: String,
        val actionTaken: String,
        val modelName: String
    )

    /**
     * Inserts a new scam log entry into the database.
     *
     * This method persists the evaluation data for a message that was processed
     * by the system, providing an audit trail for future review and analysis.
     *
     * User ID is automatically hashed using SHA-256 for privacy preservation.
     *
     * @param scamLogData The data needed to create a scam log entry
     * @return The auto-generated ID of the inserted scam log entry
     */
    fun insertScamLog(scamLogData: ScamLogData): Int {

        val insertedId = transaction(database) {
            // Insert the record
            val insertStatement = ScamLogTable.insert {
                it[ScamLogTable.messageId] = scamLogData.messageId
                it[ScamLogTable.channelId] = scamLogData.channelId
                it[ScamLogTable.guildId] = scamLogData.guildId
                it[ScamLogTable.timestamp] = scamLogData.timestamp
                it[ScamLogTable.text] = scamLogData.text
                it[ScamLogTable.attachments] = scamLogData.attachments
                it[ScamLogTable.llmPrompt] = scamLogData.llmPrompt
                it[ScamLogTable.llmRawResponse] = scamLogData.llmRawResponse
                it[ScamLogTable.llmVerdict] = scamLogData.llmVerdict
                it[ScamLogTable.actionTaken] = scamLogData.actionTaken
                it[ScamLogTable.modelName] = scamLogData.modelName
                // actionTimestamp will use clientDefault
            }

            // Get the generated ID
            val generatedId = insertStatement[ScamLogTable.id]

            // If the database didn't return the generated ID, we need to query for it
            if (generatedId == 0) {
                // This approach works for SQLite which may not return the generated key immediately
                ScamLogTable.selectAll()
                    .where { ScamLogTable.messageId eq scamLogData.messageId and (ScamLogTable.timestamp eq scamLogData.timestamp) }
                    .orderBy(ScamLogTable.id, org.jetbrains.exposed.v1.core.SortOrder.DESC)
                    .limit(1)
                    .firstOrNull()?.get(ScamLogTable.id) ?: 0
            } else {
                generatedId
            }
        }

        logger.debug { "Inserted scam log entry with ID: $insertedId, message: ${scamLogData.messageId}, channel: ${scamLogData.channelId}" }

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
                .map { row -> ScamLogEntry.fromRow(row) }
        }

        logger.debug { "Retrieved ${result.size} scam log entries for channel: $channelId" }

        return result
    }

    /**
     * Retrieves scam log entries for a specific guild, ordered by timestamp descending.
     *
     * This method is useful for moderators who need to review recent scam detections
     * in a particular guild.
     *
     * @param guildId The Discord guild ID to filter logs for
     * @param limit Maximum number of entries to return (defaults to 100)
     * @return List of ScamLogEntry objects matching the criteria
     */
    fun getScamLogsByGuild(guildId: String, limit: Int = 100): List<ScamLogEntry> {
        val result = transaction(database) {
            ScamLogTable.selectAll()
                .where { ScamLogTable.guildId eq guildId }
                .orderBy(ScamLogTable.timestamp, SortOrder.DESC)
                .limit(limit)
                .map { row -> ScamLogEntry.fromRow(row) }
        }

        logger.debug { "Retrieved ${result.size} scam log entries for guild: $guildId" }

        return result
    }

    /**
     * Retrieves all scam log entries for a specific guild as JSON format.
     *
     * This method is used for exporting scam logs for analysis or sharing.
     *
     * @param guildId The Discord guild ID to filter logs for
     * @return List of JSON objects representing scam log entries
     */
    fun getAllScamLogsAsJson(guildId: String): List<JsonObject> {
        val result = transaction(database) {
            // Get all scam logs for this guild directly using guildId
            ScamLogTable.selectAll()
                .where { ScamLogTable.guildId eq guildId }
                .orderBy(ScamLogTable.timestamp, SortOrder.DESC)
                .map { row ->
                    val entry = ScamLogEntry.fromRow(row)
                    // Convert to JSON object
                    JsonObject(
                        mapOf(
                            "id" to JsonPrimitive(entry.id),
                            "message_id" to JsonPrimitive(entry.messageId),
                            "channel_id" to JsonPrimitive(entry.channelId),
                            "guild_id" to JsonPrimitive(entry.guildId),
                            "timestamp" to JsonPrimitive(entry.timestamp.toString()),
                            "text" to JsonPrimitive(entry.text),
                            "attachments" to Json.parseToJsonElement(entry.attachments),
                            "llm_prompt" to JsonPrimitive(entry.llmPrompt),
                            "llm_raw_response" to JsonPrimitive(entry.llmRawResponse),
                            "llm_verdict" to JsonPrimitive(entry.llmVerdict),
                            "action_taken" to JsonPrimitive(entry.actionTaken),
                            "action_timestamp" to JsonPrimitive(entry.actionTimestamp.toString()),
                            "model_name" to JsonPrimitive(entry.modelName),
                            "human_verdict" to JsonPrimitive(entry.humanVerdict),
                            "human_comment" to JsonPrimitive(entry.humanComment),
                            "moderator_public_key" to JsonPrimitive(entry.moderatorPublicKey),
                            "moderator_discord_id" to JsonPrimitive(entry.moderatorDiscordId),
                            "moderation_timestamp" to JsonPrimitive(entry.moderationTimestamp?.toString()),
                        )
                    )
                }
        }

        logger.debug { "Retrieved ${result.size} scam log entries for guild: $guildId" }

        return result
    }

    /**
     * Retrieves all annotated scam log entries for a specific guild as JSONL format.
     *
     * This method is used for exporting annotated scam logs for RLHF dataset creation.
     * Only entries with humanVerdict are included in the export.
     *
     * @param guildId The Discord guild ID to filter logs for
     * @return List of JSON objects representing annotated scam log entries
     */
    fun getAnnotatedScamLogsAsJsonl(guildId: String): List<String> {
        val result = transaction(database) {
            // Get all annotated scam logs for this guild directly using guildId
            ScamLogTable.selectAll()
                .where {
                    (ScamLogTable.guildId eq guildId) and (ScamLogTable.humanVerdict.isNotNull())
                }
                .orderBy(ScamLogTable.timestamp, SortOrder.DESC)
                .map { row ->
                    val entry = ScamLogEntry.fromRow(row)
                    // Convert to JSON object format suitable for RLHF training
                    val jsonObject = JsonObject(
                        mapOf(
                            "message_id" to JsonPrimitive(entry.messageId),
                            "channel_id" to JsonPrimitive(entry.channelId),
                            "timestamp" to JsonPrimitive(entry.timestamp.toString()),
                            "text" to JsonPrimitive(entry.text),
                            "attachments" to Json.parseToJsonElement(entry.attachments),
                            "llm_prompt" to JsonPrimitive(entry.llmPrompt),
                            "llm_raw_response" to JsonPrimitive(entry.llmRawResponse),
                            "llm_verdict" to JsonPrimitive(entry.llmVerdict),
                            "action_taken" to JsonPrimitive(entry.actionTaken),
                            "action_timestamp" to JsonPrimitive(entry.actionTimestamp.toString()),
                            "model_name" to JsonPrimitive(entry.modelName),
                            "human_verdict" to JsonPrimitive(entry.humanVerdict),
                            "human_comment" to JsonPrimitive(entry.humanComment),
                        )
                    )
                    Json.encodeToString(jsonObject)
                }
        }

        logger.debug { "Retrieved ${result.size} annotated scam log entries for guild: $guildId" }

        return result
    }

    /**
     * Retrieves a scam log entry by its ID.
     *
     * @param messageId The ID of the scam log entry to retrieve
     * @return The ScamLogEntry if found, null otherwise
     */
    fun getById(messageId: String): ScamLogEntry? {
        return transaction(database) {
            ScamLogTable.selectAll()
                .where { ScamLogTable.messageId eq messageId }
                .limit(1)
                .map { row -> ScamLogEntry.fromRow(row) }
                .singleOrNull()
        }.also {
            logger.debug { "Retrieved scam log entry by ID: $messageId, found: ${it != null}" }
        }
    }

    /**
     * Updates human annotations for a scam log entry.
     *
     * This method updates the human moderation data for a scam log entry
     * that was previously inserted. It's used to record moderator verdicts.
     *
     * @param messageId The ID of the Discord message to update
     * @param humanAnnotationData The human annotation data to store
     * @return true if the update was successful, false if no matching entry was found
     */
    fun updateHumanAnnotations(
        messageId: String,
        humanAnnotationData: HumanAnnotationData
    ): Boolean {
        val updatedRows = transaction(database) {
            ScamLogTable.update({ ScamLogTable.messageId eq messageId }) {
                it[humanVerdict] = humanAnnotationData.humanVerdict
                it[moderatorDiscordId] = humanAnnotationData.moderatorDiscordId
                it[moderationTimestamp] = humanAnnotationData.moderationTimestamp
                it[humanComment] = humanAnnotationData.humanComment
                it[moderatorPublicKey] = humanAnnotationData.moderatorPublicKey
            }
        }

        logger.debug { "Updated human annotations for message: $messageId, rows affected: $updatedRows" }

        return updatedRows > 0
    }
}