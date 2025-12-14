package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import java.time.OffsetDateTime

/**
 * Settings table for storing application configuration per Discord server.
 * Primary key is now based on Discord server ID and setting key.
 */
object SettingsTable : Table("settings") {
    val guildId = varchar("guild_id", 255) // Discord server ID
    val settingKeyId = long("setting_key_id") references SettingCodesTable.id
    val value = text("value")
    val createdAt = timestampWithTimeZone("created_at").clientDefault { OffsetDateTime.now() }
    val updatedAt = timestampWithTimeZone("updated_at").clientDefault { OffsetDateTime.now() }

    override val primaryKey = PrimaryKey(guildId, settingKeyId)

    init {
        uniqueIndex(guildId, settingKeyId)
    }
}