# Repository Pattern

Wrap Exposed DSL in repositories. All DB operations in `transaction(database)` blocks.

```kotlin
@Single
class MyRepository(private val database: Database) {
    fun getData(id: String): MyData? = transaction(database) {
        MyTable.selectAll().where { MyTable.id eq id }
            .singleOrNull()?.let { MyData.fromRow(it) }
    }
}

data class MyData(val id: String, val name: String) {
    companion object {
        fun fromRow(row: ResultRow) = MyData(row[MyTable.id], row[MyTable.name])
    }
}
```

- **Always use transactions** — All DB operations must be wrapped in `transaction(database) { }`
- **Data classes for models** — Define data classes for domain models, not ResultRow exposure
- **fromRow() companion** — Static `fromRow(ResultRow)` maps DB rows to domain models
