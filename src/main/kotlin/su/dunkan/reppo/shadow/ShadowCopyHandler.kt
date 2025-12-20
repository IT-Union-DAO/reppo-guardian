package su.dunkan.reppo.shadow

import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.TextChannel
import dev.kord.rest.builder.message.embed
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.dal.ScamLogRepository
import su.dunkan.reppo.dal.SettingKeys
import su.dunkan.reppo.dal.SettingsRepository
import su.dunkan.reppo.evaluation.EvaluationResult
import su.dunkan.reppo.evaluation.ScamVerdict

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
@Single
class ShadowCopyHandler(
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
        val createdMessage: Message = shadowChannel.createMessage() {
            messageReference = scamMessage.id
            embed {
                title = "🚨 Scam Detected"
                description = if (scamMessage.content.length > 4000) {
                    scamMessage.content.substring(0, 4000) + "..."
                } else {
                    scamMessage.content
                }

                color = when (evaluationResult.verdict) {
                    ScamVerdict.SCAM -> dev.kord.common.Color(255, 0, 0)
                    else -> dev.kord.common.Color(0, 0, 255)
                }

                field {
                    name = "scamMessage ID"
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
        }


        // Persist the scam log to the database
        val attachmentsJson = if (scamMessage.attachments.isNotEmpty()) {
            // Convert attachments to JSON array format
            scamMessage.attachments.joinToString(",", prefix = "[", postfix = "]") { "\"${it.url}\"" }
        } else {
            "[]"
        }

        val scamLogId = scamLogRepository.insertScamLog(
            messageId = scamMessage.id.toString(),
            channelId = scamMessage.channelId.toString(),
            userId = scamMessage.author?.id?.toString() ?: "unknown",
            timestamp = scamMessage.timestamp,
            text = scamMessage.content,
            attachments = attachmentsJson,
            llmPrompt = evaluationResult.prompt,
            llmRawResponse = evaluationResult.rawResponse,
            llmVerdict = evaluationResult.verdict.name,
            actionTaken = "SHADOW_DELETE",
            modelName = evaluationResult.modelName
        )

        logger.info {
            "SHADOW_COPY_CREATED: message=${scamMessage.id}, channel=${scamMessage.channelId}, " +
                    "shadowChannel=$shadowChannelId, verdict=${evaluationResult.verdict}, logId=$scamLogId"
        }
    }

//    /**
//     * Builds an embed containing the message data for the shadow copy.
//     *
//     * @param message The original Discord message
//     * @param verdict The evaluation verdict for the message
//     * @return Lambda for configuring the embed
//     */
//    private fun buildShadowEmbed(message: Message, verdict: ScamVerdict): EmbedBuilder =
//        return UserMessageCreateBuilder().embed()
}