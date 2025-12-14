# Proposal: Add Discord Event Handler with Kord & Koin

## Why

The Reppo Guardian bot needs a Discord event processing system to handle user interactions. Currently, there's no mechanism to listen for and respond to Discord events (e.g., slash commands). This proposal establishes a scalable, pattern-based foundation for Discord event handling using:

- **Kord**: The official Kotlin Discord API wrapper for event integration
- **Koin**: Dependency injection for clean component management
- **Chain of Responsibility Pattern**: Extensible slash command processor pipeline

This foundation enables the bot to respond to user interactions and sets up infrastructure for future command implementations.

## What Changes

- **NEW**: Add `Discord Event Processor` as a `@Single` Koin component that manages Kord client lifecycle and event listeners
- **NEW**: Add `Slash Command Handler` chain implementing the chain of responsibility pattern for command processing
- **NEW**: Implement `/help` command returning "Hello World" as the first handler in the chain
- **NEW**: Create `discord-event-handler` capability spec covering event processing requirements
- **MODIFIED**: Update `Application.kt` to initialize Discord event processor at startup
- **Breaking**: None (backward compatible addition)

## Impact

- **Affected specs**: New capability `discord-event-handler`
- **Affected code**: 
  - `src/main/kotlin/su/dunkan/reppo/Application.kt` (initialization)
  - New modules: Discord event handler, command chain, help command
  - `build.gradle.kts` (no changes needed; Kord already included)
- **Dependencies**: Kord, Koin (both already in dependencies)
- **Testing**: Integration tests for event listener and command handling

## Scope

This change focuses on:
1. Establishing the event processor infrastructure
2. Implementing a reusable command handler chain
3. Creating the first command handler as proof of concept

Future changes will add:
- Additional commands (scam detection, settings management, etc.)
- Message event handling
- Error handling and logging
