# Constructor Injection with @Single

All services use `@Single` annotation. No `@Factory` — services are stateless and shared.

```kotlin
@Single
class MyService(
    private val dependency: SomeDependency
) {
    // ...
}
```

- **Constructor injection only** — Declare all dependencies as constructor parameters
- **Auto-collect handlers** — Any `@Single` implementing interface `T` gets auto-injected into `List<T>` parameters
- **Stateless services** — Use `@Single` for services (repositories, handlers, strategies) — bot only needs one instance
