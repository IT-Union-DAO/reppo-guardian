package su.dunkan.model

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer
import com.fasterxml.jackson.databind.annotation.JsonSerialize
import java.time.LocalDateTime

/**
 * Represents a complete log entry for RLHF dataset generation.
 * Follows the exact schema specified in README.md.
 */
// Jackson serialization - no annotation needed
data class SpamLogEntry(
    val messageId: String,
    val channelId: String,
    val userHash: String,
    val timestamp: String,
    val text: String,
    val attachments: List<String>,
    
    val llmPrompt: String,
    val llmRawResponse: String,
    val llmVerdict: String,
    val actionTaken: String,         // DELETE / IGNORE / SHADOW_DELETE
    val actionTimestamp: String,
    val modelName: String,
    val latencyMs: Long,
    
    // human annotation
    val humanVerdict: String? = null,
    val humanComment: String? = null,
    
    // cryptographic identity
    val moderatorPublicKey: String? = null,
    val moderatorDiscordId: String? = null,
    val moderationTimestamp: String? = null
)