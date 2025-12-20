# Design: Time Handling Standardization

## Overview

This design document outlines the implementation approach for standardizing time handling in the Reppo Guardian project. The goal is to replace the current `java.time.OffsetDateTime` approach with `kotlinx.datetime.Instant` and store timestamps as UTC epoch milliseconds in SQLite.

## Implementation Plan

### 1. Add kotlinx-datetime dependency

First, we need to add the kotlinx-datetime library to the project dependencies.

### 2. Create Custom Column Type

We'll implement a custom Exposed column type that can handle the conversion between `kotlinx.datetime.Instant` and Long (epoch milliseconds).

### 3. Create DSL Helper

We'll create a DSL helper function that makes it easy to define timestamp columns in Exposed table definitions.

### 4. Migrate Existing Tables

We'll update all existing tables to use the new time handling approach:
- ScamLogTable
- SettingsTable
- SettingCodesTable

### 5. Update Repository Layers

We'll update the repository layers to work with `kotlinx.datetime.Instant` instead of `java.time.OffsetDateTime`.

### 6. Update Business Logic

We'll update any business logic that currently uses `java.time.OffsetDateTime` to use `kotlinx.datetime.Instant`.

## Technical Details

### Custom Column Type Implementation

The custom column type will extend Exposed's `LongColumnType` and handle the conversion between `Instant` and `Long`:

```kotlin
class InstantMillisColumnType : LongColumnType() {
    override fun valueFromDB(value: Any): Any =
        Instant.fromEpochMilliseconds((value as Number).toLong())

    override fun notNullValueToDB(value: Any): Any =
        (value as Instant).toEpochMilliseconds()
}
```

### DSL Helper Implementation

The DSL helper will register columns with the custom column type:

```kotlin
fun Table.instantMillis(name: String): Column<Instant> =
    registerColumn(name, InstantMillisColumnType())
```

## Migration Strategy

### Backward Compatibility

During the migration, we need to ensure that existing data can be read correctly. This may require:
1. Creating a database migration script
2. Handling the conversion of existing timestamp data
3. Ensuring the application can read both old and new formats during the transition

### Testing Approach

We'll need to create comprehensive tests to ensure:
1. The new column type correctly converts between Instant and Long
2. Existing data can be migrated correctly
3. All repository functions work with the new time handling
4. Performance improvements are realized