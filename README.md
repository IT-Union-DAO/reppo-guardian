# Discord Anti-Scam LLM Agent

For local testing of GitHub Actions workflows, see [Local Testing with Act](docs/local-testing-with-act.md).

## Technical Specification
---

# 1. Purpose

The system is a Discord bot built with **Kotlin + Kord + Ktor**.  
Its goals are:

1. Intercept messages in Discord servers.
2. Classify each message using an LLM (SCAM / SAFE / UNSURE).
3. Remove dangerous messages from public view.
4. Post Shadow Copies for human moderators.
5. Allow moderators to verify messages and attach cryptographic identities.
6. Generate a high-quality JSONL RLHF dataset for future model training.
7. Allow dataset publishing to Reppo Network.

This document defines all mandatory behavior, data structures, workflows, and architectural rules.

This is the single source of truth for all agents.

## Available Commands

### Public Commands
- **`/help`** - Show welcome message, available commands, and current settings
  - Displays configured AI model (default: `gpt-4o-mini`)
  - Shows masked API key with first 3 characters visible
  - Available to all users

### Admin Commands (Administrator permission required)
- **`/settings moderator-set <@user> [publicKey]`** - Assign a Discord user as moderator
- **`/settings openrouter-key-set <key>`** - Configure OpenRouter API key for LLM classification
- **`/settings shadow-channel-set <channelId>`** - Configure shadow copy channel for removed messages
- **`/settings llm-model-set <model>`** - Configure LLM model for message evaluation

### Bot Status and Activation
- **Status Display**: The `/help` command now shows bot activation status
- **Active Status**: Bot is active when both OpenRouter API key and shadow channel are configured
- **Activation Instructions**: Admin instructions are shown when bot is inactive

Note: Admin commands are hidden from autocomplete for non-admin users.


# 2. High-Level Architecture

Discord Gateway (Kord)
│
MessageCreateEvent
▼
LLM Classifier (Ktor)
│ verdict
▼
Decision Layer
DELETE / IGNORE / SHADOW_DELETE
│
▼
Shadow Copy Channel & Logs
│
Moderator Verification (/verify)
│
Updated Dataset (RLHF)


# 3. Functional Requirements

## 3.1 Event Handling

The bot MUST handle:
- `MessageCreateEvent`

Future extensions allowed:
- `MessageUpdateEvent`
- Slash-command interactions

# 4. Message Classification

## 4.1 Classification Function

```kotlin
fun classify(message: String): ScamVerdict
```
Where:

```kotlin
enum class ScamVerdict {
SCAM, SAFE, UNSURE
}
```

## 4.2 Required LLM Prompt

```txt
You are a Discord scam detection AI assistant.
Your task is to analyze Discord messages and determine if they are scam/spam.

Respond with ONLY ONE WORD:
- SCAM: If message is clearly scam, spam, phishing, or malicious
- SAFE: If message is legitimate and safe
- UNSURE: If you cannot determine with confidence

Consider these scam indicators:
- Suspicious links or shortened URLs
- Fake giveaway announcements
- Impersonation attempts
- Urgent requests for personal information
- "Too good to be true" offers
- Messages asking to DM for prizes/money

Respond with exactly one word: SCAM, SAFE, or UNSURE.
```
Model MUST return one of as a STRUCTURED OUTPUT:
```txt
SCAM
SAFE
UNSURE
```


# 5. Decision Layer
LLM Verdict	Required Action
SAFE	Do nothing + log
SCAM	SHADOW DELETE + log
UNSURE	SHADOW DELETE + log
Where SHADOW DELETE = delete from public view and create a Shadow Copy.

# 6. Shadow Copy System

## 6.1 When to create Shadow Copy

Shadow Copy MUST be created for:

* SCAM

* UNSURE

SAFE does not generate shadow copy.

## 6.2 Shadow Delete (Public Removal)

The bot MUST:

1. Immediately delete the message in the public channel.

2. Log the action as:

```
actionTaken = "SHADOW_DELETE"
```

## 6.3 Shadow Copy Creation

