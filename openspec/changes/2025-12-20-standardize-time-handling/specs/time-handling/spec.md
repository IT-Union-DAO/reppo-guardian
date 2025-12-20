# Time Handling Specification

## ADDED Requirements

### Requirement: Use kotlinx.datetime.Instant for all time representations
All time representations in the domain model MUST use `kotlinx.datetime.Instant` as the canonical type.

#### Scenario: Creating a new scam log entry
When creating a new scam log entry, the timestamps MUST be represented as `kotlinx.datetime.Instant`.

#### Scenario: Reading scam log entries
When reading scam log entries from the database, all timestamp fields MUST be returned as `kotlinx.datetime.Instant`.

### Requirement: Store timestamps as UTC epoch milliseconds in SQLite
All timestamps stored in SQLite MUST be persisted as UTC epoch milliseconds (Long values).

#### Scenario: Saving a scam log entry
When saving a scam log entry to the database, all timestamp fields MUST be converted to UTC epoch milliseconds before storage.

#### Scenario: Retrieving a scam log entry
When retrieving a scam log entry from the database, all timestamp fields stored as UTC epoch milliseconds MUST be converted to `kotlinx.datetime.Instant`.

### Requirement: Provide custom Exposed column type for Instant
The system MUST provide a custom Exposed column type that handles conversion between `kotlinx.datetime.Instant` and Long (epoch milliseconds).

#### Scenario: Defining a table with timestamp columns
When defining an Exposed table with timestamp columns, developers MUST use the custom column type through the `instantMillis` DSL helper.

#### Scenario: Using the custom column type
When using the custom column type, it MUST correctly convert between `kotlinx.datetime.Instant` in Kotlin code and Long values in the database.

### Requirement: Apply timezone conversions only at system boundaries
Timezone conversions MUST only be applied at system boundaries (UI, API, logging) and not in the core domain logic.

#### Scenario: Internal processing
When processing timestamps internally, all operations MUST use UTC `kotlinx.datetime.Instant` values.

#### Scenario: Displaying timestamps to users
When displaying timestamps to users, timezone conversion MAY be applied based on user preferences or system configuration.

## MODIFIED Requirements

### Requirement: Migrate existing timestamp columns
All existing timestamp columns that currently use `timestampWithTimeZone` and `OffsetDateTime` MUST be migrated to use the new `instantMillis` column type.

#### Scenario: Existing scam log entries
When reading existing scam log entries from the database, the system MUST correctly convert the existing timestamp format to `kotlinx.datetime.Instant`.

#### Scenario: Updating existing scam log entries
When updating existing scam log entries, the system MUST store timestamps using the new UTC epoch milliseconds format.

## REMOVED Requirements

### Requirement: Use java.time.OffsetDateTime for timestamps
The system MUST NO LONGER use `java.time.OffsetDateTime` for timestamp representations.

#### Scenario: Creating new entities
When creating new entities, developers MUST NOT use `java.time.OffsetDateTime` for timestamp fields.

#### Scenario: Database storage
The system MUST NO LONGER store timestamps in timezone-aware formats in the database.