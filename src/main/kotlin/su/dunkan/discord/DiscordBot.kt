package su.dunkan.discord

import com.fasterxml.jackson.databind.SerializationFeature
import dev.kord.common.http.httpEngine
import dev.kord.core.Kord
import dev.kord.core.builder.kord.KordBuilder
import dev.kord.core.builder.kord.configure
import dev.kord.core.event.message.MessageCreateEvent
import dev.kord.core.on
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.jackson.jackson
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.config.DiscordConfiguration
import su.dunkan.llm.KoogLLMClassifier
import su.dunkan.llm.MessageClassifierInterface
import su.dunkan.model.ScamVerdict
import su.dunkan.shadow.ShadowCopyManager
import su.dunkan.logging.JsonlLogger
import su.dunkan.verification.VerificationManager
import su.dunkan.commands.ChannelRegistrationCommand
import su.dunkan.model.MessageClassification
import su.dunkan.validation.ChannelValidator

private val logger = KotlinLogging.logger {}

/**
 * Main Discord bot implementation using Kord library.
 * Handles MessageCreateEvent and coordinates with other systems.
 * Includes channel registration command functionality.
 * Updated to use dependency injection and configuration management.
 */
class DiscordBot(
    private val token: String,
    private val shadowCopyChannelId: String,
    private val llmClassifier: MessageClassifierInterface,
    private val shadowCopyManager: ShadowCopyManager,
    private val jsonlLogger: JsonlLogger,
    private val verificationManager: VerificationManager,
    private val configuration: ApplicationConfiguration
) {
    // Use configuration instead of environment variable
    private val useKoogClassifier = configuration.discord.bot.useKoogClassifier
    lateinit var kord: Kord

    /**
     * Starts Discord bot and registers event handlers.
     */
    suspend fun start() {
        try {
            kord = Kord(token) {
                httpClient?.config {
                    install(ContentNegotiation) {
                        jackson {
                            enable(SerializationFeature.INDENT_OUTPUT)
                        }
                    }
                }
            }

            // Initialize components
            shadowCopyManager.initialize(kord)
            verificationManager.initialize(kord)
            
            // Register channel registration command
            val channelValidator = ChannelValidator(kord)
            val channelCommand = ChannelRegistrationCommand(
                kord = kord,
                configuration = configuration,
                shadowCopyManager = shadowCopyManager,
                channelValidator = channelValidator
            )
            channelCommand.registerCommand()
            
            // Register message event handler
            kord.on<MessageCreateEvent> {
                handleMessageCreate(this)
            }
            
            // Login and start listening
            kord.login()
            logger.info { "Discord bot started successfully" }
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to start Discord bot: ${e.message}" }
            throw e
        }
    }

    /**
     * Stops Discord bot gracefully.
     */
    suspend fun stop() {
        try {
            if (::kord.isInitialized) {
                kord.logout()
                logger.info { "Discord bot stopped gracefully" }
            }
        } catch (e: Exception) {
            logger.error(e) { "Error stopping Discord bot: ${e.message}" }
        }
    }

    /**
     * Handles incoming MessageCreateEvent.
     */
    private suspend fun handleMessageCreate(event: MessageCreateEvent) {
        try {
            // Ignore bot messages
            if (event.message.author?.isBot == true) {
                return
            }

            logger.debug { "Processing message from ${event.message.author?.username}" }
            
            // Classify message using LLM (or Koog if enabled)
            val classifier = if (useKoogClassifier) {
                // Create Koog classifier with configuration
                KoogLLMClassifier(configuration)
            } else {
                llmClassifier
            }
            val classification = classifier.classifyMessage(event.message.content)
            
            // Handle based on classification
            when (classification.verdict) {
                ScamVerdict.SCAM -> handleScamMessage(event, classification)
                ScamVerdict.UNSURE -> handleUnsureMessage(event, classification)
                ScamVerdict.SAFE -> handleSafeMessage(event, classification)
            }
            
        } catch (e: Exception) {
            logger.error(e) { "Error handling message: ${e.message}" }
        }
    }

    /**
     * Handles SCAM verdict - shadow delete and log.
     */
    private suspend fun handleScamMessage(event: MessageCreateEvent, classification: MessageClassification) {
        logger.info { "SCAM detected from ${event.message.author?.username} - performing shadow delete" }
        
        // Create shadow copy before deleting
        shadowCopyManager.createShadowCopy(event.message, classification.verdict)
        
        // Delete message
        event.message.delete("Scam content detected")
        
        // Log the action
        jsonlLogger.logMessage(event.message, classification, "SHADOW_DELETE")
    }

    /**
     * Handles UNSURE verdict - shadow delete and log.
     */
    private suspend fun handleUnsureMessage(event: MessageCreateEvent, classification: MessageClassification) {
        logger.info { "UNSURE classification from ${event.message.author?.username} - performing shadow delete" }
        
        // Create shadow copy before deleting
        shadowCopyManager.createShadowCopy(event.message, classification.verdict)
        
        // Delete message
        event.message.delete("Content flagged as potentially harmful")
        
        // Log the action
        jsonlLogger.logMessage(event.message, classification, "SHADOW_DELETE")
    }

    /**
     * Handles SAFE verdict - log only.
     */
    private suspend fun handleSafeMessage(event: MessageCreateEvent, classification: MessageClassification) {
        logger.debug { "SAFE message from ${event.message.author?.username} - no action taken" }
        
        // Only log the action
        jsonlLogger.logMessage(event.message, classification, "IGNORE")
    }
}