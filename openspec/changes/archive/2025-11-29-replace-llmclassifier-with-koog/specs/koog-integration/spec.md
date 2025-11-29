# Koog Integration Specification

## Purpose
Replace the current custom HTTP-based LLMClassifier implementation with Koog library's AIAgent interface to improve reliability, reduce complexity, and enable advanced AI capabilities while maintaining full compatibility with existing components.

## ADDED Requirements

### Requirement: Koog Integration for OpenRouter LLM Classification
The project SHALL replace the current custom HTTP-based LLMClassifier with Koog library's AIAgent interface to improve reliability, reduce complexity, and enable advanced AI capabilities while maintaining full compatibility with existing components.

#### Scenario: Build configuration and dependency management
- **WHEN** Koog Ktor plugin dependency is added to build.gradle.kts
- **THEN** build SHALL succeed without version conflicts
- **AND** Koog version SHALL be compatible with Kotlin 2.2.20+ and Ktor 3.3.2+
- **AND** existing dependencies (Kord, Jackson) SHALL remain compatible
- **AND** Gradle SHALL resolve all dependencies successfully

#### Scenario: Application configuration with Koog
- **WHEN** application starts with Koog plugin installed
- **THEN** OpenRouter provider SHALL be configured via application.yaml using Koog format
- **AND** API key SHALL be read from OPENROUTER_API_KEY environment variable
- **AND** base URL SHALL be configurable via koog.openrouter.baseUrl
- **AND** configuration SHALL match Koog's expected structure
- **AND** missing or invalid configuration SHALL result in clear error messages

#### Scenario: Model selection and fallback behavior
- **WHEN** primary model (Mistral-Nemo) is unavailable in Koog's OpenRouterModels
- **THEN** system SHALL fall back to Claude-3-Sonnet or GPT-4o
- **AND** fallback behavior SHALL be logged for monitoring
- **AND** classification accuracy SHALL remain consistent across models
- **AND** model selection SHALL be configurable via application settings

### Requirement: AIAgent-Based Classification Implementation
The project SHALL implement a new KoogLLMClassifier using Koog's AIAgent interface while preserving the existing MessageClassification API and behavior.

#### Scenario: Message classification with preserved interface
- **WHEN** DiscordBot calls classifyMessage method with a Discord message
- **THEN** KoogLLMClassifier SHALL return MessageClassification with ScamVerdict
- **AND** method signature SHALL remain identical for backward compatibility
- **AND** system prompt SHALL match README.md specification exactly
- **AND** response latency SHALL be measured and reported in milliseconds
- **AND** raw response SHALL be captured for JSONL logging
- **AND** model name SHALL be accurately reported

#### Scenario: Verdict parsing and validation
- **WHEN** Koog AIAgent returns classification response
- **THEN** response SHALL be parsed to ScamVerdict enum (SCAM/SAFE/UNSURE)
- **AND** unexpected responses SHALL default to UNSURE for safety
- **AND** parsing SHALL be case-insensitive with whitespace trimming
- **AND** single-word response format SHALL be enforced

#### Scenario: Error handling and reliability
- **WHEN** OpenRouter API calls fail due to network issues or rate limits
- **THEN** Koog SHALL automatically retry with exponential backoff
- **AND** transient failures SHALL not result in classification errors
- **AND** persistent failures SHALL trigger model fallbacks
- **AND** all errors SHALL be logged with appropriate detail
- **AND** classification failures SHALL not crash Discord bot

### Requirement: Component Integration and Compatibility
The new Koog-based implementation SHALL maintain full compatibility with existing DiscordBot, JsonlLogger, ShadowCopyManager, and VerificationManager components.

#### Scenario: DiscordBot integration
- **WHEN** DiscordBot processes MessageCreateEvent
- **THEN** no changes SHALL be required in DiscordBot code
- **AND** classifyMessage method SHALL work identically
- **AND** MessageClassification return type SHALL be preserved
- **AND** all existing functionality SHALL remain intact

#### Scenario: JsonlLogger compatibility
- **WHEN** JsonlLogger logs classification results
- **THEN** all MessageClassification fields SHALL be populated correctly
- **AND** latency measurements SHALL be preserved for dataset generation
- **AND** model name and raw response SHALL be available for RLHF dataset
- **AND** logging format SHALL remain unchanged

#### Scenario: ShadowCopyManager and VerificationManager compatibility
- **WHEN** shadow copies and human verification are processed
- **THEN** these components SHALL work unchanged with new classifier
- **AND** MessageClassification data SHALL be properly formatted
- **AND** no integration issues SHALL arise from the migration