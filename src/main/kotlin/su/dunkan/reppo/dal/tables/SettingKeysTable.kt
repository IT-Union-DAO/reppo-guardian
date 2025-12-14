package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import java.time.OffsetDateTime

/**
 * Setting keys table for storing allowed setting keys and their types.
 * This creates a dictionary of valid settings with their associated types.
 */
object SettingKeysTable : Table("setting_types") {
    val id = long("id").autoIncrement()
    val key = long("key").uniqueIndex()
    val description = text("description")
    val updatedAt = timestampWithTimeZone("updated_at").clientDefault { OffsetDateTime.now() }

    override val primaryKey = PrimaryKey(id)

    init {
        uniqueIndex(key)
    }
}