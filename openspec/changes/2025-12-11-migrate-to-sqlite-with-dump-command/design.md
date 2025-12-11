# Design: Migrate to SQLite with Discord Dump Command

## Architecture Overview

This design introduces SQLite database with Expose ORM to replace JSON-based settings and logging, adds Flyway for schema migrations, and implements a Discord command for dumping scam validation data.

## Database Schema Design

### 1. Settings Table

```kotlin
object SettingsTable : Table("settings") {
    val id = integer("id").autoIncrement().primaryKey()
    val key = varchar("key", 255).uniqueIndex()
    val value = text("value")
    val category = varchar("category", 100) // shadow_copy, verification, logging, metadata
    val createdAt = datetime("created_at").clientDefault { LocalDateTime.now() }
    val updatedAt = datetime("updated_at").clientDefault { LocalDateTime.now() }
}
```

### 2. Scam Log Table

```kotlin
object ScamLogTable : Table("scam_logs") {
    val id = integer("id").autoIncrement().primaryKey()
    val messageId = varchar("message_id", 255)
    val channelId = varchar("channel_id", 255)
    val userHash = varchar("user_hash", 64) // SHA256 hash
    val timestamp = datetime("timestamp")
    val text = text("text")
    val attachments = text("attachments") // JSON array
    val llmPrompt = text("llm_prompt")
    val llmRawResponse = text("llm_raw_response")
    val llmVerdict = varchar("llm_verdict", 20) // SCAM, SAFE, UNSURE
    val actionTaken = varchar("action_taken", 50) // DELETE, IGNORE, SHADOW_DELETE
    val actionTimestamp = datetime("action_timestamp")
    val modelName = varchar("model_name", 255)
    val latencyMs = long("latency_ms")
    
    // Human annotation fields
    val humanVerdict = varchar("human_verdict", 20).nullable()
    val humanComment = text("human_comment").nullable()
    val moderatorPublicKey = text("moderator_public_key").nullable()
    val moderatorDiscordId = varchar("moderator_discord_id", 255).nullable()
    val moderationTimestamp = datetime("moderation_timestamp").nullable()
    
    // Indexes for performance
    init {
        index("idx_scam_logs_timestamp", timestamp)
        index("idx_scam_logs_verdict", llmVerdict)
        index("idx_scam_logs_channel", channelId)
        index("idx_scam_logs_message_id", messageId)
    }
}
```

## Database Integration

### 1. Expose Configuration

```kotlin
object Database {
    fun connect(): Database {
        val database = Database.connect(
            url = "jdbc:sqlite:reppo_guardian.db",
            driver = "org.sqlite.JDBC"
        )
        
        // Configure SQLite for better performance
        transaction(database) {
            exec("PRAGMA foreign_keys = ON")
            exec("PRAGMA journal_mode = WAL")
            exec("PRAGMA synchronous = NORMAL")
        }
        
        return database
    }
}
```

### 2. Database Manager

```kotlin
class DatabaseManager(private val database: Database) {
    init {
        // Run Flyway migrations
        Flyway.configure()
            .dataSource(database.config.url)
            .locations("classpath:db/migration")
            .load()
            .migrate()
    }
    
    // Settings operations
    fun getSetting(key: String): String? {
        return transaction(database) {
            SettingsTable.select(SettingsTable.value)
                .where { SettingsTable.key eq key }
                .singleOrNull()
                ?.get(SettingsTable.value)
        }
    }
    
    fun setSetting(key: String, value: String, category: String) {
        transaction(database) {
            SettingsTable.insert {
                it[SettingsTable.key] = key
                it[SettingsTable.value] = value
                it[SettingsTable.category] = category
                it[updatedAt] = LocalDateTime.now()
            } onConflictUpdate {
                it[SettingsTable.value] = value
                it[SettingsTable.category] = category
                it[updatedAt] = LocalDateTime.now()
            }
        }
    }
    
    // Scam log operations
    fun insertScamLog(entry: SpamLogEntry): Int {
        return transaction(database) {
            ScamLogTable.insert {
                it[messageId] = entry.messageId
                it[channelId] = entry.channelId
                it[userHash] = entry.userHash
                it[timestamp] = LocalDateTime.parse(entry.timestamp)
                it[text] = entry.text
                it[attachments] = ObjectMapper().writeValueAsString(entry.attachments)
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
    
    fun queryScamLogs(
        verdict: String? = null,
        channelId: String? = null,
        startDate: LocalDateTime? = null,
        endDate: LocalDateTime? = null,
        limit: Int = 1000
    ): List<SpamLogEntry> {
        return transaction(database) {
            val query = ScamLogTable.selectAll()
            
            verdict?.let { query.andWhere { ScamLogTable.llmVerdict eq it } }
            channelId?.let { query.andWhere { ScamLogTable.channelId eq it } }
            startDate?.let { query.andWhere { ScamLogTable.timestamp greaterEq it } }
            endDate?.let { query.andWhere { ScamLogTable.timestamp lessEq it } }
            
            query
                .orderBy(ScamLogTable.timestamp to SortOrder.DESC)
                .limit(limit)
                .map { it.toSpamLogEntry() }
        }
    }
}
```

