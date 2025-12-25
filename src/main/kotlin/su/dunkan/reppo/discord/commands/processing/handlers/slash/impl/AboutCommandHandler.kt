package su.dunkan.reppo.discord.commands.processing.handlers.slash.impl

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.acl.MemberPermissionContext
import su.dunkan.reppo.discord.commands.processing.handlers.slash.SlashCommandHandler

private val logger = KotlinLogging.logger { }

/**
 * AboutCommandHandler processes the `/about` slash command.
 *
 * This handler sends information about the developer as an ephemeral response
 * visible only to the command caller.
 */
@Single
class AboutCommandHandler : SlashCommandHandler {
    /**
     * Recognizes the `/about` command.
     *
     * @param event The slash command event from Discord
     * @return true if the command is `/about`, false otherwise
     */
    override fun canHandle(event: ChatInputCommandInteractionCreateEvent): Boolean {
        return event.interaction.command.rootName == "about-dev"
    }

    /**
     * Handles the `/about` command by sending information about the developer.
     *
     * The response is sent as an ephemeral message (visible only to the caller).
     *
     * @param event The slash command event from Discord
     */
    //todo must be improved to not waste resources for permission evaluation
    override suspend fun handle(
        event: ChatInputCommandInteractionCreateEvent,
        permissionsContext: MemberPermissionContext
    ) {
        // Defer an ephemeral response (visible only to caller, required by Discord within 3 seconds)
        val response = event.interaction.deferEphemeralResponse()

        logger.debug { "Deferred ephemeral response for /about-dev command" }

        // Log about command execution
        logger.info { "About command executed by user: ${event.interaction.user.id}" }

        // Build and send about message with developer information
        response.respond {
            content = """
**About the Developer**

Hi there! I'm Andrei, the creator of Reppo Guardian.

I'm a passionate software developer focused on creating tools that make communities powerful.
Reppo Guardian is one of my projects aimed at protecting Discord communities from scam and spam messages using AI.

ReppoGuardian is built specifically for [Reppo](https://reppo.ai) as a pod

You can find me on:
• GitHub: [DunkanMcLoud](https://github.com/DunkanMcLoud)
• X (Twitter): [@andrei_dunkarev](https://x.com/andrei_dunkarev)
• Telegram: [@applied_philosophy_chat](https://t.me/applied_philosophy_chat)
• Blog: [dunkan.dev](https://dunkan.dev)

Feel free to reach out if you have any questions, suggestions, or just want to chat about the project!

This bot is open source and available on [GitHub](https://github.com/IT-Union-DAO/reppo-guardian).
""".trimIndent()
        }

        logger.debug { "About command response sent" }
    }

    override suspend fun hasPermission(permissions: MemberPermissionContext): Boolean {
        // Anyone can use the /about command
        return true
    }
}