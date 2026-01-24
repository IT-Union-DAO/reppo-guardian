# Eager Initialization with createdAtStart

Use `createdAtStart = true` for services that must initialize before other services can start.

```kotlin
@Single(createdAtStart = true)
fun database(): Database {
    // ...
}
```

- **Database first** — Database connection and migrations must run before any repository/service starts
- **Dependency order** — Mark services that other services depend on at startup with `createdAtStart = true`
- **Do NOT overuse** — Only use for true startup dependencies, not for general services
