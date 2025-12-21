@file:OptIn(ExperimentalTime::class)

package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import su.dunkan.reppo.dal.SettingKeys
import su.dunkan.reppo.dal.db.instantMillis
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Setting keys table for storing allowed setting keys and their types.
 * This creates a dictionary of valid settings with their associated types.
 */
object SettingCodesTable : Table("setting_types") {
    val id = long("id").autoIncrement()
    val key = long("key").uniqueIndex()
    val description = text("description")
    val updatedAt = instantMillis("updated_at").clientDefault { Clock.System.now() }

    override val primaryKey = PrimaryKey(id)

    /**
     * Seeds the SettingCodesTable with default setting keys.
     * This should be called during application startup or database initialization.
     */
    fun seedDefaultSettings() {
        transaction {
            // Check if settings already exist
            val existingKeys = SettingCodesTable.selectAll().map { it[SettingCodesTable.key] }.toSet()
            
            // Define default settings
            val defaultSettings = mapOf(
                SettingKeys.AI_MODEL to "The AI model used for scam classification",
                SettingKeys.OPENROUTER_API_KEY to "The OpenRouter API key for LLM classification",
                SettingKeys.SHADOW_CHANNEL_ID to "The Discord channel ID for shadow copies of removed scam messages",
                SettingKeys.LLM_MODEL to "The LLM model to use for message evaluation"
            )
            
            // Insert any missing default settings
            defaultSettings.forEach { (key, description) ->
                if (key !in existingKeys) {
                    SettingCodesTable.insert {
                        it[SettingCodesTable.key] = key
                        it[SettingCodesTable.description] = description
                    }
                    println("Seeded setting key: $key - $description")
                }
            }
        }
    }
}