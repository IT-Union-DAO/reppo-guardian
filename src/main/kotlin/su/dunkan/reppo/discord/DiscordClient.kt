package su.dunkan.reppo.discord

import dev.kord.common.entity.InteractionType
import dev.kord.core.Kord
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
import su.dunkan.reppo.discord.command.CommandRegistrar
import su.dunkan.reppo.discord.command.handlers.SlashCommandChain
import su.dunkan.reppo.evaluation.MessageEvaluator
import su.dunkan.reppo.evaluation.ScamVerdict
import su.dunkan.reppo.shadow.ShadowCopyHandler

private val logger = KotlinLogging.logger { }

/**
 * DiscordClient manages the lifecycle of the Discord bot and event listeners.
 *
 * This is a singleton component (@Single scope) that:
 * - Initializes the Kord Discord client on startup
 * - Registers event listeners for Discord events (slash commands, guild events, etc.)
 * - Automatically registers slash commands when the bot joins a guild (via GuildCreateEvent)
 * - Manages graceful shutdown of the Discord connection
 *
 * The client is instantiated by Koin during application startup.
 * Initialize it by calling [initClient] from the Application module with the Ktor Application context.
 *
 * Command Registration Flow:
 * 1. Bot is invited to a guild
 * 2. Discord sends GuildCreateEvent
 * 3. DiscordClient receives event and checks discord.init-commands flag
 * 4. If enabled, invokes CommandRegistrar to register all slash commands for the guild
 * 5. Commands appear in guild's slash command menu immediately
 */
@Single
class DiscordClient(
    private val discordProperties: ApplicationConfig.DiscordProperties,
    private val slashCommandChain: SlashCommandChain,
    private val commandRegistrar: CommandRegistrar,
    private val messageEvaluator: MessageEvaluator,
    private val shadowCopyHandler: ShadowCopyHandler,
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
        // Register slash command event listener - routes commands to appropriate handlers
        kord.on<ChatInputCommandInteractionCreateEvent> {
            logger.debug { "Received slash command event: ${this.interaction.command.rootName}" }
            slashCommandChain.processCommand(this)
        }

        // Register message command event listener - routes commands to appropriate handlers
        kord.on<MessageCommandInteractionCreateEvent> {
            logger.debug { "Received message command event: ${this.interaction.invokedCommandName}" }
            // TODO: Implement message command chain processing
        }

        // Register button interaction event listener - handles SAFE/SCAM button clicks
        kord.on<ButtonInteractionCreateEvent> {
            logger.debug { "Received button interaction event: ${this.interaction.componentId}" }
            // TODO: Implement button interaction processing
        }

        // Register guild create event listener - automatically registers commands on bot join
        kord.on<GuildCreateEvent> {
            logger.info { "Bot joined guild: ${this.guild.name} (ID: ${this.guild.id})" }

            // Check if command registration is enabled
            if (discordProperties.initCommands == true) {
                logger.debug { "Registering slash commands for guild: ${this.guild.id}" }
                commandRegistrar.registerCommands(kord, this.guild.id)
            } else {
                logger.debug { "Command registration disabled (discord.init-commands=false). Skipping registration for guild: ${this.guild.id}" }
            }
        }

        // Register message create event listener for scam detection
        kord.on<MessageCreateEvent> {
            // Skip if message is from a bot (including this bot) to avoid loops
            if (message.author?.isBot == true) {
                logger.debug { "Skipping message from bot: ${message.author?.username}" }
                return@on
            }

            if (message.interaction?.data?.type == InteractionType.ApplicationCommand) {
                logger.debug { "Skipping bot interaction command: ${message.data.content}" }
                return@on
            }

            if (message.data.content.isBlank()) {
                logger.debug { "Skipping empty message from user: ${message.author?.username}" }
                return@on
            }

            // Skip if message is not in a guild (DMs)
            val guild = message.getGuildOrNull()
            if (guild == null) {
                logger.debug { "Skipping DM message from ${message.author?.username}" }
                return@on
            }

            logger.debug { "Processing message: id=${message.id}, author=${message.author?.username}" }

            // Evaluate the message using the LLM
            val evaluationResult = messageEvaluator.evaluate(guild.id.toString(), message.data.content)

            // Check if the message was flagged as SCAM
            if (evaluationResult.verdict == ScamVerdict.SCAM) {
                logger.info { "SCAM_REMOVED: message=${message.id}, channel=${message.channelId}, verdict=SCAM" }
                shadowCopyHandler.createShadowCopy(kord, message, evaluationResult, guild.id.toString())

                // Delete the original message from the channel
                message.delete("Scam message detected and removed by Reppo Guardian")
            } else {
                logger.debug { "Message evaluated as ${evaluationResult.verdict}, no action taken: id=${message.id}" }
            }
        }
    }
}
