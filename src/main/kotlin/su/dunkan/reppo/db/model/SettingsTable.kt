package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import su.dunkan.reppo.db.configuration.instantMillis
import kotlin.time.ExperimentalTime

/**
 * Settings table for storing application configuration per Discord server.
 * Primary key is now based on Discord server ID and setting key.
 */
object SettingsTable : Table("settings") {
    val guildId = varchar("guild_id", 255) // Discord server ID
    val settingKeyId = long("setting_key_id") references SettingCodesTable.id
    val value = text("value")

    @ExperimentalTime
    val createdAt =
        instantMillis("created_at").clientDefault { kotlin.time.Clock.System.now() }

    @OptIn(ExperimentalTime::class)
    val updatedAt =
        instantMillis("updated_at").clientDefault { kotlin.time.Clock.System.now() }

    override val primaryKey = PrimaryKey(guildId, settingKeyId)

    init {
        uniqueIndex(guildId, settingKeyId)
    }
}