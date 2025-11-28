package su.dunkan

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.*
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
        // Initialize components
        val llmClassifier = LLMClassifier()
        val shadowCopyManager = ShadowCopyManager()
        val jsonlLogger = JsonlLogger()
        val verificationManager = VerificationManager(jsonlLogger)
        
        // Create Discord bot
        val discordBot = DiscordBot(
            token = System.getenv("DISCORD_BOT_TOKEN") ?: error("DISCORD_BOT_TOKEN not set"),
            shadowCopyChannelId = System.getenv("SHADOW_COPY_CHANNEL_ID") ?: error("SHADOW_COPY_CHANNEL_ID not set"),
            llmClassifier = llmClassifier,
            shadowCopyManager = shadowCopyManager,
            jsonlLogger = jsonlLogger,
            verificationManager = verificationManager
        )
        
        val botManager = DiscordBotManager(discordBot)
        
        // Start bot (this will block)
        botManager.start()
        
    } catch (e: Exception) {
        logger.error(e) { "Application failed to start: ${e.message}" }
        System.exit(1)
    }
}

fun Application.module() {
    configureSerialization()
    configureRouting()
}
