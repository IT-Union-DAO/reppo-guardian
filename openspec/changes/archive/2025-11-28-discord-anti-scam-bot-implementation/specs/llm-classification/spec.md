## ADDED Requirements
### Requirement: LLM Classification System
The system SHALL classify Discord messages using MistralAI/Mistral-Nemo via OpenRouter with SCAM/SAFE/UNSURE verdicts.

#### Scenario: Message classification
- **WHEN** a Discord message is received
- **THEN** the system SHALL format message with required prompt
- **AND** send to Mistral-Nemo via OpenRouter API
- **AND** receive structured response (SCAM/SAFE/UNSURE)
- **AND** measure and log classification latency

#### Scenario: LLM prompt formatting
- **WHEN** preparing classification request
- **THEN** the system SHALL use the exact prompt specified in README.md
- **AND** include scam detection criteria (DM spam, suspicious links, etc.)
- **AND** request single-word response (SCAM/SAFE/UNSURE)

#### Scenario: API configuration
- **WHEN** configuring LLM provider
- **THEN** the system SHALL use MistralAI/Mistral-Nemo model via OpenRouter
- **AND** configure API key securely
- **AND** set appropriate temperature and parameters for classification

#### Scenario: Error handling
- **WHEN** LLM API fails or times out
- **THEN** the system SHALL log error details
- **AND** default to UNSURE verdict for safety
- **AND** implement retry logic with exponential backoff

### Requirement: Koog Library Integration
The system SHALL use Koog library for LLM integration following project stack requirements.

#### Scenario: LLM client initialization
- **WHEN** the application starts
- **THEN** the system SHALL initialize Koog client with OpenRouter configuration
- **AND** configure Mistral-Nemo as default model
- **AND** validate API connectivity

#### Scenario: Classification request execution
- **WHEN** classifying a message
- **THEN** the system SHALL use Koog's structured API calls
- **AND** handle async responses with coroutines
- **AND** parse structured output reliably

#### Scenario: Performance monitoring
- **WHEN** processing classifications
- **THEN** the system SHALL track request latency via Koog
- **AND** monitor API rate limits
- **AND** log performance metrics for optimization