## Component Updates

### 1. SettingsManager Migration

```kotlin
class SettingsManager(private val databaseManager: DatabaseManager) {
    fun getSettings(): Settings {
        return Settings(
            shadowCopy = ShadowCopySettings(
                channelId = databaseManager.getSetting("shadow_copy.channel_id"),
                enabled = databaseManager.getSetting("shadow_copy.enabled")?.toBoolean() ?: true
            ),
            verification = VerificationSettings(
                moderatorPublicKeys = getModeratorPublicKeys()
            ),
            logging = LoggingSettings(
                datasetPath = databaseManager.getSetting("logging.dataset_path") ?: "dataset",
                logLevel = databaseManager.getSetting("logging.log_level") ?: "INFO",
                enableJsonLogging = databaseManager.getSetting("logging.enable_json_logging")?.toBoolean() ?: true
            ),
            metadata = MetadataSettings(
                version = databaseManager.getSetting("metadata.version") ?: "1.0.0",
                createdAt = LocalDateTime.parse(databaseManager.getSetting("metadata.created_at") ?: LocalDateTime.now().toString()),
                updatedAt = LocalDateTime.parse(databaseManager.getSetting("metadata.updated_at") ?: LocalDateTime.now().toString()),
                migratedFromEnv = databaseManager.getSetting("metadata.migrated_from_env")?.toBoolean() ?: false
            )
        )
    }
    
    fun updateShadowCopyChannelId(channelId: String): Boolean {
        return try {
            databaseManager.setSetting("shadow_copy.channel_id", channelId, "shadow_copy")
            true
        } catch (e: Exception) {
            logger.error(e) { "Failed to update shadow copy channel ID" }
            false
        }
    }
}
```

### 2. JsonlLogger Migration

```kotlin
class JsonlLogger(private val databaseManager: DatabaseManager) {
    suspend fun logMessage(message: Message, classification: MessageClassification, actionTaken: String) {
        try {
            val logEntry = createLogEntry(message, classification, actionTaken)
            databaseManager.insertScamLog(logEntry)
        } catch (e: Exception) {
            logger.error(e) { "Failed to log message to database: ${e.message}" }
        }
    }
    
    // Keep file export capability for dump command
    suspend fun exportToJsonl(
        outputStream: OutputStream,
        verdict: String? = null,
        channelId: String? = null,
        startDate: LocalDateTime? = null,
        endDate: LocalDateTime? = null
    ) {
        val logs = databaseManager.queryScamLogs(verdict, channelId, startDate, endDate)
        val objectMapper = ObjectMapper()
            .registerKotlinModule()
            .registerModule(JavaTimeModule())
        
        outputStream.bufferedWriter().use { writer ->
            logs.forEach { log ->
                writer.write(objectMapper.writeValueAsString(log))
                writer.newLine()
            }
        }
    }
}
```

## Discord Dump Command

### 1. Command Implementation

```kotlin
class DumpScamDataCommand(
    private val kord: Kord,
    private val jsonlLogger: JsonlLogger
) {
    companion object {
        const val COMMAND_NAME = "dump-scam-data"
        const val COMMAND_DESCRIPTION = "Dump scam validation data to JSONL file (Moderator only)"
    }
    
    suspend fun registerCommand() {
        kord.createGlobalChatInputCommand(COMMAND_NAME, COMMAND_DESCRIPTION) {
            string("verdict", "Filter by verdict (SCAM, SAFE, UNSURE)") {
                required = false
                choices = listOf(
                    Choice("SCAM", "SCAM"),
                    Choice("SAFE", "SAFE"),
                    Choice("UNSURE", "UNSURE")
                )
            }
            string("channel", "Filter by channel ID") {
                required = false
            }
            string("days", "Number of days to look back (default: 7)") {
                required = false
            }
        }
        
        kord.on<InteractionCreateEvent> {
            val interaction = this.interaction as? ChatInputCommandInteraction ?: return@on
            if (interaction.commandName != COMMAND_NAME) return@on
            
            handleDumpCommand(interaction)
        }
    }
    
    private suspend fun handleDumpCommand(interaction: ChatInputCommandInteraction) {
        // Verify moderator permissions
        if (!isModerator(interaction.user)) {
            interaction.respondEphemeral {
                content = "❌ This command is only available to moderators."
            }
            return
        }
        
        interaction.deferEphemeral()
        
        try {
            val verdict = interaction.command.options["verdict"]?.asString()
            val channelId = interaction.command.options["channel"]?.asString()
            val days = interaction.command.options["days"]?.asString()?.toIntOrNull() ?: 7
            val endDate = LocalDateTime.now()
            val startDate = endDate.minusDays(days.toLong())
            
            // Create JSONL file in memory
            val outputStream = ByteArrayOutputStream()
            jsonlLogger.exportToJsonl(outputStream, verdict, channelId, startDate, endDate)
            
            val filename = "scam-data-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"))}.jsonl"
            
            // Send file to moderation chat
            interaction.channel.createMessage {
                addFile(filename, outputStream.toByteArray())
                content = buildString {
                    appendLine("📊 **Scam Data Dump**")
                    appendLine("• Verdict filter: ${verdict ?: "All"}")
                    appendLine("• Channel filter: ${channelId ?: "All"}")
                    appendLine("• Date range: Last $days days")
                    appendLine("• Total entries: ${outputStream.size()}")
                }
            }
            
            interaction.respondEphemeral {
                content = "✅ Scam data dump completed and sent to this channel."
            }
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to dump scam data: ${e.message}" }
            interaction.respondEphemeral {
                content = "❌ Failed to dump scam data: ${e.message}"
            }
        }
    }
    
    private suspend fun isModerator(user: User): Boolean {
        // Check if user has moderator permissions or is in moderator list
        // Implementation depends on your moderator verification system
        return true // Placeholder - implement actual moderator check
    }
}
```

