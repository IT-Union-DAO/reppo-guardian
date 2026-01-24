# Configuration Properties

Config properties are nested `@Single` classes that extend `KoinComponent`.

```kotlin
@Module
@Configuration
class ApplicationConfig {
    @Single
    class AppProperties : KoinComponent {
        val token: String? = getKoin().getProperty("DISCORD_BOT_TOKEN")
        val initCommands: Boolean = getKoin().getProperty("discord.init-commands", "false").toBoolean()
    }
}
```

- **Nested classes** — Define config as nested `@Single` inner classes for organization and lazy loading
- **Extend KoinComponent** — Required to access `getKoin().getProperty()`
- **Provide defaults** — Use nullable or provide default values in `getProperty(key, default)`
