package su.dunkan.reppo.discord.commands.registration.handlers.slash.impl

import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.request.forms.*
import io.ktor.utils.io.jvm.javaio.*
import org.koin.core.annotation.Single
import su.dunkan.reppo.db.repository.ScamLogRepository
import su.dunkan.reppo.discord.acl.MemberPermissionContext
import su.dunkan.reppo.discord.commands.registration.handlers.slash.SlashCommandHandler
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
    private val scamLogRepository: ScamLogRepository
) : SlashCommandHandler {
    private val logger = KotlinLogging.logger { }

    override fun canHandle(event: ChatInputCommandInteractionCreateEvent): Boolean {
        return event.interaction.command.rootName == "rlhf-export"
    }

    override suspend fun handle(
        event: ChatInputCommandInteractionCreateEvent,
        permissionsContext: MemberPermissionContext
    ) {
        val interaction = event.interaction
        logger.info { "RLHF export command received from user ${permissionsContext.userId}" }

        // Defer the response to allow time for processing
        val response = interaction.deferEphemeralResponse()

        try {
            // Get annotated scam logs as JSONL
            val jsonlLines = scamLogRepository.getAnnotatedScamLogsAsJsonl(permissionsContext.guildId)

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

            logger.info { "RLHF export completed for guild ${permissionsContext.guildId} with ${jsonlLines.size} entries" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to export RLHF dataset for guild ${permissionsContext.guildId}" }
            response.respond {
                content = "Failed to export RLHF dataset: ${e.message}"
            }
        }
    }

    override suspend fun hasPermission(permissions: MemberPermissionContext): Boolean {
        return permissions.isAdmin()
    }
}