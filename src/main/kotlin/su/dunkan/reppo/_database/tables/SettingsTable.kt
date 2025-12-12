package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime

/**
 * Settings table for storing application configuration as key-value pairs.
 * Categories: shadow_copy, verification, logging, metadata
 */
object SettingsTable : Table("settings") {
    val id = integer("id").autoIncrement()
    val key = varchar("key", 255).uniqueIndex()
    val value = text("value")
    val category = varchar("category", 100)
    val createdAt = datetime("created_at").clientDefault { LocalDateTime.now() }
    val updatedAt = datetime("updated_at").clientDefault { LocalDateTime.now() }

    override val primaryKey = PrimaryKey(id)
}