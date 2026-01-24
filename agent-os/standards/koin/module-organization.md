# Module Organization

Modules use `@Module` + `@Configuration`. Root `AppModule` handles component scanning.

```kotlin
@Module
@ComponentScan("su.dunkan.**")
@Configuration
class AppModule

@Module
@Configuration
class DatabaseModule {
    @Single fun database() = /* ... */
}
```

- **AppModule for scanning** — Root `AppModule` has `@ComponentScan("su.dunkan.**")` to auto-discover all `@Single` classes
- **Package modules** — Create `@Module` classes for packages that need explicit `@Single` function definitions (e.g., DatabaseModule)
- **Always @Configuration** — Every `@Module` class must also have `@Configuration` annotation
