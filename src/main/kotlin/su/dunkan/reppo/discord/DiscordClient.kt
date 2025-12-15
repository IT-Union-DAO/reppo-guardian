package su.dunkan.reppo.discord

import dev.kord.core.Kord
import dev.kord.core.event.guild.GuildCreateEvent
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.core.event.message.MessageCreateEvent
import dev.kord.core.on
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import kotlinx.coroutines.flow.toList
import org.koin.core.annotation.Single
import su.dunkan.reppo.config.ApplicationConfig
import su.dunkan.reppo.discord.command.SlashCommandChain

private val logger = KotlinLogging.logger { }

/**
 * DiscordEventProcessor manages the lifecycle of the Discord bot and event listeners.
 *
 * This is a singleton component (@Single scope) that:
 * - Initializes the Kord Discord client on startup
 * - Registers event listeners for Discord events (slash commands, etc.)
 * - Manages graceful shutdown of the Discord connection
 *
 * The processor is instantiated by Koin during application startup.
 * Initialize it by calling [initialize] from the Application module with the Ktor Application context.
 */
@Single
class DiscordClient(
    private val discordProperties: ApplicationConfig.DiscordProperties,
    private val slashCommandChain: SlashCommandChain,
    val client: HttpClient
) {

    suspend fun initClient() {
        if (discordProperties?.token.isNullOrBlank()) {
            logger.warn { "Discord bot token not configured. Event processor will not initialize." }
            return
        }
        logger.info { "Initializing Discord event processor..." }
        // Create and initialize the Kord client
        val kord = Kord(discordProperties.token) {
            httpClient = client
        }
        registerHandlers(kord)

        val self = kord.getSelf()
        val guilds = kord.guilds.toList()
        logger.info { "Guilds ${guilds.map { it.data.name }}" }
        logger.info { "Logged in as ${self.username}#${self.discriminator}" }
        logger.info { "Discord event listeners registered. Starting client..." }

        kord.login()
    }

    private fun registerHandlers(kord: Kord) {
        // Register slash command event listener
        kord.on<ChatInputCommandInteractionCreateEvent> {
            logger.debug { "Received slash command event: ${this.interaction.command.rootName}" }
            slashCommandChain.processCommand(this)
        }

        kord.on<GuildCreateEvent> {

        }

        kord.on<MessageCreateEvent> {
            logger.debug {
                "MessageEvent ${this.message} from ${member?.username}"
            }
        }
    }
}
