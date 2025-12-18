package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.timestamp
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import java.time.OffsetDateTime

/**
 * Scam log table for storing all scam validation data with proper indexing.
 * Contains all fields from SpamLogEntry plus database-specific fields.
 */
object ScamLogTable : Table("scam_logs") {
    val id = integer("id").autoIncrement()
    val messageId = varchar("message_id", 255)
    val channelId = varchar("channel_id", 255)
    val userHash = varchar("user_hash", 64) // SHA256 hash
    val timestamp = timestampWithTimeZone("timestamp").clientDefault { OffsetDateTime.now() }
    val text = text("text")
    val attachments = text("attachments") // JSON array
    val llmPrompt = text("llm_prompt")
    val llmRawResponse = text("llm_raw_response")
    val llmVerdict = varchar("llm_verdict", 20) // SCAM, SAFE, UNSURE
    val actionTaken = varchar("action_taken", 50) // DELETE, IGNORE, SHADOW_DELETE
    val actionTimestamp = timestampWithTimeZone("action_timestamp").clientDefault { OffsetDateTime.now() }
    val modelName = varchar("model_name", 255)

    // Human annotation fields
    val humanVerdict = varchar("human_verdict", 20).nullable()
    val humanComment = text("human_comment").nullable()
    val moderatorPublicKey = text("moderator_public_key").nullable()
    val moderatorDiscordId = varchar("moderator_discord_id", 255).nullable()
    val moderationTimestamp = timestamp("moderation_timestamp").nullable()

    override val primaryKey = PrimaryKey(id)

    init {
        // Indexes for performance
        index(false, timestamp)
        index(false, llmVerdict)
        index(false, channelId)
        index(false, messageId)
    }
}