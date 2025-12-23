package su.dunkan.reppo.discord.command

import dev.kord.common.entity.ApplicationCommandType
import dev.kord.common.entity.Permission
import dev.kord.common.entity.Permissions
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.rest.builder.interaction.string
import dev.kord.rest.builder.interaction.subCommand
import dev.kord.rest.builder.interaction.user
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single

private val logger = KotlinLogging.logger { }

/**
 * CommandRegistrar manages automatic registration of Discord slash commands via Kord API.
 *
 * Usage:
 *   registrar.registerCommands(kord, guildId)
 */
@Single
class CommandRegistrar {

    /**
     * Registers all slash commands for a specific guild.
     *
     * This method uses Kord's createGuildChatInputCommand API to register command definitions.
     * Commands are registered guild-scoped (not globally) for faster development feedback.
     *
     * @param kord The Kord Discord client instance
     * @param guildId The Discord guild ID where commands should be registered
     */
    suspend fun registerCommands(kord: Kord, guildId: Snowflake) {
        logger.info { "Starting command registration for guild: $guildId" }

        // Register /help command
        registerHelpCommand(kord, guildId)
        // Register /settings command with subcommands
        registerSettingsCommand(kord, guildId)
        // Register /rlhf-export command
        registerRlhfExportCommand(kord, guildId)
        // Register /log-export command
        registerLogExportCommand(kord, guildId)
        // Register message commands
        registerMessageCommands(kord, guildId)

        logger.info { "Successfully registered all commands for guild: $guildId" }
    }

    /**
     * Registers the /help command for a guild.
     *
     * Command: /help
     * Description: Shows help and available commands
     * Parameters: None
     *
     * @param kord The Kord Discord client
     * @param guildId The target guild ID
     */
    private suspend fun registerHelpCommand(kord: Kord, guildId: Snowflake) {
        logger.debug { "Registering /help command for guild: $guildId" }

        kord.createGuildChatInputCommand(
            guildId = guildId,
            name = "help",
            description = "Show help and available commands"
        )

        logger.info { "Registered /help command for guild: $guildId" }
    }

    /**
     * Registers the /settings command with subcommands for a guild.
     *
     * Command: /settings
     * Description: Configure bot settings (Admin only)
     *
     * Subcommands:
     * - /settings moderator-set <@user> [publicKey] - Assign moderator for the guild
     * - /settings openrouter-key-set <key> - Configure OpenRouter API key
     *
     * **Permission Requirements:**
     * - Requires Administrator permission
     * - Command is hidden from non-admin users in autocomplete
     *
     * @param kord The Kord Discord client
     * @param guildId The target guild ID
     */
    private suspend fun registerSettingsCommand(kord: Kord, guildId: Snowflake) {
        logger.debug { "Registering /settings command with admin permissions for guild: $guildId" }

        kord.createGuildChatInputCommand(
            guildId = guildId,
            name = "settings",
            description = "Configure bot settings (Admin only)"
        ) {
            // Restrict to administrators only - hides from autocomplete for non-admins
            defaultMemberPermissions = Permissions(Permission.Administrator)
            // Subcommand: /settings moderator-set
            subCommand("moderator-set", "Set a Discord user as moderator") {
                // Required: Discord user mention
                user("user", "Discord user to set as moderator") {
                    required = true
                }
                // Optional: Cryptographic public key for moderator verification
                string("publickey", "Optional cryptographic public key for moderator verification") {
                    required = false
                }
            }

            // Subcommand: /settings openrouter-key-set
            subCommand("openrouter-key-set", "Configure OpenRouter API key for LLM classification") {
                // Required: API key
                string("key", "OpenRouter API key (keep this secret!)") {
                    required = true
                }
            }

            // Subcommand: /settings shadow-channel-set
            subCommand("shadow-channel-set", "Configure shadow copy channel for removed messages") {
                // Required: channel ID
                string("channelid", "Discord channel ID for shadow copies") {
                    required = true
                }
            }
        }

        logger.info { "Registered /settings command with subcommands for guild: $guildId" }
    }

    /**
     * Registers the /rlhf-export command for a guild.
     *
     * Command: /rlhf-export
     * Description: Export annotated scam logs as JSONL for RLHF dataset
     * Parameters: None
     *
     * @param kord The Kord Discord client
     * @param guildId The target guild ID
     */
    private suspend fun registerRlhfExportCommand(kord: Kord, guildId: Snowflake) {
        logger.debug { "Registering /rlhf-export command for guild: $guildId" }

        kord.createGuildChatInputCommand(
            guildId = guildId,
            name = "rlhf-export",
            description = "Export annotated scam logs as JSONL for RLHF dataset"
        ) {
            // Restrict to moderators only - hides from autocomplete for non-moderators
            defaultMemberPermissions = Permissions(Permission.ModerateMembers)
        }

        logger.info { "Registered /rlhf-export command for guild: $guildId" }
    }

    /**
     * Registers the /log-export command for a guild.
     *
     * Command: /log-export
     * Description: Export all scam logs as JSON for analysis
     * Parameters: None
     *
     * @param kord The Kord Discord client
     * @param guildId The target guild ID
     */
    private suspend fun registerLogExportCommand(kord: Kord, guildId: Snowflake) {
        logger.debug { "Registering /log-export command for guild: $guildId" }

        kord.createGuildChatInputCommand(
            guildId = guildId,
            name = "log-export",
            description = "Export all scam logs as JSON for analysis"
        ) {
            // Restrict to moderators only - hides from autocomplete for non-moderators
            defaultMemberPermissions = Permissions(Permission.ModerateMembers)
        }

        logger.info { "Registered /log-export command for guild: $guildId" }
    }

    /**
     * Registers message commands for a guild.
     *
     * Command: "Mark Message"
     * Description: Mark a shadow copied message as SAFE or SCAM
     * Type: Message command (right-click context menu on messages)
     *
     * **Permission Requirements:**
     * - Requires ModerateMembers permission
     * - Command is hidden from users without appropriate permissions
     *
     * @param kord The Kord Discord client
     * @param guildId The target guild ID
     */
    private suspend fun registerMessageCommands(kord: Kord, guildId: Snowflake) {
        logger.debug { "Registering message commands for guild: $guildId" }

        kord.createGuildMessageCommand(
            guildId = guildId,
            name = "Mark Message"
        ) {
            // Restrict to moderators only - hides from autocomplete for non-moderators
            defaultMemberPermissions = Permissions(Permission.ModerateMembers)
        }

        logger.info { "Registered message commands for guild: $guildId" }
    }
}
