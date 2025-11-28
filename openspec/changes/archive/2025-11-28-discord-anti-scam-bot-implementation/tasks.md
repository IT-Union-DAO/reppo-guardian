## 1. Project Setup and Dependencies
- [x] 1.1 Update build.gradle.kts with required dependencies (Kord, Koog, Ktor, Jackson)
- [x] 1.2 Configure application.yaml with Discord bot settings and OpenRouter API
- [x] 1.3 Set up package structure following su.dunkan convention
- [x] 1.4 Create data models for ScamVerdict, SpamLogEntry, ShadowCopy

## 2. Discord Bot Implementation (Kotlin Developer)
- [x] 2.1 Implement Discord bot connection using Kord library
- [x] 2.2 Create MessageCreateEvent handler
- [x] 2.3 Implement basic bot startup and shutdown logic
- [x] 2.4 Add error handling for Discord API failures

## 3. LLM Classification System (Kotlin Developer)
- [x] 3.1 Implement LLM classifier using Koog library
- [x] 3.2 Configure MistralAI/Mistral-Nemo via OpenRouter
- [x] 3.3 Create classification function with required prompt
- [x] 3.4 Add error handling for LLM API failures
- [x] 3.5 Implement latency measurement and logging

## 4. Decision Layer and Actions (Kotlin Developer)
- [x] 4.1 Implement decision logic for SCAM/SAFE/UNSURE verdicts
- [x] 4.2 Create message deletion functionality
- [x] 4.3 Implement shadow delete (public removal + private copy)
- [x] 4.4 Add action logging with timestamps

## 5. Shadow Copy System (Kotlin Developer)
- [x] 5.1 Implement shadow copy creation for SCAM/UNSURE messages
- [x] 5.2 Create shadow copy channel management
- [x] 5.3 Implement shadow copy formatting (YAML structure)
- [x] 5.4 Add privacy controls (moderator-only access)

## 6. Human Verification Workflow (Kotlin Developer)
- [x] 6.1 Implement /verify slash command
- [x] 6.2 Add moderator permission checking
- [x] 6.3 Create cryptographic identity verification
- [x] 6.4 Implement human verdict updates to log entries
- [x] 6.5 Add moderator Discord ID and public key storage

## 7. JSONL Logging System (Kotlin Developer)
- [x] 7.1 Implement JSONL file writing with SpamLogEntry schema
- [x] 7.2 Add non-blocking logging operations
- [x] 7.3 Implement daily file rotation (logs-YYYY-MM-DD.jsonl)
- [x] 7.4 Add SHA256 user hashing (no raw IDs)
- [x] 7.5 Implement error handling for logging failures

## 8. CI/CD Pipeline Setup (DevOps Agent)
- [x] 8.1 Reference tg-admin bot for CI/CD patterns
- [x] 8.2 Set up GitHub Actions or similar CI/CD
- [x] 8.3 Configure build and test pipeline
- [x] 8.4 Set up deployment configuration
- [x] 8.5 Configure environment variables and secrets management

## 9. Configuration and Deployment (DevOps Agent)
- [x] 9.1 Create Docker configuration for bot deployment
- [x] 9.2 Set up environment-specific configurations
- [x] 9.3 Configure OpenRouter API key management
- [x] 9.4 Set up Discord bot token secure storage
- [x] 9.5 Create deployment documentation

## 10. Integration and Validation
- [x] 10.1 Test end-to-end message flow
- [x] 10.2 Validate LLM classification with Mistral-Nemo
- [x] 10.3 Test shadow copy creation and privacy
- [x] 10.4 Verify human verification workflow
- [x] 10.5 Validate JSONL logging format and schema
- [x] 10.6 Test CI/CD pipeline deployment

## 11. Documentation and Finalization
- [x] 11.1 Update README.md with implementation details
- [x] 11.2 Document configuration requirements
- [x] 11.3 Create deployment guide
- [x] 11.4 Document API usage and limits
- [x] 11.5 Final code review and optimization