```yaml
# [SHADOW COPY]
OriginalUser: @username
OriginalMessageId: <ID>
OriginalChannel: #channel
Text: "<message>"
Attachments: [...]
LLM Verdict: SCAM | UNSURE
Timestamp: <ISO8601>
```

# 8. Human Verification Workflow

Moderators annotate Shadow Copies via:

```cmd
/verify publicKey:<0x...> messageId:<ID> verdict:<SCAM|OK>
```

Where:

SCAM → human agrees message is harmful

OK → human confirms message was safe

# 9. Data Logging

# 9.1 Format

Logs MUST use JSON Lines (.jsonl).

File naming:

dataset/logs-YYYY-MM-DD.jsonl

Each line is a complete JSON object.

## 9.2 Required Schema

```kotlin
@Serializable
data class SpamLogEntry(
    val messageId: String,
    val channelId: String,
    val userHash: String,
    val timestamp: String,
    val text: String,
    val attachments: List<String>,

    val llmPrompt: String,
    val llmRawResponse: String,
    val llmVerdict: String,
    val actionTaken: String,         // DELETE / IGNORE / SHADOW_DELETE
    val actionTimestamp: String,
    val modelName: String,
    val latencyMs: Long,

    // human annotation
    val humanVerdict: String? = null,
    val humanComment: String? = null,

    // cryptographic identity
    val moderatorPublicKey: String? = null,
    val moderatorDiscordId: String? = null,
    val moderationTimestamp: String? = null
)
```

## 9.3 Logging Rules

Logging MUST NOT block message handling.

Logging failure MUST NOT crash the bot.

All timestamps MUST be ISO8601.

userHash MUST be SHA256(discord_user_id)

# 10. Non-Functional Requirements

## 10.1 Stack

Kotlin 2+

Kord for Discord API https://github.com/kordlib/kord/wiki

Koog library for interaction with AI https://github.com/JetBrains/koog

Ktor for HTTP to LLM provider

jackson.serialization for JSON

Coroutines for concurrency


## 10.2 Privacy

NEVER store raw Discord user IDs.

ONLY store SHA256 hashes.

Shadow messages must remain private for users in main channels, they should be available only for moderators.

## 10.3 Security - Encrypted Settings

Sensitive settings (API keys, tokens) are encrypted at rest using AES-256-GCM.

**Setup encryption key:**
```bash
# Generate a secure 256-bit encryption key
openssl rand -base64 32

# Add to .env file
SETTINGS_ENCRYPTION_KEY=<generated-key-here>
```

**Security notes:**
- The encryption key is loaded from the `SETTINGS_ENCRYPTION_KEY` environment variable
- API keys are automatically encrypted when stored and decrypted when retrieved
- Each encrypted value uses a random initialization vector (IV)
- In production, use secrets management (Docker secrets, Kubernetes secrets, etc.)
- Key rotation requires manual re-encryption of existing values

## 10.3 References

* Tg-admin bot as a reference for full end-to-end deployed bot infrastructure https://github.com/IT-Union-DAO/tg-admin (Use this to build CI CD)

* use `docs-mcp-server` for acessing `koog` (AI agent library), `kord-wiki`(Discord API wrapper for Kotlin) docs

* use `web-search` mcp for web navigation

# 12. Acceptance Criteria

The system is complete when:

Bot connects and processes messages.

LLM classification works.

SCAM/UNSURE → removed + shadow copy created.

Moderators verify messages and result of this processing is written to .jsonl.

Logs contain with human and crypto identity.


# 13. AI Agent References and Workflow Guidance

## 13.1 MCP Server Mappings

### Documentation Research
- **docs-mcp-server**: Access Koog, Kord-wiki, and technical documentation
  - Use in implementation plans for technical reference
  - Primary source for AI agent library documentation
- **web-search**: Web navigation and research tasks
  - Additional research beyond documentation
  - Finding examples and best practices

### Infrastructure Reference
- **tg-admin bot**: Reference for deployed bot infrastructure
  - Repository: https://github.com/IT-Union-DAO/tg-admin
  - CI/CD patterns and deployment best practices
  - End-to-end bot infrastructure reference

