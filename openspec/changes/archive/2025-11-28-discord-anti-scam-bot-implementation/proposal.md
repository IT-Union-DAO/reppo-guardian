## Why
Implement the complete Discord anti-scam bot as specified in README.md to provide a functional system that can intercept, classify, and handle Discord messages with LLM-based scam detection, shadow copy creation, and human moderation workflows.

## What Changes
- Implement Discord bot using Kotlin + Kord + Ktor architecture
- Add LLM classification system with MistralAI/Mistral-Nemo via OpenRouter
- Create shadow copy system for SCAM/UNSURE messages
- Implement human verification workflow with /verify command
- Add JSONL logging system for RLHF dataset generation
- Set up CI/CD pipeline using tg-admin bot reference
- Configure MistralAI/Mistral-Nemo as LLM provider

## Impact
- Affected specs: Will create new capabilities for Discord bot, LLM classification, shadow copy, verification, logging
- Affected code: All source files, configuration, build files
- Creates complete functional Discord anti-scam bot
- Implements all core requirements from README.md specification
- Delegates tasks: Kotlin developer for code, DevOps agent for CI/CD