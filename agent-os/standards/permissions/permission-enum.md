# Permission Enum

Define permissions as `enum class`. Handlers declare which permission they evaluate.

```kotlin
enum class UserPermission {
    ADMINISTRATOR,
    MODERATOR
}

interface PermissionEvaluationHandler {
    fun getHandledPermission(): UserPermission
    suspend fun handleEvaluation(context: MemberPermissionContext, member: MemberData): MemberPermissionContext
}

@Single
class AdministratorPermissionHandler : PermissionEvaluationHandler {
    override fun getHandledPermission() = UserPermission.ADMINISTRATOR
    // ...
}
```

- **enum class for permissions** — Define all permission types as `enum class` entries
- **getHandledPermission()** — Each handler implements `getHandledPermission()` to declare which permission it evaluates
- **One enum per permission type** — Add new permission types as enum entries
