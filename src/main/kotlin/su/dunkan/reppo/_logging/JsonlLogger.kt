package su.dunkan._logging

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import dev.kord.core.entity.Message
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan._config.koin.LoggingConfig
import su.dunkan._database.DatabaseManager
import su.dunkan._model.MessageClassification
import su.dunkan._model.SpamLogEntry
import java.io.OutputStream
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val logger = KotlinLogging.logger {}

/**
 * Database-backed logger for RLHF dataset generation.
 * Follows exact schema from README.md with privacy protection.
 */
class JsonlLogger(
    private val databaseManager: DatabaseManager,
    private val config: LoggingConfig
) {

    private val objectMapper = ObjectMapper()
        .registerKotlinModule()
        .registerModule(JavaTimeModule())
    private val timestampFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    init {
        logger.info { "JSONL Logger initialized with database backend and configuration" }
        logger.debug { "Logging configuration: datasetPath=${config.datasetPath}, logLevel=${config.logLevel}, enableJsonLogging=${config.enableJsonLogging}" }
    }

    /**
     * Logs a message processing event to database.
     */
    suspend fun logMessage(message: Message, classification: MessageClassification, actionTaken: String) {
        try {
            val logEntry = createLogEntry(message, classification, actionTaken)
            databaseManager.insertScamLog(logEntry)

        } catch (e: Exception) {
            logger.error(e) { "Failed to log message to database: ${e.message}" }
        }
    }

    /**
     * Updates a log entry with human verification data.
     */
    suspend fun updateWithHumanVerification(
        messageId: String,
        humanVerdict: String,
        humanComment: String?,
        moderatorPublicKey: String,
        moderatorDiscordId: String
    ) {
        try {
            // Find and update the log entry
            // For simplicity, append a new entry with verification data
            val verificationEntry = SpamLogEntry(
                messageId = messageId,
                channelId = "verification_update",
                userHash = "moderator_verification",
                timestamp = LocalDateTime.now().format(isoFormatter),
                text = "Human verification update",
                attachments = emptyList(),
                llmPrompt = "verification_update",
                llmRawResponse = humanVerdict,
                llmVerdict = "HUMAN_VERIFICATION",
                actionTaken = "HUMAN_VERIFICATION",
                actionTimestamp = LocalDateTime.now().format(isoFormatter),
                modelName = "human_verification",
                latencyMs = 0,
                humanVerdict = humanVerdict,
                humanComment = humanComment,
                moderatorPublicKey = moderatorPublicKey,
                moderatorDiscordId = moderatorDiscordId,
                moderationTimestamp = LocalDateTime.now().format(isoFormatter)
            )

            databaseManager.insertScamLog(verificationEntry)

        } catch (e: Exception) {
            logger.error(e) { "Failed to update with human verification: ${e.message}" }
        }
    }

    /**
     * Creates a SpamLogEntry from message and classification.
     */
    private fun createLogEntry(
        message: Message,
        classification: MessageClassification,
        actionTaken: String
    ): SpamLogEntry {
        val now = LocalDateTime.now()

        return SpamLogEntry(
            messageId = message.id.toString(),
            channelId = message.channelId.toString(),
            userHash = hashUserId(message.author?.id?.toString() ?: "unknown"),
            timestamp = now.format(isoFormatter),
            text = message.content,
            attachments = message.attachments.map { it.url },
            llmPrompt = classification.prompt,
            llmRawResponse = classification.rawResponse,
            llmVerdict = classification.verdict.name,
            actionTaken = actionTaken,
            actionTimestamp = now.format(isoFormatter),
            modelName = classification.modelName,
            latencyMs = classification.latencyMs
        )
    }

    /**
     * Exports scam logs to JSONL format for Discord dump command.
     */
    suspend fun exportToJsonl(
        outputStream: OutputStream,
        verdict: String? = null,
        channelId: String? = null,
        startDate: LocalDateTime? = null,
        endDate: LocalDateTime? = null
    ) {
        val logs = databaseManager.queryScamLogs(verdict, channelId, startDate, endDate)

        outputStream.bufferedWriter().use { writer ->

            logs.forEach { log ->
                writer.write(objectMapper.writeValueAsString(log))
                writer.newLine()
            }
        }

        logger.info { "Exported ${logs.size} scam log entries to JSONL" }
    }

    /**
     * Hashes Discord user ID using SHA256 for privacy.
     */
    private fun hashUserId(userId: String): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(userId.toByteArray())
            hashBytes.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            logger.error(e) { "Failed to hash user ID: ${e.message}" }
            "hash_error"
        }
    }

    /**
     * Validates that logging is working properly.
     */
    fun validateLogging(): Boolean {
        return try {
            // Test database connection and query
            databaseManager.queryScamLogs(limit = 1)
            true
        } catch (e: Exception) {
            logger.error(e) { "Logging validation failed: ${e.message}" }
            false
        }
    }
}