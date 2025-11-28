## Context
The project currently has basic Ktor setup but needs complete implementation of Discord anti-scam bot functionality. The README.md provides comprehensive specification for all required features including message handling, LLM classification, shadow copies, human verification, and logging.

## Goals / Non-Goals
- Goals:
  - Implement complete Discord bot with all specified features
  - Set up MistralAI/Mistral-Nemo via OpenRouter for LLM classification
  - Create shadow copy system for moderator review
  - Implement human verification workflow
  - Generate RLHF dataset via JSONL logging
  - Set up CI/CD pipeline using tg-admin reference
- Non-Goals:
  - Create unit tests (explicitly excluded per request)
  - Implement features beyond README.md specification
  - Create additional LLM provider integrations

## Agent Delegation Strategy
- **Kotlin Developer Agent**: Responsible for all Kotlin code implementation
  - Discord bot implementation using Kord
  - LLM integration using Koog library
  - Shadow copy system implementation
  - Human verification workflow
  - JSONL logging system
  - Application configuration and setup

- **DevOps Agent**: Responsible for CI/CD pipeline implementation
  - Reference tg-admin bot for infrastructure patterns
  - Set up build and deployment pipeline
  - Configure environment variables and secrets
  - Container setup and deployment configuration

## Technical Decisions
- Decision: Use MistralAI/Mistral-Nemo via OpenRouter as LLM provider
  - Why: Specified in requirements, good balance of performance and cost
  - Alternatives considered: Other OpenRouter models, self-hosted models

- Decision: Implement event-driven architecture with coroutines
  - Why: Matches project conventions, handles Discord events efficiently
  - Alternatives considered: Thread-based, reactive streams

- Decision: Use Koog library for LLM integration
  - Why: Specified in project stack, simplifies AI integration
  - Alternatives considered: Direct HTTP client, other AI libraries

## Architecture Overview
```
Discord Gateway (Kord)
    ↓
MessageCreateEvent Handler
    ↓
LLM Classifier (Koog + Mistral-Nemo)
    ↓
Decision Layer (SCAM/SAFE/UNSURE)
    ↓
Action Handler (Delete/Ignore/Shadow Delete)
    ↓
Shadow Copy System + JSONL Logger
    ↓
Human Verification (/verify command)
```

## Data Flow
1. Discord message received via Kord
2. Message classified using Mistral-Nemo through Koog
3. Decision made based on classification
4. SCAM/UNSURE → Shadow delete + log
5. SAFE → Log only
6. Shadow copies stored for moderator review
7. Human verification updates log entries
8. All data stored in JSONL format for RLHF

## Privacy and Security
- SHA256 hashing of Discord user IDs
- Private shadow copy channels
- Secure API key management
- Rate limiting compliance
- No raw user data storage

## Performance Considerations
- Asynchronous message processing
- Non-blocking logging operations
- Efficient JSONL file writing
- Coroutine-based concurrency
- Memory-efficient shadow copy storage

## Integration Points
- OpenRouter API for LLM classification
- Discord API via Kord library
- Koog library for AI integration
- JSONL file system for logging
- CI/CD pipeline via tg-admin patterns

## Risks / Trade-offs
- Risk: LLM classification accuracy
  - Mitigation: Use Mistral-Nemo for good performance, monitor accuracy
- Risk: Discord API rate limits
  - Mitigation: Implement proper rate limiting, use coroutines
- Trade-off: No unit tests vs. faster delivery
  - Decision: Skip tests per explicit requirement

## Migration Plan
1. Set up project dependencies and configuration
2. Implement core Discord bot functionality
3. Add LLM classification system
4. Implement shadow copy and logging
5. Add human verification workflow
6. Set up CI/CD pipeline
7. Configure Mistral-Nemo integration
8. Test end-to-end functionality

## Open Questions
- Discord bot token management strategy
- Shadow copy channel configuration
- JSONL file rotation and retention policy
- Error handling for LLM API failures
- Moderator permission system design