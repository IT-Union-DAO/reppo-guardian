package su.dunkan.logging

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import dev.kord.core.entity.Message
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.config.LoggingConfiguration
import su.dunkan.llm.MessageClassification
import su.dunkan.model.SpamLogEntry
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val logger = KotlinLogging.logger {}

/**
 * JSON Lines logger for RLHF dataset generation.
 * Follows exact schema from README.md with privacy protection.
 * Updated to use dependency injection and configuration management.
 */
class JsonlLogger {
    private val objectMapper = ObjectMapper()
        .registerKotlinModule()
    private val timestampFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    
    private val configuration: LoggingConfiguration?
    private val datasetPath: String
    private val enableJsonLogging: Boolean
    private val enableConsoleLogging: Boolean
    private val enableFileLogging: Boolean
    private val maxFileSizeMb: Int
    private val maxFiles: Int
    private val logLevel: String
    
    private var currentLogFile: File? = null
    private var currentDate: String = ""
    private var currentFileSize: Long = 0

    /**
     * Creates JsonlLogger with default environment variables.
     * Kept for backward compatibility but should be replaced with DI constructor.
     * @deprecated Use constructor with ApplicationConfiguration instead
     */
    @Deprecated("Use constructor with ApplicationConfiguration instead")
    constructor() {
        this.configuration = null
        this.datasetPath = System.getenv("DATASET_PATH") ?: "dataset"
        this.enableJsonLogging = System.getenv("ENABLE_JSON_LOGGING")?.toBoolean() ?: true
        this.enableConsoleLogging = true // Default for legacy mode
        this.enableFileLogging = true // Default for legacy mode
        this.maxFileSizeMb = 100 // Default
        this.maxFiles = 10 // Default
        this.logLevel = System.getenv("LOG_LEVEL") ?: "INFO"
        
        initializeLogger()
    }
    
    /**
     * Creates JsonlLogger with injected configuration.
     * Preferred constructor for dependency injection.
     */
    constructor(configuration: ApplicationConfiguration) {
        this.configuration = configuration.loggingConfiguration
        this.datasetPath = configuration.loggingConfiguration.datasetPath
        this.enableJsonLogging = configuration.loggingConfiguration.enableJsonLogging
        this.enableConsoleLogging = configuration.loggingConfiguration.enableConsoleLogging
        this.enableFileLogging = configuration.loggingConfiguration.enableFileLogging
        this.maxFileSizeMb = configuration.loggingConfiguration.maxFileSizeMb
        this.maxFiles = configuration.loggingConfiguration.maxFiles
        this.logLevel = configuration.loggingConfiguration.logLevel
        
        initializeLogger()
    }
    
    /**
     * Initializes the logger with current configuration.
     */
    private fun initializeLogger() {
        if (enableFileLogging) {
            // Ensure dataset directory exists
            File(datasetPath).mkdirs()
            logger.info { "JSONL Logger initialized with dataset path: $datasetPath" }
        }
        
        if (!enableJsonLogging) {
            logger.warn { "JSON logging is disabled" }
        }
    }

    /**
     * Logs a message processing event to JSONL file.
     */
    suspend fun logMessage(message: Message, classification: MessageClassification, actionTaken: String) {
        try {
            val logEntry = createLogEntry(message, classification, actionTaken)
            writeLogEntry(logEntry)
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to log message: ${e.message}" }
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

            writeLogEntry(verificationEntry)
            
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
     * Writes a log entry to appropriate JSONL file.
     */
    private suspend fun writeLogEntry(logEntry: SpamLogEntry) {
        if (!enableJsonLogging) {
            return // JSON logging disabled
        }
        
        if (!enableFileLogging) {
            // Log to console if file logging is disabled
            if (enableConsoleLogging) {
                val jsonLine = objectMapper.writeValueAsString(logEntry)
                logger.info { "JSONL: $jsonLine" }
            }
            return
        }
        
        // Check if we need to rotate to a new file
        val today = LocalDateTime.now().format(timestampFormatter)
        if (today != currentDate) {
            rotateLogFile(today)
        }
        
        // Check file size and rotate if needed
        currentLogFile?.let { file ->
            if (file.length() > maxFileSizeMb * 1024 * 1024) {
                rotateLogFile(today)
            }
        }

        val jsonLine = objectMapper.writeValueAsString(logEntry)
        currentLogFile?.let { file ->
            Files.writeString(
                file.toPath(),
                "$jsonLine\n",
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            )
            currentFileSize += jsonLine.length + 1 // +1 for newline
        }
        
        // Also log to console if enabled
        if (enableConsoleLogging) {
            logger.debug { "Logged entry: ${logEntry.messageId} -> ${logEntry.llmVerdict}" }
        }
    }

        val jsonLine = objectMapper.writeValueAsString(logEntry)
        currentLogFile?.let { file ->
            Files.writeString(
                file.toPath(),
                "$jsonLine\n",
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            )
        }
    }

    /**
     * Rotates to a new log file for the current date.
     */
    private fun rotateLogFile(date: String) {
        currentDate = date
        val fileName = "logs-$date.jsonl"
        currentLogFile = Paths.get(datasetPath, fileName).toFile()
        
        logger.info { "Rotated to new log file: $fileName" }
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
            currentLogFile?.exists() == true
        } catch (e: Exception) {
            logger.error(e) { "Logging validation failed: ${e.message}" }
            false
        }
    }
}