package su.dunkan.shadow

import dev.kord.core.Kord
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.TextChannel
import dev.kord.common.entity.Snowflake
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.SettingsManager
import su.dunkan.llm.MessageClassification
import su.dunkan.model.ScamVerdict
import su.dunkan.model.ShadowCopy
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val logger = KotlinLogging.logger {}

/**
 * Manages shadow copy creation and posting to moderator channels.
 * Uses persistent settings for channel configuration.
 */
class ShadowCopyManager(
    private val settingsManager: SettingsManager
) {
    private lateinit var kord: Kord
    private val timestampFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    /**
     * Initializes shadow copy manager with Kord instance.
     */
    suspend fun initialize(kord: Kord) {
        this.kord = kord
        logger.info { "Shadow copy manager initialized with persistent settings" }
    }

    /**
     * Creates a shadow copy for a message and posts it to moderator channel.
     */
    suspend fun createShadowCopy(message: Message, verdict: ScamVerdict) {
        try {
            val shadowCopy = buildShadowCopy(message, verdict)
            val yamlContent = shadowCopy.toYaml()
            
            // Post to shadow copy channel
            postShadowCopyToChannel(yamlContent)
            
            logger.info { "Shadow copy created for message ${message.id}" }
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to create shadow copy: ${e.message}" }
        }
    }

    /**
     * Builds a ShadowCopy object from a Discord message.
     */
    private fun buildShadowCopy(message: Message, verdict: ScamVerdict): ShadowCopy {
        return ShadowCopy(
            originalUser = message.author?.tag ?: "Unknown",
            originalMessageId = message.id.toString(),
            originalChannel = message.channel.mention,
            text = message.content,
            attachments = message.attachments.map { it.url },
            llmVerdict = verdict.name,
            timestamp = LocalDateTime.now().format(timestampFormatter)
        )
    }

    /**
     * Posts shadow copy content to designated moderator channel.
     */
    private suspend fun postShadowCopyToChannel(yamlContent: String) {
        val channelId = settingsManager.getShadowCopyChannelId()
        if (channelId == null) {
            logger.error { "Shadow copy channel ID not configured in settings" }
            return
        }
            
        val channel = kord.getChannel(Snowflake(channelId)) as? TextChannel
        if (channel == null) {
            logger.error { "Shadow copy channel not found: $channelId" }
            return
        }

        // Create message in shadow copy channel
        channel.createMessage("🚨 **SHADOW COPY** 🚨\n```yaml\n$yamlContent\n```")
    }

    /**
     * Validates that shadow copy channel is accessible.
     */
    suspend fun validateShadowCopyChannel(): Boolean {
        return try {
            val channelId = settingsManager.getShadowCopyChannelId() ?: return false
            val channel = kord.getChannel(Snowflake(channelId)) as? TextChannel
            channel != null
        } catch (e: Exception) {
            logger.error(e) { "Shadow copy channel validation failed: ${e.message}" }
            false
        }
    }

    /**
     * Gets current shadow copy channel ID from settings.
     */
    fun getShadowCopyChannelId(): String? {
        return settingsManager.getShadowCopyChannelId()
    }

    /**
     * Updates shadow copy channel ID in settings.
     */
    suspend fun updateShadowCopyChannelId(channelId: String): Boolean {
        val success = settingsManager.updateShadowCopyChannelId(channelId)
        if (success) {
            logger.info { "Shadow copy channel ID updated to: $channelId" }
        } else {
            logger.error { "Failed to update shadow copy channel ID" }
        }
        return success
    }

}