## 13.2 Workflow Patterns

### Feature Development Workflow
1. **Code Creation**: Implement new functionality
2. **Testing**: Unit tests, integration tests
3. **Documentation**: Update README, specs, API docs
4. **Review**: Code review and validation

### Bug Fixing Workflow
1. **Investigation**: Research issue and root cause
2. **Fix**: Implement solution
3. **Validation**: Test fix and regression testing
4. **Documentation**: Update affected documentation

### Documentation Updates Workflow
1. **Research**: Use docs-mcp-server and web-search
2. **Writing**: Create or update documentation
3. **Review**: Validate accuracy and completeness
4. **Publication**: Commit and share updates

### Infrastructure Changes Workflow
1. **Planning**: Design infrastructure changes
2. **Implementation**: Apply changes using tg-admin patterns
3. **Testing**: Validate infrastructure changes
4. **Deployment**: Deploy with proper CI/CD

## 13.3 Tool Selection Matrix

| Development Task | Recommended Tools | MCP Servers | Use Cases |
|------------------|-------------------|-------------|-----------|
| Code Creation | Kotlin IDE, Ktor, Kord | docs-mcp-server (for API docs) | Feature implementation, bug fixes |
| Documentation | Markdown editors, docs-mcp-server | docs-mcp-server, web-search | README updates, spec creation |
| Testing | Kotlin Test, JUnit, Ktor Test Host | None | Unit tests, integration tests |
| Infrastructure | Docker, CI/CD tools | tg-admin reference | Deployment, CI/CD setup |
| Research | docs-mcp-server, web-search | docs-mcp-server, web-search | Technical research, best practices |

## 13.4 Implementation Plan Requirements

Each implementation plan MUST:
- Reference docs-mcp-server for technical documentation
- Specify which documentation sources will be consulted
- Include web-search MCP for additional research requirements
- Follow established workflow patterns
- Use tg-admin bot as reference for infrastructure changes

# 14. Multi-Agent Constraints (for agent.amd)

This specification is the single source of truth.

All code MUST follow this architecture.

Agents MUST NOT modify field names or formats.

Kotlin + Kord + koog + Ktor MUST be used.

`docs-mcp-server` MUST be used to create implementation plans.

Logs MUST preserve schema exactly.

Shadow Delete is mandatory.

# 15. Deployment

## Prerequisites
- Docker and Docker Compose
- Discord bot token
- OpenRouter API key
- 32-byte base64-encoded encryption key

## Quick Start
```bash
# Copy environment file
cp .env.example .env
# Edit .env with your values

# Build and start
docker-compose up -d
```

## Deployment Options
1. **Docker Compose** - Traditional container deployment
2. **Dokploy** - Modern deployment platform for Docker applications
3. **Manual** - Direct JAR execution with environment variables

See `DEPLOYMENT.md` and `docs/dokploy-deployment.md` for detailed instructions.

## Environment Variables
- `DISCORD_BOT_TOKEN` - Discord bot authentication token
- `OPENROUTER_API_KEY` - OpenRouter API key for LLM access
- `SETTINGS_ENCRYPTION_KEY` - 32-byte base64 key for settings encryption
- `SHADOW_COPY_CHANNEL_ID` - Default shadow copy channel (optional)
- `OPENROUTER_BASE_URL` - OpenRouter API base URL (default: https://openrouter.ai/api/v1)
- `DATASET_PATH` - Path to dataset storage directory (default: dataset)

## Monitoring and Maintenance

### Health Checks
- HTTP endpoint: `http://localhost:8080/health`
- Readiness probe: `http://localhost:8080/ready`
- Docker health check configured in Dockerfile

### Logs
- Application logs: `docker-compose logs -f`
- Dataset logs: `dataset/logs-YYYY-MM-DD.jsonl`
- Database: SQLite files in `data/` directory

### Updates
- CI/CD pipeline handles automatic builds and deployments
- Manual updates: Pull latest code and restart containers
- Database migrations handled automatically on startup