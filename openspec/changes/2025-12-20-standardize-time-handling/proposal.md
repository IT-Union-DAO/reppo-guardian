# Proposal: Standardize Time Handling with kotlinx.datetime

## Status

Proposed

## Context

The project currently uses `java.time.OffsetDateTime` with Exposed's `timestampWithTimeZone` for storing timestamps in SQLite. This approach has several issues:

1. SQLite doesn't natively support timezones, making the storage inefficient
2. The project lacks a consistent time handling strategy
3. There's no clear migration path to more efficient time representations
4. The current approach doesn't align with Kotlin Multiplatform best practices

The project should adopt `kotlinx.datetime.Instant` as the standard time representation and store timestamps as UTC epoch milliseconds in SQLite for better performance and consistency.

## Decision

Adopt the following conventions for time handling:

1. **Domain Model**
   - Use `kotlinx.datetime.Instant` as the single canonical type representing a moment in time
   - Avoid `LocalDateTime` and timezone-dependent types in core domain logic

2. **Persistence (SQLite)**
   - Store timestamps as INTEGER values representing UTC epoch milliseconds
   - Do not store local datetime strings or timezone-specific formats

3. **Exposed Mapping**
   - Implement a custom `ColumnType` that:
     - Persists `Instant` as Long (epoch milliseconds) in SQLite
     - Exposes `Instant` in Kotlin code
   - Provide a shared DSL helper `instantMillis(...)` and require its usage across all tables

4. **Time Zones**
   - Apply time zone conversions only at system boundaries (UI, API, logging)
   - Internally and in the database, always operate on UTC instants

## Consequences

### Positive
- A single, unambiguous time model across the project
- Elimination of timezone-related bugs
- Efficient sorting and range queries in SQLite
- Straightforward migration path to other databases
- Compatible with Kotlin Multiplatform
- Better performance with integer-based timestamps

### Negative
- SQLite data is not human-readable without conversion
- Requires custom Exposed infrastructure
- Migration of existing data may be required

## Validation

This proposal will be validated by:
1. Implementing the custom column type
2. Updating all existing tables to use the new time handling
3. Ensuring all tests pass after the migration
4. Verifying performance improvements in database operations