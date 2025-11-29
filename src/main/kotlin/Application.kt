package su.dunkan

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.*
import su.dunkan.config.SettingsManager
import su.dunkan.discord.DiscordBot
import su.dunkan.discord.DiscordBotManager
import su.dunkan.llm.LLMClassifier
import su.dunkan.shadow.ShadowCopyManager
import su.dunkan.logging.JsonlLogger
import su.dunkan.verification.VerificationManager
import kotlinx.coroutines.runBlocking

private val logger = KotlinLogging.logger {}

fun main(args: Array<String>) = runBlocking {
    try {
        // Initialize settings manager first
        val settingsManager = SettingsManager()
        
        // Validate configuration
        if (!settingsManager.validateConfiguration()) {
            logger.error { "Settings validation failed. Please check configuration." }
            return@runBlocking
        }
        
        logger.info { "Settings loaded and validated successfully" }
        
        // Initialize components with settings manager
        val llmClassifier = LLMClassifier()
        val shadowCopyManager = ShadowCopyManager(settingsManager)
        val jsonlLogger = JsonlLogger()
        val verificationManager = VerificationManager(jsonlLogger, settingsManager)
        
        // Create Discord bot
        val discordBot = DiscordBot(
            token = System.getenv("DISCORD_BOT_TOKEN") ?: error("DISCORD_BOT_TOKEN not set"),
            shadowCopyChannelId = settingsManager.getShadowCopyChannelId() 
                ?: error("Shadow copy channel ID not configured"),
            llmClassifier = llmClassifier,
            shadowCopyManager = shadowCopyManager,
            jsonlLogger = jsonlLogger,
            verificationManager = verificationManager,
            settingsManager = settingsManager
        )
        
        val botManager = DiscordBotManager(discordBot, settingsManager)
        
        // Start bot (this will block)
        botManager.start()
        
    } catch (e: Exception) {
        logger.error(e) { "Application failed to start: ${e.message}" }
    }
}

fun Application.module() {
    configureSerialization()
    configureRouting()
}