## Docker Integration

### 1. Docker Compose Update

```yaml
version: '3.8'

services:
  discord-bot:
    build: .
    container_name: reppo-guardian-bot
    restart: unless-stopped
    environment:
      - DISCORD_BOT_TOKEN=${DISCORD_BOT_TOKEN}
      - SHADOW_COPY_CHANNEL_ID=${SHADOW_COPY_CHANNEL_ID}
      - OPENROUTER_API_KEY=${OPENROUTER_API_KEY}
      - OPENROUTER_BASE_URL=${OPENROUTER_BASE_URL:-https://openrouter.ai/api/v1}
      - DATABASE_URL=jdbc:sqlite:/app/data/reppo_guardian.db
    volumes:
      - ./data:/app/data
    depends_on:
      - sqlite
    networks:
      - bot-network

  sqlite:
    image: keinos/sqlite3:latest
    container_name: reppo-guardian-db
    restart: unless-stopped
    volumes:
      - ./data:/data
    networks:
      - bot-network

networks:
  bot-network:
    driver: bridge
```

## Migration Strategy

### 1. Data Migration

```kotlin
class DataMigrationService(
    private val databaseManager: DatabaseManager,
    private val settingsFilePath: String = "settings.json"
) {
    fun migrateFromJson() {
        // Migrate settings from JSON to database
        if (File(settingsFilePath).exists()) {
            val objectMapper = ObjectMapper()
                .registerKotlinModule()
                .registerModule(JavaTimeModule())
            
            val settings = objectMapper.readValue(File(settingsFilePath), Settings::class.java)
            
            transaction {
                // Migrate shadow copy settings
                databaseManager.setSetting("shadow_copy.channel_id", settings.shadowCopy.channelId ?: "", "shadow_copy")
                databaseManager.setSetting("shadow_copy.enabled", settings.shadowCopy.enabled.toString(), "shadow_copy")
                
                // Migrate verification settings
                settings.verification.moderatorPublicKeys.forEach { (discordId, publicKey) ->
                    databaseManager.setSetting("verification.moderator_key_$discordId", publicKey, "verification")
                }
                
                // Migrate logging settings
                databaseManager.setSetting("logging.dataset_path", settings.logging.datasetPath, "logging")
                databaseManager.setSetting("logging.log_level", settings.logging.logLevel, "logging")
                databaseManager.setSetting("logging.enable_json_logging", settings.logging.enableJsonLogging.toString(), "logging")
                
                // Migrate metadata
                databaseManager.setSetting("metadata.version", settings.metadata.version, "metadata")
                databaseManager.setSetting("metadata.created_at", settings.metadata.createdAt.toString(), "metadata")
                databaseManager.setSetting("metadata.updated_at", settings.metadata.updatedAt.toString(), "metadata")
                databaseManager.setSetting("metadata.migrated_from_env", settings.metadata.migratedFromEnv.toString(), "metadata")
            }
            
            // Backup original file
            File(settingsFilePath).copyTo(File("$settingsFilePath.backup"), overwrite = true)
            logger.info { "Settings migrated from JSON to database" }
        }
    }
}
```

## Benefits Achieved

1. **Performance**: Indexed database queries for faster data access
2. **Scalability**: Handle large datasets efficiently
3. **Querying**: Complex filtering and sorting capabilities
4. **Data Integrity**: ACID transactions for reliable operations
5. **Moderation**: Easy access to scam data through Discord commands
6. **Migration**: Version-controlled schema changes with Flyway
7. **Docker**: Proper database service in containerized environment