package su.dunkan._database

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.javatime.datetime
import su.dunkan._database.tables.ScamLogTable
import su.dunkan._database.tables.SettingsTable
import su.dunkan._database.tables.SettingKeysTable
import su.dunkan._database.tables.SettingTypesTable
import su.dunkan._model.SpamLogEntry
import su.dunkan.reppo._model.SettingKey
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
     * Gets a setting value by key for a specific Discord guild.
     */
    fun getSetting(guildId: String, key: SettingKey): String? {
        return transaction {
            // First get the setting key ID
            val settingKeyId = SettingKeysTable.select(SettingKeysTable.id)
                .where { SettingKeysTable.key eq key.key }
                .singleOrNull()
                ?.get(SettingKeysTable.id)
            
            if (settingKeyId == null) {
                logger.warn { "Setting key not found: ${key.key}" }
                return@transaction null
            }
            
            SettingsTable.select(SettingsTable.value)
                .where { 
                    (SettingsTable.guildId eq guildId) and 
                    (SettingsTable.settingKeyId eq settingKeyId) 
                }
                .singleOrNull()
                ?.get(SettingsTable.value)
        }
    }
    
    /**
     * Gets a setting value by key string for a specific Discord guild.
     */
    fun getSetting(guildId: String, key: String): String? {
        return transaction {
            // First get the setting key ID
            val settingKeyId = SettingKeysTable.select(SettingKeysTable.id)
                .where { SettingKeysTable.key eq key }
                .singleOrNull()
                ?.get(SettingKeysTable.id)
            
            if (settingKeyId == null) {
                logger.warn { "Setting key not found: $key" }
                return@transaction null
            }
            
            SettingsTable.select(SettingsTable.value)
                .where { 
                    (SettingsTable.guildId eq guildId) and 
                    (SettingsTable.settingKeyId eq settingKeyId) 
                }
                .singleOrNull()
                ?.get(SettingsTable.value)
        }
    }

    /**
     * Sets a setting value by key for a specific Discord guild.
     */
    fun setSetting(guildId: String, key: SettingKey, value: String) {
        transaction {
            // First get or create the setting key ID
            var settingKeyId = SettingKeysTable.select(SettingKeysTable.id)
                .where { SettingKeysTable.key eq key.key }
                .singleOrNull()
                ?.get(SettingKeysTable.id)
            
            // If setting key doesn't exist, we might want to create it or log an error
            // For now, we'll assume setting keys are pre-populated
            if (settingKeyId == null) {
                logger.warn { "Setting key not found: ${key.key}. Make sure setting keys are initialized." }
                return@transaction
            }
            
            // Check if setting already exists for this guild
            val existing = SettingsTable.select(SettingsTable.guildId)
                .where { 
                    (SettingsTable.guildId eq guildId) and 
                    (SettingsTable.settingKeyId eq settingKeyId) 
                }
                .singleOrNull()

            if (existing != null) {
                // Update existing setting
                SettingsTable.update({ 
                    (SettingsTable.guildId eq guildId) and 
                    (SettingsTable.settingKeyId eq settingKeyId) 
                }) {
                    it[SettingsTable.value] = value
                    it[SettingsTable.updatedAt] = Instant.now()
                }
            } else {
                // Insert new setting
                SettingsTable.insert {
                    it[SettingsTable.guildId] = guildId
                    it[SettingsTable.settingKeyId] = settingKeyId!!
                    it[SettingsTable.value] = value
                    it[SettingsTable.createdAt] = Instant.now()
                    it[SettingsTable.updatedAt] = Instant.now()
                }
            }
        }
        logger.debug { "Setting saved for guild $guildId: ${key.key} = $value" }
    }
    
    /**
     * Sets a setting value by key string for a specific Discord guild.
     */
    fun setSetting(guildId: String, key: String, value: String) {
        transaction {
            // First get or create the setting key ID
            var settingKeyId = SettingKeysTable.select(SettingKeysTable.id)
                .where { SettingKeysTable.key eq key }
                .singleOrNull()
                ?.get(SettingKeysTable.id)
            
            // If setting key doesn't exist, we might want to create it or log an error
            // For now, we'll assume setting keys are pre-populated
            if (settingKeyId == null) {
                logger.warn { "Setting key not found: $key. Make sure setting keys are initialized." }
                return@transaction
            }
            
            // Check if setting already exists for this guild
            val existing = SettingsTable.select(SettingsTable.guildId)
                .where { 
                    (SettingsTable.guildId eq guildId) and 
                    (SettingsTable.settingKeyId eq settingKeyId) 
                }
                .singleOrNull()

            if (existing != null) {
                // Update existing setting
                SettingsTable.update({ 
                    (SettingsTable.guildId eq guildId) and 
                    (SettingsTable.settingKeyId eq settingKeyId) 
                }) {
                    it[SettingsTable.value] = value
                    it[SettingsTable.updatedAt] = Instant.now()
                }
            } else {
                // Insert new setting
                SettingsTable.insert {
                    it[SettingsTable.guildId] = guildId
                    it[SettingsTable.settingKeyId] = settingKeyId!!
                    it[SettingsTable.value] = value
                    it[SettingsTable.createdAt] = Instant.now()
                    it[SettingsTable.updatedAt] = Instant.now()
                }
            }
        }
        logger.debug { "Setting saved for guild $guildId: $key = $value" }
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
     * Gets all settings for a specific guild that match a prefix.
     * For example, prefix "shadow_copy" will return all shadow copy settings.
     */
    fun getSettingsByPrefix(guildId: String, prefix: String): Map<String, String> {
        return transaction {
            SettingsTable.join(SettingKeysTable, JoinType.INNER, SettingsTable.settingKeyId, SettingKeysTable.id)
                .select(SettingKeysTable.key, SettingsTable.value)
                .where { 
                    (SettingsTable.guildId eq guildId) and
                    (SettingKeysTable.key like "$prefix%")
                }
                .map { row -> row[SettingKeysTable.key] to row[SettingsTable.value] }
                .toMap()
        }
    }

    /**
     * Initializes default setting keys and types in the database.
     * This should be called once during application setup.
     */
    fun initializeSettingSchema() {
        transaction {
            // First, insert setting types (ignore if they already exist)
            var booleanTypeId: Long
            var stringTypeId: Long
            var channelIdTypeId: Long
            
            // Check if boolean type exists
            val existingBooleanType = SettingTypesTable.select(SettingTypesTable.id)
                .where { SettingTypesTable.code eq "boolean" }
                .singleOrNull()
            
            booleanTypeId = if (existingBooleanType != null) {
                existingBooleanType[SettingTypesTable.id].value
            } else {
                SettingTypesTable.insert {
                    it[SettingTypesTable.code] = "boolean"
                    it[SettingTypesTable.description] = "Boolean true/false value"
                }.resultedValues!!.first()[SettingTypesTable.id].value
            }
            
            // Check if string type exists
            val existingStringType = SettingTypesTable.select(SettingTypesTable.id)
                .where { SettingTypesTable.code eq "string" }
                .singleOrNull()
            
            stringTypeId = if (existingStringType != null) {
                existingStringType[SettingTypesTable.id].value
            } else {
                SettingTypesTable.insert {
                    it[SettingTypesTable.code] = "string"
                    it[SettingTypesTable.description] = "Text string value"
                }.resultedValues!!.first()[SettingTypesTable.id].value
            }
            
            // Check if channel_id type exists
            val existingChannelIdType = SettingTypesTable.select(SettingTypesTable.id)
                .where { SettingTypesTable.code eq "channel_id" }
                .singleOrNull()
            
            channelIdTypeId = if (existingChannelIdType != null) {
                existingChannelIdType[SettingTypesTable.id].value
            } else {
                SettingTypesTable.insert {
                    it[SettingTypesTable.code] = "channel_id"
                    it[SettingTypesTable.description] = "Discord channel ID"
                }.resultedValues!!.first()[SettingTypesTable.id].value
            }
            
            // Then insert setting keys (ignore if they already exist)
            insertSettingKeyIfNotExists("shadow_copy.channel_id", channelIdTypeId, 
                "Discord channel ID for shadow copy functionality", null, false)
            
            insertSettingKeyIfNotExists("shadow_copy.enabled", booleanTypeId,
                "Enable or disable shadow copy functionality", "false", false)
            
            insertSettingKeyIfNotExists("llm.used_model", stringTypeId,
                "Currently used LLM model for classification", null, false)
            
            insertSettingKeyIfNotExists("llm.api_key", stringTypeId,
                "API key for LLM service", null, false)
            
            insertSettingKeyIfNotExists("logging.dataset_path", stringTypeId,
                "Path to store dataset files", "dataset", false)
            
            insertSettingKeyIfNotExists("logging.enable_json_logging", booleanTypeId,
                "Enable JSON format logging", "true", false)
            
            insertSettingKeyIfNotExists("logging.log_level", stringTypeId,
                "Logging level (DEBUG, INFO, WARN, ERROR)", "INFO", false)
            
            insertSettingKeyIfNotExists("verification.enabled", booleanTypeId,
                "Enable user verification system", "false", false)
            
            insertSettingKeyIfNotExists("verification.channel_id", channelIdTypeId,
                "Discord channel ID for verification messages", null, false)
        }
        logger.info { "Setting schema initialized with default keys and types" }
    }
    
    /**
     * Helper method to insert a setting key if it doesn't already exist.
     */
    private fun insertSettingKeyIfNotExists(
        key: String,
        typeId: Long,
        description: String,
        defaultValue: String?,
        isRequired: Boolean
    ) {
        val existing = SettingKeysTable.select(SettingKeysTable.id)
            .where { SettingKeysTable.key eq key }
            .singleOrNull()
        
        if (existing == null) {
            SettingKeysTable.insert {
                it[SettingKeysTable.key] = key
                it[SettingKeysTable.settingTypeId] = typeId
                it[SettingKeysTable.description] = description
                it[SettingKeysTable.defaultValue] = defaultValue
                it[SettingKeysTable.isRequired] = isRequired
            }
        }
    }
}