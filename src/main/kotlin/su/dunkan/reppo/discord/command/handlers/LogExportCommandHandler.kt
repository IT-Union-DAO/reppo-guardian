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
 * LogExportCommandHandler processes the /log-export command.
 *
 * This handler exports all scam logs as a JSON file for analysis or sharing.
 */
@Single
@OptIn(ExperimentalTime::class)
class LogExportCommandHandler(
    private val scamLogRepository: ScamLogRepository,
    private val permissionEvaluator: PermissionEvaluator
) : SlashCommandHandler {
    private val logger = KotlinLogging.logger { }

    override fun canHandle(event: ChatInputCommandInteractionCreateEvent): Boolean {
        return event.interaction.command.rootName == "log-export"
    }

    override suspend fun handle(event: ChatInputCommandInteractionCreateEvent) {
        val interaction = event.interaction
        logger.info { "Log export command received from user ${interaction.user.id}" }

        // Defer the response to allow time for processing
        val response = interaction.deferEphemeralResponse()

        var guildId = event.interaction.data.guildId.value ?: run {
            response.respond {
                content = "This command can only be used in a guild."
            }
            return
        }

        // Validate permissions
        val member = interaction.user.asMember(guildId)
        val permissionContext = permissionEvaluator.evaluatePermissions(member)
        if (!permissionContext.isAdmin() && !permissionContext.isModerator()) {
            response.respond {
                content = "You don't have permission to use this command."
            }
            return
        }


        try {
            // Get all scam logs as JSON
            val jsonObjects = scamLogRepository.getAllScamLogsAsJson(guildId.toString())

            if (jsonObjects.isEmpty()) {
                response.respond {
                    content = "No scam logs found for this guild."
                }
                return
            }

            // Wrap the objects in a JSON array
            val jsonArray = jsonObjects.toString()

            // Create a temporary file with the JSON data
            val tempFile = File.createTempFile("scam-logs", ".json")
            tempFile.writeText(jsonArray)

            // Send the file to the channel
            interaction.channel.createMessage {
                content = "Here is the scam log export for this guild."
                addFile(
                    "scam-logs.json",
                    ChannelProvider(
                        size = tempFile.readBytes().size.toLong()
                    ) {
                        ByteArrayInputStream(tempFile.readBytes()).toByteReadChannel()
                    })
            }

            // Clean up the temporary file
            tempFile.delete()

            response.respond {
                content = "Log export completed successfully! Check the file above."
            }

            logger.info { "Log export completed for guild ${guildId} with ${jsonObjects.size} entries" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to export logs for guild ${guildId}" }
            response.respond {
                content = "Failed to export logs: ${e.message}"
            }
        }
    }
}