# Discord Anti-Scam LLM Agent

## Quick Start

### Prerequisites
- Java 17+ or Docker
- Discord Bot Token
- OpenRouter API Key (or compatible LLM provider)

### Installation

1. **Clone the repository**
```bash
git clone https://github.com/your-org/reppo-guardian.git
cd reppo-guardian
```

2. **Configure environment variables**
```bash
cp .env.example .env
# Edit .env with your configuration
```

3. **Run the application**
```bash
# Using Gradle
./gradlew run

# Or using Docker
docker-compose up -d
```

### Configuration

The bot now uses **SQLite-based configuration** with type-safe settings. See the [Configuration Guide](#configuration-guide) for detailed setup instructions.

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
You are a classifier of Discord spam and scam messages.
Classify the following message as SCAM, SAFE, or UNSURE.

A SCAM message includes:
- DM spam
- suspicious or shady links
- "message me", "DM me"
- giveaway announcements
- impersonation attempts
- voucher or airdrop spam
- wallet-draining bait
- social engineering attempts

Return ONLY one word: SCAM, SAFE, or UNSURE.

Message: <MESSAGE>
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

---

## Configuration Guide

### Overview

Reppo Guardian uses a modern SQLite-based configuration system with:
- **Type-safe configuration classes** for compile-time validation
- **Database persistence** for runtime configuration changes
- **Environment variable overrides** for deployment flexibility
- **Hot reload support** for configuration updates
- **Migration system** for seamless upgrades

### Configuration Structure

The configuration is organized into several sections in `application.yaml`:

#### 1. Discord Bot Configuration
```yaml
discord:
    bot:
        token: "${DISCORD_BOT_TOKEN}"
        shadow_copy_channel_id: "${SHADOW_COPY_CHANNEL_ID}"
        use_koog_classifier: "${USE_KOOG_CLASSIFIER:false}"
        max_message_length: 2000
        command_prefix: "!"
        admin_role_id: "${DISCORD_ADMIN_ROLE_ID:}"
        moderator_role_id: "${DISCORD_MODERATOR_ROLE_ID:}"
```

#### 2. LLM Configuration
```yaml
llm:
    provider: "${LLM_PROVIDER:openrouter}"
    model: "${LLM_MODEL:mistralai/mistral-nemo}"
    api_key: "${OPENROUTER_API_KEY}"
    base_url: "${OPENROUTER_BASE_URL:https://openrouter.ai/api/v1}"
    temperature: "${LLM_TEMPERATURE:0.7}"
    max_tokens: "${LLM_MAX_TOKENS:1000}"
    timeout_ms: "${LLM_TIMEOUT_MS:30000}"
    retry_attempts: "${LLM_RETRY_ATTEMPTS:3}"
    retry_delay_ms: "${LLM_RETRY_DELAY_MS:1000}"
```

#### 3. Database Configuration
```yaml
database:
    jdbc_url: "${DATABASE_URL:jdbc:sqlite:reppo-guardian.db}"
    connection_pool:
        maximum_pool_size: "${DB_MAX_POOL_SIZE:10}"
        minimum_idle: "${DB_MIN_IDLE:2}"
        connection_timeout_ms: "${DB_CONNECTION_TIMEOUT:30000}"
        idle_timeout_ms: "${DB_IDLE_TIMEOUT:600000}"
        max_lifetime_ms: "${DB_MAX_LIFETIME:1800000}"
    sqlite:
        enable_wal_mode: "${DB_ENABLE_WAL:true}"
        enable_foreign_keys: "${DB_ENABLE_FK:true}"
        synchronous_mode: "${DB_SYNC_MODE:NORMAL}"
        cache_size_kb: "${DB_CACHE_SIZE:2000}"
        temp_store: "${DB_TEMP_STORE:MEMORY}"
```

#### 4. Logging Configuration
```yaml
logging:
    dataset_path: "${DATASET_PATH:dataset}"
    log_level: "${LOG_LEVEL:INFO}"
    enable_json_logging: "${ENABLE_JSON_LOGGING:true}"
    max_file_size_mb: "${LOG_MAX_FILE_SIZE:100}"
    max_files: "${LOG_MAX_FILES:10}"
    enable_console_logging: "${LOG_ENABLE_CONSOLE:true}"
    enable_file_logging: "${LOG_ENABLE_FILE:true}"
```

### Environment Variables

Create a `.env` file with the following required variables:

```bash
# Required
DISCORD_BOT_TOKEN=your_discord_bot_token_here
SHADOW_COPY_CHANNEL_ID=your_shadow_copy_channel_id_here
OPENROUTER_API_KEY=your_openrouter_api_key_here

# Optional - Database
DATABASE_URL=jdbc:sqlite:reppo-guardian.db

# Optional - LLM
LLM_PROVIDER=openrouter
LLM_MODEL=mistralai/mistral-nemo
LLM_TEMPERATURE=0.7

# Optional - Logging
DATASET_PATH=dataset
LOG_LEVEL=INFO

# Optional - Features
USE_KOOG_CLASSIFIER=true
DISCORD_ADMIN_ROLE_ID=
DISCORD_MODERATOR_ROLE_ID=
```

### Configuration Management

#### Runtime Configuration Updates

The bot supports runtime configuration updates through the Discord interface:

```bash
# Update LLM model
/config set llm.model "openai/gpt-4"

# Update logging level
/config set logging.log_level "DEBUG"

# View current configuration
/config get llm.model
```

#### Configuration Validation

All configuration values are validated at startup:
- **Type validation**: Ensures values match expected types
- **Range validation**: Checks numeric values are within acceptable ranges
- **Required field validation**: Verifies all required fields are present
- **Dependency validation**: Ensures related configurations are consistent

#### Configuration Encryption

Sensitive configuration values can be encrypted:

```yaml
security:
    enable_encryption: true
    encryption_key: "${SECURITY_ENCRYPTION_KEY}"
```

### Migration from Previous Versions

If you're upgrading from a version that used JSON configuration:

1. **Backup existing configuration**
2. **Run the migration tool** (automatic on first startup)
3. **Verify migration results**
4. **Update environment variables**

See the [Migration Guide](docs/MIGRATION.md) for detailed instructions.

### Advanced Configuration

#### Connection Pooling
The bot uses HikariCP for database connection pooling with configurable parameters for optimal performance.

#### SQLite Optimization
SQLite is configured with WAL mode, foreign key constraints, and optimized cache settings for production workloads.

#### Health Monitoring
Built-in health checks monitor database connectivity, configuration validity, and system resources.

#### Backup System
Automatic configuration backups with configurable retention policies and encryption support.

### Troubleshooting

#### Common Issues

1. **Database Connection Failed**
   - Check `DATABASE_URL` environment variable
   - Verify file permissions for SQLite database
   - Ensure connection pool settings are appropriate

2. **Configuration Validation Errors**
   - Review application.yaml syntax
   - Check environment variable names
   - Verify required fields are present

3. **Migration Failures**
   - Ensure backup directory exists
   - Check file permissions
   - Review migration logs

#### Debug Mode

Enable debug mode for detailed logging:

```bash
APP_DEBUG=true
LOG_LEVEL=DEBUG
LOG_SQL_QUERIES=true
```

For more troubleshooting information, see the [Troubleshooting Guide](docs/TROUBLESHOOTING.md).