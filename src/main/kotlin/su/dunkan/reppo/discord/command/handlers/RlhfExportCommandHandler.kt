package su.dunkan.reppo.discord.command.handlers

import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.request.forms.*
import io.ktor.utils.io.jvm.javaio.*
import org.koin.core.annotation.Single
import su.dunkan.reppo.dal.ScamLogRepository
import su.dunkan.reppo.permissions.PermissionEvaluator
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.time.ExperimentalTime

/**
 * RlhfExportCommandHandler processes the /rlhf-export command.
 *
 * This handler exports all annotated scam logs as a JSONL file for RLHF dataset creation.
 */
@Single
@OptIn(ExperimentalTime::class)
class RlhfExportCommandHandler(
    private val scamLogRepository: ScamLogRepository,
    private val permissionEvaluator: PermissionEvaluator
) : SlashCommandHandler {
    private val logger = KotlinLogging.logger { }

    override fun canHandle(event: ChatInputCommandInteractionCreateEvent): Boolean {
        return event.interaction.command.rootName == "rlhf-export"
    }

    override suspend fun handle(event: ChatInputCommandInteractionCreateEvent) {
        val interaction = event.interaction
        logger.info { "RLHF export command received from user ${interaction.user.id}" }

        // Defer the response to allow time for processing
        val response = interaction.deferEphemeralResponse()
        var guildId = interaction.data.guildId.value ?: run {
            response.respond {
                content = "This command can only be used in a guild."
            }
            return
        }
        // Validate permissions
        val member = interaction.user.asMemberOrNull(guildId) ?: run {
            response.respond {
                content = "No such member exists"
            }
            return
        }

        val permissionContext = permissionEvaluator.evaluatePermissions(member)
        if (!permissionContext.isAdmin() && !permissionContext.isModerator()) {
            response.respond {
                content = "You don't have permission to use this command."
            }
            return
        }

        try {
            // Get annotated scam logs as JSONL
            val jsonlLines = scamLogRepository.getAnnotatedScamLogsAsJsonl(guildId.toString())

            if (jsonlLines.isEmpty()) {
                response.respond {
                    content = "No annotated scam logs found for this guild."
                }
                return
            }

            // Create a temporary file with the JSONL data
            val tempFile = File.createTempFile("rlhf-dataset", ".jsonl")
            tempFile.writeText(jsonlLines.joinToString("\n"))

            // Send the file to the channel
            interaction.channel.createMessage {
                content = "Here is the RLHF dataset export for annotated scam logs."
                addFile("rlhf-dataset.jsonl", ChannelProvider(tempFile.readBytes().size.toLong()) {
                    ByteArrayInputStream(tempFile.readBytes()).toByteReadChannel()
                })
            }

            // Clean up the temporary file
            tempFile.delete()

            response.respond {
                content = "RLHF dataset export completed successfully! Check the file above."
            }

            logger.info { "RLHF export completed for guild ${guildId} with ${jsonlLines.size} entries" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to export RLHF dataset for guild ${guildId}" }
            response.respond {
                content = "Failed to export RLHF dataset: ${e.message}"
            }
        }
    }
}