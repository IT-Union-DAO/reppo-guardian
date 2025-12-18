## Purpose
The Message Evaluator capability provides LLM-based scam detection for Discord messages using Koog's AI agent framework with OpenRouter integration. It evaluates message content and returns a verdict (SCAM, SAFE, or UNSURE) to enable automated moderation decisions.

## ADDED Requirements

### Requirement: Koog Client Setup with OpenRouter
The system SHALL configure a Koog AIAgent using the `simpleOpenRouterExecutor` with an API key retrieved from SettingsRepository. The client SHALL use a functional strategy for single LLM evaluation calls.

#### Scenario: Initialize Koog executor with OpenRouter API key
- **WHEN** MessageEvaluator is initialized
- **THEN** it retrieves the OpenRouter API key from SettingsRepository for the guild
- **AND** creates a `simpleOpenRouterExecutor` using the retrieved API key
- **AND** the executor is ready to make LLM calls via OpenRouter

#### Scenario: Create AIAgent with functional strategy
- **WHEN** MessageEvaluator creates the AI agent
- **THEN** it uses `AIAgent<String, String>` with input/output as strings
- **AND** uses `functionalStrategy { }` for single request/response pattern
- **AND** configures the agent with a system prompt for scam detection
- **AND** specifies the LLM model (default: GPT-4o or configured model)

#### Scenario: Missing API key handling
- **WHEN** OpenRouter API key is not configured in SettingsRepository
- **THEN** the executor cannot be created
- **AND** evaluation attempts fail
- **AND** the error propagates to the caller (no try-catch per requirements)

---

### Requirement: System Prompt for Scam Detection
The system SHALL define a structured system prompt that instructs the LLM to analyze Discord messages for scam indicators and respond with a single-word verdict.

#### Scenario: System prompt includes scam detection instructions
- **WHEN** the AI agent is configured with a system prompt
- **THEN** the prompt instructs the LLM to analyze messages for scam/spam
- **AND** specifies to respond with only ONE word: SCAM, SAFE, or UNSURE
- **AND** lists scam indicators: suspicious links, fake giveaways, impersonation, urgent requests, too-good-to-be-true offers
- **AND** emphasizes single-word response format for easy parsing

#### Scenario: System prompt ensures deterministic output format
- **WHEN** the LLM receives the system prompt
- **THEN** it understands to respond with exactly one word
- **AND** avoids explanations or additional text
- **AND** chooses from only three options: SCAM, SAFE, UNSURE

---

### Requirement: Message Evaluation API
The system SHALL provide a `MessageEvaluator` component with an `evaluate()` method that accepts a Discord message and returns a ScamVerdict enum value.

#### Scenario: Evaluate message and return verdict
- **WHEN** `messageEvaluator.evaluate(guildId, messageText)` is called
- **THEN** the evaluator loads the API key for the guild
- **AND** creates or reuses a Koog executor
- **AND** runs the AI agent with the message text as input
- **AND** receives a response from the LLM
- **AND** parses the response to a ScamVerdict enum
- **AND** returns the verdict to the caller

#### Scenario: Parse LLM response to ScamVerdict enum
- **WHEN** the LLM responds with "SCAM"
- **THEN** the evaluator parses it as `ScamVerdict.SCAM`
- **WHEN** the LLM responds with "SAFE"
- **THEN** the evaluator parses it as `ScamVerdict.SAFE`
- **WHEN** the LLM responds with "UNSURE"
- **THEN** the evaluator parses it as `ScamVerdict.UNSURE`

#### Scenario: Handle unexpected LLM responses
- **WHEN** the LLM responds with an unexpected value (not SCAM, SAFE, or UNSURE)
- **THEN** the evaluator defaults to `ScamVerdict.UNSURE`
- **AND** logs a warning with the unexpected response value
- **AND** returns UNSURE as a safe fallback

#### Scenario: Case-insensitive verdict parsing
- **WHEN** the LLM responds with "scam", "Scam", or "SCAM"
- **THEN** all variants are parsed as `ScamVerdict.SCAM`
- **AND** leading/trailing whitespace is trimmed before parsing

---

### Requirement: ScamVerdict Enum Definition
The system SHALL define a `ScamVerdict` enum with three values representing the LLM's classification of a message.

#### Scenario: ScamVerdict enum values
- **WHEN** the ScamVerdict enum is defined
- **THEN** it includes `SCAM` for malicious/scam messages
- **AND** includes `SAFE` for legitimate messages
- **AND** includes `UNSURE` for uncertain classifications

---

### Requirement: MessageEvaluator Koin Integration
The system SHALL register MessageEvaluator as a `@Single` Koin component, injecting SettingsRepository dependency.

#### Scenario: MessageEvaluator singleton registration
- **WHEN** the application starts
- **THEN** MessageEvaluator is instantiated as a `@Single` Koin component
- **AND** SettingsRepository is injected via constructor
- **AND** only one instance exists throughout the application lifetime

#### Scenario: Dependency injection for SettingsRepository
- **WHEN** MessageEvaluator is instantiated
- **THEN** it receives SettingsRepository via constructor injection
- **AND** uses the repository to retrieve OpenRouter API keys per guild

---

### Requirement: Guild-Specific Evaluation Configuration
The system SHALL support per-guild configuration of OpenRouter API keys, allowing different guilds to use different API keys if needed.

#### Scenario: Retrieve API key for specific guild
- **WHEN** evaluating a message from guild ID "12345"
- **THEN** the evaluator calls `settingsRepository.getSetting(guildId="12345", SettingKeys.OPENROUTER_API_KEY)`
- **AND** uses the retrieved API key for that guild's evaluations
- **AND** different guilds can have different API keys

#### Scenario: Shared API key across guilds
- **WHEN** multiple guilds use the same OpenRouter API key
- **THEN** each guild's setting points to the same encrypted key value
- **AND** the evaluator decrypts and uses the key for each guild independently
