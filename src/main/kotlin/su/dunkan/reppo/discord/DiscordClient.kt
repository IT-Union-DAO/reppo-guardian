package su.dunkan.reppo.discord

import dev.kord.core.Kord
import dev.kord.core.event.Event
import dev.kord.core.event.guild.GuildCreateEvent
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent
import dev.kord.core.event.message.MessageCreateEvent
import dev.kord.core.on
import dev.kord.gateway.Intent
import dev.kord.gateway.Intents
import dev.kord.gateway.NON_PRIVILEGED
import dev.kord.gateway.PrivilegedIntent
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import kotlinx.coroutines.flow.toList
import org.koin.core.annotation.Single
import su.dunkan.reppo.config.ApplicationConfig
import su.dunkan.reppo.discord.strategy.ProcessingStrategy

private val logger = KotlinLogging.logger { }

/**
 * DiscordClient manages the lifecycle of the Discord bot and event listeners.
 *
 * This is a singleton component (@Single scope) that:
 * - Initializes the Kord Discord client on startup
 * - Registers event listeners for Discord events using ProcessingStrategy implementations
 * - Automatically registers slash commands when the bot joins a guild (via GuildCreateEvent)
 * - Manages graceful shutdown of the Discord connection
 *
 * The client uses the Strategy pattern to delegate event processing to dedicated implementations.
 * Each Discord event type (slash commands, message commands, button interactions, etc.) is handled
 * by a specific ProcessingStrategy implementation.
 *
 * The client is instantiated by Koin during application startup.
 * Initialize it by calling [initClient] from the Application module.
 *
 * Event Processing Flow:
 * 1. Discord sends an event (e.g., slash command, message create, etc.)
 * 2. DiscordClient receives the event and routes it to the appropriate ProcessingStrategy
 * 3. The strategy processes the event and performs the necessary actions
 */
@Single
class DiscordClient(
    private val discordProperties: ApplicationConfig.DiscordProperties,
    private val processingStrategies: List<ProcessingStrategy<out Event>>,
    val client: HttpClient
) {

    suspend fun initClient() {
        if (discordProperties?.token.isNullOrBlank()) {
            logger.warn { "Discord bot token not configured. Event processor will not initialize." }
            return
        }
        logger.info { "Initializing Discord client..." }
        // Create and initialize the Kord client
        val kord = Kord(discordProperties.token) {
            httpClient = client
        }
        registerHandlers(kord)

        val self = kord.getSelf()
        val guilds = kord.guilds.toList()
        logger.info { "Connected to Discord. Guilds: ${guilds.map { it.data.name }}" }
        logger.info { "Logged in as ${self.username}#${self.discriminator}" }
        logger.info { "Discord event listeners registered. Client is ready." }

        kord.login({
            @OptIn(PrivilegedIntent::class)
            intents = Intents.NON_PRIVILEGED + Intent.MessageContent
        })
    }

    private fun registerHandlers(kord: Kord) {
        // Register slash command event listener
        val slashCommandStrategy = processingStrategies.find { it::class.java.simpleName == "SlashCommandProcessingStrategy" }
        if (slashCommandStrategy != null) {
            kord.on<dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent> {
                @Suppress("UNCHECKED_CAST")
                val strategy = slashCommandStrategy as ProcessingStrategy<ChatInputCommandInteractionCreateEvent>
                logger.debug { "Processing slash command event: ${this.interaction.command.rootName}" }
                strategy.process(this)
            }
        }

        // Register message command event listener
        val messageCommandStrategy = processingStrategies.find { it::class.java.simpleName == "MessageCommandProcessingStrategy" }
        if (messageCommandStrategy != null) {
            kord.on<dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent> {
                @Suppress("UNCHECKED_CAST")
                val strategy = messageCommandStrategy as ProcessingStrategy<MessageCommandInteractionCreateEvent>
                logger.debug { "Processing message command event: ${this.interaction.invokedCommandName}" }
                strategy.process(this)
            }
        }

        // Register button interaction event listener
        val buttonInteractionStrategy = processingStrategies.find { it::class.java.simpleName == "ButtonInteractionProcessingStrategy" }
        if (buttonInteractionStrategy != null) {
            kord.on<dev.kord.core.event.interaction.ButtonInteractionCreateEvent> {
                @Suppress("UNCHECKED_CAST")
                val strategy = buttonInteractionStrategy as ProcessingStrategy<ButtonInteractionCreateEvent>
                logger.debug { "Processing button interaction event: ${this.interaction.componentId}" }
                strategy.process(this)
            }
        }

        // Register guild create event listener
        val guildCreateStrategy = processingStrategies.find { it::class.java.simpleName == "GuildCreateProcessingStrategy" }
        if (guildCreateStrategy != null) {
            kord.on<dev.kord.core.event.guild.GuildCreateEvent> {
                @Suppress("UNCHECKED_CAST")
                val strategy = guildCreateStrategy as ProcessingStrategy<GuildCreateEvent>
                logger.debug { "Processing guild create event: ${this.guild.name}" }
                strategy.process(this)
            }
        }

        // Register message create event listener
        val messageCreateStrategy = processingStrategies.find { it::class.java.simpleName == "MessageCreateProcessingStrategy" }
        if (messageCreateStrategy != null) {
            kord.on<dev.kord.core.event.message.MessageCreateEvent> {
                @Suppress("UNCHECKED_CAST")
                val strategy = messageCreateStrategy as ProcessingStrategy<MessageCreateEvent>
                logger.debug { "Processing message create event: ${this.message.id}" }
                strategy.process(this)
            }
        }
    }
}
