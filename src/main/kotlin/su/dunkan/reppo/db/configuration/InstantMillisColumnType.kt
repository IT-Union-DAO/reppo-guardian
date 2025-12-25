package su.dunkan.reppo.db.configuration

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * DSL helper function for defining timestamp columns with Instant type.
 * This should be used instead of timestamp or timestampWithTimeZone for all new tables.
 */
@OptIn(ExperimentalTime::class)
fun Table.instantMillis(name: String): Column<Instant> =
    this.long(name).transform({ Instant.fromEpochMilliseconds(it) }, { it.toEpochMilliseconds() })