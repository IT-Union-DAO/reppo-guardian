# Handler Permission Checks

Always check permissions before executing command logic.

```kotlin
interface CommandHandler<T> {
    fun canHandle(event: T): Boolean
    suspend fun handle(event: T, permissionsContext: MemberPermissionContext)
    suspend fun hasPermission(permissionsContext: MemberPermissionContext): Boolean
}

// In SlashCommandChain:
for (handler in handlers) {
    if (handler.canHandle(event)) {
        val context = permissionEvaluator.evaluatePermissions(member)
        if (handler.hasPermission(context)) {
            handler.handle(event, context)
        }
        return
    }
}
```

- **hasPermission() required** — Every handler must implement `hasPermission()` returning authorization result
- **Check before handle()** — Chain calls `hasPermission()` before `handle()`, never executes unauthorized commands
- **Context passed to handle()** — `MemberPermissionContext` passed to `handle()` for granular checks within handler if needed
