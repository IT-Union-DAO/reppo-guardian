# Exposed Table Definitions

Define tables as `object` with `val` columns. Custom `instantMillis()` for timestamps.

```kotlin
object MyTable : Table("my_table") {
    val id = varchar("id", 255)
    val name = varchar("name", 255)
    val createdAt = instantMillis("created_at").clientDefault { Clock.System.now() }

    override val primaryKey = PrimaryKey(id)

    init {
        index(id, name)
    }
}
```

- **object not class** — Tables are `object` (singleton), not `class`
- **val columns** — All column definitions are `val` for immutability
- **instantMillis() for timestamps** — Use custom `instantMillis()` function for `kotlin.time.Instant` columns
- **index() in init** — Define indexes in `init` block after columns
