@file:OptIn(ExperimentalTime::class)

package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import su.dunkan.reppo.dal.db.instantMillis
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Scam log table for storing all scam validation data with proper indexing.
 * Contains all fields from SpamLogEntry plus database-specific fields.
 */
object ScamLogTable : Table("scam_logs") {
    val id = integer("id").autoIncrement()
    val messageId = varchar("message_id", 255)
    val channelId = varchar("channel_id", 255)
    val guildId = varchar("guild_id", 255)
    val timestamp =
        instantMillis("timestamp").clientDefault { Clock.System.now() }
    val text = text("text")
    val attachments = text("attachments") // JSON array
    val llmPrompt = text("llm_prompt")
    val llmRawResponse = text("llm_raw_response")
    val llmVerdict = varchar("llm_verdict", 20) // SCAM, SAFE, UNSURE
    val actionTaken = varchar("action_taken", 50) // DELETE, IGNORE, SHADOW_DELETE
    val actionTimestamp =
        instantMillis("action_timestamp").clientDefault { Clock.System.now() }
    val modelName = varchar("model_name", 255)

    // Human annotation fields
    val humanVerdict = varchar("human_verdict", 20).nullable()
    val humanComment = text("human_comment").nullable()
    val moderatorPublicKey = text("moderator_public_key").nullable()
    val moderatorDiscordId = varchar("moderator_discord_id", 255).nullable()
    val moderationTimestamp = instantMillis("moderation_timestamp").nullable()

    override val primaryKey = PrimaryKey(id)

    init {
        // Indexes for performance
        index(false, timestamp)
        index(false, llmVerdict)
        index(false, channelId)
        index(false, messageId)
        index(false, guildId)
    }
}