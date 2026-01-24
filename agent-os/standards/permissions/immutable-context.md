# Immutable Permission Context

Permission context is an immutable `data class` with `copy()` for updates.

```kotlin
data class MemberPermissionContext(
    val guildId: String,
    val userId: String,
    val permissions: Map<UserPermission, Boolean> = emptyMap(),
    val evaluatedAt: Instant = Instant.DISTANT_PAST
) {
    fun isAdmin() = permissions.getOrDefault(UserPermission.ADMINISTRATOR, false)
    fun isModerator() = permissions.getOrDefault(UserPermission.MODERATOR, false)

    fun withPermission(permission: UserPermission, value: Boolean): MemberPermissionContext {
        return copy(permissions = permissions + (permission to value))
    }
}
```

- **data class** — Use `data class` for immutability and auto-generated `equals()`, `hashCode()`, `copy()`
- **Convenience methods** — Add `isAdmin()`, `isModerator()` etc. for common permission checks
- **withPermission() for updates** — Return `copy()` with updated permissions map, never mutate in place
