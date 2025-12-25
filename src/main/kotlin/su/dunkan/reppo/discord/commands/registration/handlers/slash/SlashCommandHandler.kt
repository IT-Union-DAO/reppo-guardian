package su.dunkan.reppo.discord.commands.registration.handlers.slash

import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import su.dunkan.reppo.discord.commands.registration.handlers.CommandHandler

/**
 * SlashCommandHandler defines the contract for processing Discord slash commands.
 *
 * This interface implements the Chain of Responsibility pattern, allowing multiple
 * handlers to be chained together. Each handler decides whether to process the command
 * or pass it to the next handler in the chain.
 *
 * All handlers MUST be non-blocking and support asynchronous processing via coroutines.
 */
interface SlashCommandHandler : CommandHandler<ChatInputCommandInteractionCreateEvent>