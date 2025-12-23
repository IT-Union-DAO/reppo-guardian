package su.dunkan.reppo.discord.command.handlers

import dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent

/**
 * MessageCommandHandler defines the contract for processing Discord message commands.
 *
 * This interface implements the Chain of Responsibility pattern, allowing multiple
 * handlers to be chained together. Each handler decides whether to process the command
 * or pass it to the next handler in the chain.
 *
 * All handlers MUST be non-blocking and support asynchronous processing via coroutines.
 */
interface MessageCommandHandler : CommandHandler<MessageCommandInteractionCreateEvent>