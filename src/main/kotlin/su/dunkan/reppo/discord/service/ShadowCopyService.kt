package su.dunkan.reppo.discord.service

import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.TextChannel
import dev.kord.rest.builder.message.actionRow
import dev.kord.rest.builder.message.embed
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.ai.EvaluationResult
import su.dunkan.reppo.ai.ScamVerdict
import su.dunkan.reppo.db.SettingKeys
import su.dunkan.reppo.db.repository.ScamLogRepository
import su.dunkan.reppo.db.repository.SettingsRepository
import su.dunkan.reppo.util.AppConstants
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Component responsible for creating shadow copies of scam messages to a dedicated channel
 * and persisting the evaluation data to the database for audit and review.
 *
 * This handler creates an embed containing the message content and metadata, sends it
 * to the configured shadow channel, and stores the data in the scam log repository.
 *
 * @property settingsRepository Repository for accessing shadow channel configuration
 * @property scamLogRepository Repository for persisting scam evaluation data
 */
@OptIn(ExperimentalTime::class)
@Single
class ShadowCopyService(
    private val settingsRepository: SettingsRepository,
    private val scamLogRepository: ScamLogRepository
) {
    private val logger = KotlinLogging.logger {}

    /**
     * Creates a shadow copy of a detected scam message in the configured shadow channel
     * and persists the message data to the database.
     *
     * @param kord The Kord client instance for Discord API access
     * @param scamMessage The original Discord message that was flagged as scam
     * @param evaluationResult The result of the message evaluation
     * @param guildId The Discord guild ID where the original message was posted
     */
    suspend fun createShadowCopy(
        kord: Kord,
        scamMessage: Message,
        evaluationResult: EvaluationResult,
        guildId: String
    ) {
        // Load the shadow channel ID from settings
        val shadowChannelId = settingsRepository.getSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID)
            ?: throw IllegalStateException("Shadow channel not configured for guild $guildId")

        // Fetch the shadow channel
        val shadowChannel = kord.getChannelOf<TextChannel>(Snowflake(shadowChannelId))
            ?: throw IllegalStateException("Shadow channel $shadowChannelId not found or not accessible")

        // Create and send the shadow copy embed
        val createdMessage: Message = shadowCopyMessage(shadowChannel, scamMessage, evaluationResult)

        // Persist the scam log to the database
        val attachmentsJson = if (scamMessage.attachments.isNotEmpty()) {
            // Convert attachments to JSON array format
            scamMessage.attachments.joinToString(",", prefix = "[", postfix = "]") { "\"${it.url}\"" }
        } else {
            "[]"
        }

        // Convert Kord timestamp to kotlin.time.Instant
        val timestamp: Instant = Instant.fromEpochMilliseconds(scamMessage.timestamp.toEpochMilliseconds())

        // Get guild ID from the shadow channel's guild
        val guildId = shadowChannel.getGuild().id.toString()

        val scamLogData =
            prepareScamLogEntry(createdMessage, scamMessage, guildId, timestamp, attachmentsJson, evaluationResult)
        val scamLogId = scamLogRepository.insertScamLog(scamLogData)

        logger.info {
            "SHADOW_COPY_CREATED: message=${scamMessage.id}, channel=${scamMessage.channelId}, " +
                    "shadowChannel=$shadowChannelId, verdict=${evaluationResult.verdict}, logId=$scamLogId"
        }
    }

    private fun prepareScamLogEntry(
        shadowCopiedMessage: Message,
        scamMessage: Message,
        guildId: String,
        timestamp: Instant,
        attachmentsJson: String,
        evaluationResult: EvaluationResult
    ): ScamLogRepository.ScamLogData = ScamLogRepository.ScamLogData(
        logId = shadowCopiedMessage.id.toString(),
        messageId = scamMessage.id.toString(),
        channelId = scamMessage.channelId.toString(),
        guildId = guildId,
        userId = scamMessage.author?.id?.toString() ?: "unknown",
        timestamp = timestamp,
        text = scamMessage.content,
        attachments = attachmentsJson,
        llmPrompt = evaluationResult.prompt,
        llmRawResponse = evaluationResult.rawResponse,
        llmVerdict = evaluationResult.verdict.name,
        actionTaken = "SHADOW_DELETE",
        modelName = evaluationResult.modelName
    )

    private suspend fun shadowCopyMessage(
        shadowChannel: TextChannel,
        scamMessage: Message,
        evaluationResult: EvaluationResult
    ): Message = shadowChannel.createMessage() {
        embed {
            title = "🚨 Scam Detected"
            description = if (scamMessage.content.length > 4000) {
                scamMessage.content.substring(0, 4000) + "..."
            } else {
                scamMessage.content
            }

            color = when (evaluationResult.verdict) {
                ScamVerdict.SCAM -> Color(255, 0, 0)
                else -> Color(0, 0, 255)
            }

            field {
                name = AppConstants.EMBED_MESSAGE_ID_FIELD
                value = scamMessage.id.toString()
                inline = true
            }

            field {
                name = "Channel"
                value = "<#${scamMessage.channelId}>"
                inline = true
            }

            field {
                name = "Author"
                value = "<@${scamMessage.author?.id}>"
                inline = true
            }

            field {
                name = "Verdict"
                value = evaluationResult.verdict.name
                inline = true
            }

            footer {
                text = "Shadow Copy System"
            }
        }

        // Add SAFE/SCAM buttons for moderator interaction
        actionRow {
            interactionButton(ButtonStyle.Success, "safe-${scamMessage.id}") {
                label = "SAFE"
            }
            interactionButton(ButtonStyle.Danger, "scam-${scamMessage.id}") {
                label = "SCAM"
            }
        }
    }
}