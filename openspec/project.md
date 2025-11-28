# Project Context

## Purpose
Reppo Guardian is a Discord anti-scam bot that uses LLM classification to detect and remove scam messages while preserving them as shadow copies for human moderation. The system aims to:
- Intercept and classify Discord messages using LLM
- Remove dangerous messages from public view
- Create shadow copies for moderator review
- Generate high-quality RLHF datasets for model training
- Allow dataset publishing to Reppo Network

## Tech Stack
- **Language**: Kotlin 2.2.20+
- **Framework**: Ktor 3.3.2 (HTTP server)
- **Discord API**: Kord (planned)
- **AI Integration**: Koog library (planned)
- **Serialization**: Jackson with Ktor
- **Build System**: Gradle with Kotlin DSL
- **Logging**: Logback Classic
- **Testing**: Kotlin Test with JUnit

## Project Conventions

### Code Style
- Use Kotlin idiomatic code style
- Follow Kotlin coding conventions (4-space indentation)
- Use meaningful variable and function names
- Prefer immutable data structures
- Use Kotlin serialization for JSON
- Package structure: `su.dunkan`

### Architecture Patterns
- **Event-Driven Architecture**: MessageCreateEvent handling
- **Modular Design**: Separate configuration modules for serialization, routing
- **Coroutine-based**: Asynchronous processing for message handling
- **Plugin-based**: Ktor plugin system for features
- **Configuration-driven**: YAML-based application configuration

### Testing Strategy
- Unit tests for core classification logic
- Integration tests for Discord event handling
- Test coverage for LLM integration
- Performance testing for message processing latency
- Use Ktor test host for HTTP testing

### Git Workflow
- Main branch: `main`
- Feature branches for new functionality
- Commit messages should be descriptive
- Follow conventional commit format
- Regular integration with main branch

## Domain Context
- **Discord Scam Detection**: Focus on DM spam, suspicious links, giveaway announcements, impersonation attempts
- **LLM Classification**: Three verdicts: SCAM, SAFE, UNSURE
- **Shadow Copy System**: Private copies of removed messages for moderator review
- **RLHF Dataset Generation**: Structured JSONL logs for training data
- **Cryptographic Identity**: Moderator verification with public keys

## Important Constraints
- **Privacy**: Never store raw Discord user IDs, only SHA256 hashes
- **Performance**: Message processing must not block Discord event handling
- **Reliability**: Logging failures must not crash the bot
- **Security**: Shadow messages must remain private to moderators only
- **Compliance**: Follow Discord API rate limits and terms of service

## External Dependencies
- **Discord API**: For message events and bot interactions
- **LLM Provider**: For scam classification (provider TBD)
- **Reppo Network**: For dataset publishing
- **Kord Library**: Discord API wrapper for Kotlin
- **Koog Library**: AI agent library for LLM integration
