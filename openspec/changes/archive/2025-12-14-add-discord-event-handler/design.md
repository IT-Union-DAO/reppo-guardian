# Design Document: Discord Event Handler with Kord & Koin

## Context

Reppo Guardian needs a robust Discord event processing system to:
- Listen for Discord events (slash commands, messages, reactions)
- Route events to appropriate handlers
- Manage bot lifecycle (startup, shutdown, reconnection)
- Scale to support multiple command types without code duplication

The team uses:
- **Kord**: Kotlin Discord API wrapper with coroutine-first design
- **Koin**: Lightweight Kotlin dependency injection framework
- **Ktor**: HTTP server and structured concurrency

## Goals

**Goals:**
1. Establish a scalable event handling foundation using industry patterns
2. Enable extensible slash command processing without modifying existing code
3. Integrate cleanly with Koin's dependency injection and component lifecycle
4. Demonstrate proof of concept with `/help` command
5. Support asynchronous/non-blocking event processing

**Non-Goals:**
- Message content moderation (future work)
- LLM classification integration (separate change)
- Admin command authorization (future enhancement)
- Rate limiting or caching (optimize later if needed)

## Decisions

### Decision 1: Chain of Responsibility for Slash Commands

**What:** Implement slash command handling using the chain of responsibility pattern.

**Why:**
- Decouples command logic from routing
- Enables adding new commands without modifying existing handlers
- Natural fit for "try this handler, if not match, try next" semantics
- Common pattern in bot frameworks (Discord.py, discord.js)

**Alternatives Considered:**
1. **Single dispatcher with if-else**: Simple but brittle; adding commands requires modifying core logic
2. **Factory pattern with command registry**: More complex than needed; overkill for initial set
3. **Event-driven pub-sub**: Powerful but adds complexity; start simple

**Decision:** Chain of Responsibility is a good balance of simplicity and extensibility.

---

### Decision 2: @Single Koin Scope for Event Processor

**What:** Use Koin's `@Single` annotation for the Discord event processor (singleton lifecycle).

**Why:**
- Kord client is expensive to instantiate; reuse one instance
- Event listeners are stateful; should maintain single lifecycle
- Matches existing Koin patterns in the project
- Natural fit for "one bot per application instance"

**Alternatives Considered:**
1. **@Factory**: Creates new instance each time; wasteful for stateful Kord client
2. **Manual lifecycle in Application.kt**: Less type-safe; harder to test
3. **Lazy singleton**: Not needed; startup cost is acceptable

**Decision:** `@Single` is the right scope; leverages Koin's strengths.

---

### Decision 3: Suspend Functions for Asynchronous Command Handling

**What:** Use Kotlin suspend functions (coroutines) for all command handlers.

**Why:**
- Kord is coroutine-first; all Discord operations are suspending
- Non-blocking; prevents event listener threads from stalling
- Standard in Kotlin ecosystem; familiar to team
- Ktor already uses coroutines; consistent with project patterns

**Alternatives Considered:**
1. **Callbacks/futures**: Harder to reason about; error handling is fragile
2. **Thread pools**: Blocking is wasteful; Coroutines are better
3. **Reactive streams (Flow)**: More powerful than needed initially

**Decision:** Suspend functions provide the right balance of power and simplicity.

---

### Decision 4: Configuration from application.yaml

**What:** Read Discord bot token from `application.yaml` using Ktor's configuration system.

**Why:**
- Project already uses YAML configuration for Ktor
- Secrets should not be hardcoded
- Consistent with existing Application.kt pattern
- Environment variables can override YAML in deployment

**Alternatives Considered:**
1. **Environment variables only**: Works but less flexible for local development
2. **Hardcoded token**: Security risk and not portable
3. **File-based secrets**: More complex; YAML is sufficient for this phase

**Decision:** Leverage existing YAML configuration; add environment override if needed later.

---

### Decision 5: Koin Component Scanning

**What:** Use Koin's component scanning (`@ComponentScan`) to auto-register handlers.

**Why:**
- Reduces boilerplate; handlers are discovered automatically
- Follows existing pattern in `Application.kt`
- KSP (Kotlin Symbol Processing) enables compile-time safety
- Future handlers can be added by simply defining them with `@Single` or `@Factory`

