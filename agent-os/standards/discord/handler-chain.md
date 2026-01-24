# Command Handler Chain

Use Chain of Responsibility for slash commands. First matching handler processes the command.

```kotlin
@Single
class SlashCommandChain(
    private val handlers: List<SlashCommandHandler>,
    private val permissionEvaluator: PermissionEvaluator
) {
    suspend fun processCommand(event: ChatInputCommandInteractionCreateEvent) {
        for (handler in handlers) {
            if (handler.canHandle(event)) {
                // Permission check, then handle
                return
            }
        }
    }
}
```

- **Implement SlashCommandHandler** — Each command is a `@Single` class implementing `SlashCommandHandler`
- **canHandle() for matching** — Return `true` when `event.interaction.command.rootName == "your-command"`
- **First match wins** — Chain stops at first handler where `canHandle()` returns `true`
