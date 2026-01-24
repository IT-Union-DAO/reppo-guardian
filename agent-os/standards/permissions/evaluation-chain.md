# Permission Evaluation Chain

Use chain of handlers for permission evaluation. Each handler evaluates one permission type.

```kotlin
interface PermissionEvaluationHandler {
    fun getHandledPermission(): UserPermission
    suspend fun handleEvaluation(context: MemberPermissionContext, member: MemberData): MemberPermissionContext
}

// In PermissionEvaluator:
for (handler in handlers) {
    context = handler.handleEvaluation(context, member)
}
```

- **One handler per permission** — Each handler evaluates one `UserPermission` type
- **Return updated context** — Handlers use `context.withPermission(permission, value)` to return updated immutable context
- **Auto-injected handlers** — `PermissionEvaluator` receives `List<PermissionEvaluationHandler>` automatically via Koin