**Alternatives Considered:**
1. **Manual registration in AppModule**: Explicit but verbose; scales poorly
2. **Service loader (SPI)**: More complex; not needed at this scale
3. **Runtime reflection**: Slower and less type-safe than KSP

**Decision:** Component scanning with KSP is ideal; scalable and maintainable.

---

## Architecture Overview

```
Application.kt
    ↓ initializes via Koin
    ↓
DiscordEventProcessor (@Single)
    ↓ creates & starts
    ↓
Kord Client
    ↓ registers listener
    ↓
SlashCommandEvent Listener
    ↓ forwards to
    ↓
SlashCommandChain
    ├→ HelpCommandHandler
    ├→ [Future: SettingsCommandHandler]
    ├→ [Future: ReportCommandHandler]
    └→ Unknown Command Handler (fallback)
```

### Component Responsibilities

1. **DiscordEventProcessor**
   - Initializes Kord client with token from config
   - Registers slash command event listener
   - Manages lifecycle (startup/shutdown)
   - Single source of Discord connectivity

2. **SlashCommandChain**
   - Routes incoming slash commands to handlers
   - Maintains ordered list of handlers
   - Implements fallback for unhandled commands
   - Non-blocking chain invocation

3. **SlashCommandHandler (interface)**
   - Defines contract for command handlers
   - `canHandle(event): Boolean` - determines if handler processes this command
   - `handle(event): Unit` - processes command asynchronously
   - Each implementation is responsible for one command

4. **HelpCommandHandler**
   - Recognizes `/help` command
   - Responds with "Hello World"
   - Proof of concept for extensibility

## Data Flow

```
User executes /help in Discord
    ↓
Kord receives SlashCommandEvent
    ↓
SlashCommandEvent Listener invoked
    ↓
Event passed to SlashCommandChain
    ↓
Chain iterates handlers:
  - HelpCommandHandler.canHandle(event) → true
  ↓
HelpCommandHandler.handle(event)
    ↓ (async via coroutine)
    ↓
Send response to Discord API
    ↓
User sees "Hello World" in chat
```

## Error Handling Strategy

**Processor Initialization:**
- If bot token missing: Log error and fail fast at startup
- If Discord connection fails: Retry with exponential backoff (implement later if needed)
- If event listener registration fails: Log error and shutdown gracefully

**Command Handling:**
- If no handler matches command: Send "Unknown command" response
- If handler throws exception: Log error and send generic error response
- If Discord API call fails: Log error and inform user (implement retry logic later if needed)

## Testing Strategy

1. **Unit Tests**
   - Handler chain routing logic
   - Help command response generation
   - Command filtering (canHandle)

2. **Integration Tests**
   - Koin configuration and component initialization
   - Discord processor startup with valid token
   - Full command flow: event → chain → response

3. **Manual Testing**
   - Start bot with Discord token
   - Execute `/help` in Discord server
   - Verify response appears in chat
   - Verify logs show proper initialization

## Migration & Rollback

**Deployment:**
- This is a new capability; no existing code to migrate
- Requires valid Discord bot token in configuration
- Backward compatible (no breaking changes to existing APIs)

**Rollback:**
- If Discord event processing is unstable, disable by removing token from config
- Processor will fail gracefully and not initialize
- Application continues with other functionality (e.g., HTTP endpoints if any)

## Future Extensions

This design anticipates:
1. **New command handlers**: Add classes implementing `SlashCommandHandler`, register with Koin
2. **Message event handling**: Create separate `MessageEventListener`, same pattern
3. **Error recovery**: Add retry logic to Discord API calls
4. **Metrics/monitoring**: Track command execution times and error rates
5. **Authorization**: Add permission checks in handler chain

## Open Questions

None at this stage. Design is straightforward and uses established patterns.

## Risks & Mitigations

| Risk | Mitigation |
|------|-----------|
| Kord client initialization slow | Non-blocking startup; initialize in background if needed later |
| Handler chain performance | Handler order optimization; profile if becomes bottleneck |
| Discord API rate limits | Start simple; add queue/backoff if needed after monitoring |
| Token leakage | Never log token; use environment variables in production |
