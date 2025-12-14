package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime

/**
 * Setting types table for storing setting type definitions.
 * Each setting type has a code, description, and metadata.
 */
object SettingTypesTable : Table("setting_types") {
    val id = long("id").autoIncrement()
    val code = varchar("code", 50).uniqueIndex()
    val description = text("description")
    val createdAt = datetime("created_at").clientDefault { LocalDateTime.now() }
    val updatedAt = datetime("updated_at").clientDefault { LocalDateTime.now() }
    
    override val primaryKey = PrimaryKey(id)
}