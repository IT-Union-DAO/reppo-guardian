# Processing Strategy Pattern

Use `ProcessingStrategy<T>` for handling Discord event types. Separates routing from processing.

```kotlin
interface ProcessingStrategy<T : Event> {
    fun canHandle(event: T): Boolean
    suspend fun process(event: T)
}

@Single
class MyEventProcessingStrategy : ProcessingStrategy<MyEvent> {
    override fun canHandle(event: MyEvent) = true
    override suspend fun process(event: MyEvent) { /* ... */ }
}
```

- **One strategy per event type** — Each Discord event type gets its own `@Single` ProcessingStrategy
- **Auto-injection** — DiscordClient receives `List<ProcessingStrategy<out Event>>` automatically
- **canHandle() return true** — For event-specific strategies, `canHandle()` returns `true` (handled by registration in DiscordClient)
