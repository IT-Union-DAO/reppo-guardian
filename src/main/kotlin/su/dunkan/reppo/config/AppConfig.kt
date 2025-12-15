package su.dunkan.reppo.config

import io.ktor.client.*
import io.ktor.client.engine.*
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
            engine {
                proxy = ProxyBuilder.socks("localhost", 1081)
            }
        }
    }

    @Single
    class DiscordProperties : KoinComponent {
        //        @Property("DISCORD_BOT_TOKEN") val token: String,
        val token: String? = this.getKoin().getProperty("DISCORD_BOT_TOKEN");
        var initCommands: Boolean? = this.getKoin().getProperty("discord.init-commands", "false").toBoolean()
    }


}



