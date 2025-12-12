package su.dunkan._database

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.andWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import su.dunkan._database.tables.ScamLogTable
import su.dunkan._database.tables.SettingsTable
import su.dunkan._model.SpamLogEntry
import java.time.LocalDateTime

private val logger = KotlinLogging.logger {}

/**
 * Database manager service for all CRUD operations.
 * Provides type-safe operations using Expose ORM.
 */
class DatabaseManager {
    private val objectMapper = ObjectMapper()
        .registerKotlinModule()
        .registerModule(JavaTimeModule())

    init {
        // Database connection and migrations will be handled externally
        // This allows migration service to run first
    }

    /**
     * Gets a setting value by key.
     */
    fun getSetting(key: String): String? {
        return transaction {
            SettingsTable.select(SettingsTable.value)
                .where { SettingsTable.key eq key }
                .singleOrNull()
                ?.get(SettingsTable.value)
        }
    }

    /**
     * Sets a setting value by key and category.
     */
    fun setSetting(key: String, value: String, category: String) {
        transaction {
            // Check if setting already exists
            val existing = SettingsTable.select(SettingsTable.id)
                .where { SettingsTable.key eq key }
                .singleOrNull()

            if (existing != null) {
                // Update existing setting
                SettingsTable.update({ SettingsTable.id eq existing[SettingsTable.id] }) {
                    it[SettingsTable.value] = value
                    it[SettingsTable.category] = category
                    it[SettingsTable.updatedAt] = LocalDateTime.now()
                }
            } else {
                // Insert new setting
                SettingsTable.insert {
                    it[SettingsTable.key] = key
                    it[SettingsTable.value] = value
                    it[SettingsTable.category] = category
                    it[SettingsTable.updatedAt] = LocalDateTime.now()
                }
            }
        }
        logger.debug { "Setting saved: $key = $value" }
    }

    /**
     * Inserts a scam log entry into the database.
     */
    fun insertScamLog(entry: SpamLogEntry): Int {
        return transaction {
            ScamLogTable.insert {
                it[messageId] = entry.messageId
                it[channelId] = entry.channelId
                it[userHash] = entry.userHash
                it[timestamp] = LocalDateTime.parse(entry.timestamp)
                it[text] = entry.text
                it[attachments] = objectMapper.writeValueAsString(entry.attachments)
                it[llmPrompt] = entry.llmPrompt
                it[llmRawResponse] = entry.llmRawResponse
                it[llmVerdict] = entry.llmVerdict
                it[actionTaken] = entry.actionTaken
                it[actionTimestamp] = LocalDateTime.parse(entry.actionTimestamp)
                it[modelName] = entry.modelName
                it[latencyMs] = entry.latencyMs
                it[humanVerdict] = entry.humanVerdict
                it[humanComment] = entry.humanComment
                it[moderatorPublicKey] = entry.moderatorPublicKey
                it[moderatorDiscordId] = entry.moderatorDiscordId
                it[moderationTimestamp] = entry.moderationTimestamp?.let { LocalDateTime.parse(it) }
            } get ScamLogTable.id
        }
    }

    /**
     * Queries scam logs with optional filtering.
     */
    fun queryScamLogs(
        verdict: String? = null,
        channelId: String? = null,
        startDate: LocalDateTime? = null,
        endDate: LocalDateTime? = null,
        limit: Int = 1000
    ): List<SpamLogEntry> {
        return transaction {
            var query = ScamLogTable.selectAll()

            verdict?.let { query = query.andWhere { ScamLogTable.llmVerdict eq it } }
            channelId?.let { query = query.andWhere { ScamLogTable.channelId eq it } }
            startDate?.let { query = query.andWhere { ScamLogTable.timestamp greaterEq it } }
            endDate?.let { query = query.andWhere { ScamLogTable.timestamp lessEq it } }

            val results = query
                .orderBy(ScamLogTable.timestamp to SortOrder.DESC)
                .limit(limit)
                .toList()

            results.map { row ->
                SpamLogEntry(
                    messageId = row[ScamLogTable.messageId],
                    channelId = row[ScamLogTable.channelId],
                    userHash = row[ScamLogTable.userHash],
                    timestamp = row[ScamLogTable.timestamp].toString(),
                    text = row[ScamLogTable.text],
                    attachments = objectMapper.readValue(
                        row[ScamLogTable.attachments],
                        objectMapper.typeFactory.constructCollectionType(List::class.java, String::class.java)
                    ),
                    llmPrompt = row[ScamLogTable.llmPrompt],
                    llmRawResponse = row[ScamLogTable.llmRawResponse],
                    llmVerdict = row[ScamLogTable.llmVerdict],
                    actionTaken = row[ScamLogTable.actionTaken],
                    actionTimestamp = row[ScamLogTable.actionTimestamp].toString(),
                    modelName = row[ScamLogTable.modelName],
                    latencyMs = row[ScamLogTable.latencyMs],
                    humanVerdict = row[ScamLogTable.humanVerdict],
                    humanComment = row[ScamLogTable.humanComment],
                    moderatorPublicKey = row[ScamLogTable.moderatorPublicKey],
                    moderatorDiscordId = row[ScamLogTable.moderatorDiscordId],
                    moderationTimestamp = row[ScamLogTable.moderationTimestamp]?.toString()
                )
            }
        }
    }

    /**
     * Checks if settings table is empty (for initialization).
     */
    fun isSettingsEmpty(): Boolean {
        return transaction {
            SettingsTable.selectAll().count() == 0L
        }
    }

    /**
     * Gets all settings by category.
     */
    fun getSettingsByCategory(category: String): Map<String, String> {
        return transaction {
            SettingsTable.select(SettingsTable.key, SettingsTable.value)
                .where { SettingsTable.category eq category }
                .map { row -> row[SettingsTable.key] to row[SettingsTable.value] }
                .toMap()
        }
    }

    /**
     * Inserts default settings into the database.
     */
    fun insertDefaultSettings() {
        transaction {
            // Shadow copy settings
            SettingsTable.insert {
                it[SettingsTable.key] = "shadow_copy.enabled"
                it[SettingsTable.value] = "true"
                it[SettingsTable.category] = "shadow_copy"
            }

            // Logging settings
            SettingsTable.insert {
                it[SettingsTable.key] = "logging.dataset_path"
                it[SettingsTable.value] = "dataset"
                it[SettingsTable.category] = "logging"
            }
            SettingsTable.insert {
                it[SettingsTable.key] = "logging.log_level"
                it[SettingsTable.value] = "INFO"
                it[SettingsTable.category] = "logging"
            }
            SettingsTable.insert {
                it[SettingsTable.key] = "logging.enable_json_logging"
                it[SettingsTable.value] = "true"
                it[SettingsTable.category] = "logging"
            }

            // Metadata
            SettingsTable.insert {
                it[SettingsTable.key] = "metadata.version"
                it[SettingsTable.value] = "1.0.0"
                it[SettingsTable.category] = "metadata"
            }
        }
        logger.info { "Default settings inserted into database" }
    }
}