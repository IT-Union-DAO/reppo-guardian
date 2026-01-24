# Async Handlers with Coroutines

All handlers use `suspend` functions. Discord API calls are async, defer for long operations.

```kotlin
override suspend fun handle(event: ChatInputCommandInteractionCreateEvent, ctx: MemberPermissionContext) {
    // Defer first (satisfies Discord 3-second rule)
    val response = event.interaction.deferEphemeralResponse()

    // Do async work (API calls, database queries)
    val data = repository.getData()

    // Then respond
    response.respond { content = "Done" }
}
```

- **Always suspend** — All handler methods must be `suspend` functions for Kord API calls
- **Defer first** — Call `deferEphemeralResponse()` immediately to satisfy Discord's 3-second timeout
- **Ephemeral by default** — Use ephemeral responses (visible only to caller) unless there's a reason to show to everyone
