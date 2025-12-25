package su.dunkan.reppo.config

import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.component.KoinComponent

@Module
@ComponentScan("su.dunkan.reppo")
@Configuration
class ApplicationConfig {
    @Single
    fun httpClient(): HttpClient {
        return HttpClient {
            install(ContentNegotiation) {
                json()
            }
//Proxy configuration for those lucky devils like me, who were spawned in wrong place and in wrong time
//            engine {
//                proxy = ProxyBuilder.socks("localhost", 1081)
//            }
        }
    }

    /**
     * Discord bot configuration properties loaded from application.yaml or environment variables.
     *
     * Properties:
     * - token: Discord bot token (from DISCORD_BOT_TOKEN environment variable or property)
     * - initCommands: Whether to automatically register slash commands on GuildCreateEvent
     *   (Default: false for safety; set to true to enable command registration)
     */
    @Single
    class ApplicationProperties : KoinComponent {
        // Discord bot token for authentication with Discord API
        val token: String? = this.getKoin().getProperty("DISCORD_BOT_TOKEN")
        val encryptionKey: String? = this.getKoin().getProperty("SETTINGS_ENCRYPTION_KEY")

        // Whether to automatically initialize and register slash commands when bot joins a guild
        // Set in application.yaml under: discord.init-commands: true
        // Default: false (disabled for safety; must be explicitly enabled)
        val initCommands: Boolean? = this.getKoin().getProperty("discord.init-commands", "false").toBoolean()
    }

    /**
     * Permission evaluator configuration properties.
     *
     * Properties:
     * - cacheTtlMinutes: Time-to-live for permission cache in minutes (Default: 5)
     */
    @Single
    class PermissionConfig : KoinComponent {
        // Time-to-live for permission cache in minutes
        // Set in application.yaml under: permission.cache-ttl-minutes: 5
        // Default: 5 minutes
        val cacheTtlMinutes: Long = this.getKoin().getProperty("permission.cache-ttl-minutes", "5").toLong()
    }


}



