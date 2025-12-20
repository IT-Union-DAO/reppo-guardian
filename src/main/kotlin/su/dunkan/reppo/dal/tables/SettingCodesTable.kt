@file:OptIn(ExperimentalTime::class)

package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table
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
}