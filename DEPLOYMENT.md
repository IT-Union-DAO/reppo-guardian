# Deployment Guide

## Overview

This guide covers deployment of the Discord Anti-Scam Bot using Docker and CI/CD pipeline based on tg-admin bot
patterns. The deployment supports both traditional Docker Compose and modern Dokploy deployment.

## Prerequisites

### Environment Variables

Required environment variables:

```bash
# Discord Configuration
DISCORD_BOT_TOKEN=your_discord_bot_token
SHADOW_COPY_CHANNEL_ID=your_shadow_copy_channel_id

# LLM Configuration  
OPENROUTER_API_KEY=your_openrouter_api_key
OPENROUTER_BASE_URL=https://openrouter.ai/api/v1

# Data Storage
DATASET_PATH=dataset  # Optional, defaults to "dataset"

# Security
SETTINGS_ENCRYPTION_KEY=your_32_byte_base64_key  # Required for settings encryption
```

### Discord Bot Setup

1. Create a Discord application at https://discord.com/developers/applications
2. Create a bot user and get the token
3. Create a private channel for shadow copies (moderator-only)
4. Get the channel ID for shadow copy storage
5. Invite bot to your server with required permissions:
    - Read Messages
    - Send Messages
    - Manage Messages
    - Read Message History

### OpenRouter Setup

1. Create account at https://openrouter.ai/
2. Get API key
3. Ensure MistralAI/Mistral-Nemo model is available

## Local Development

### Using Docker Compose

```bash
# Copy environment file
cp .env.example .env
# Edit .env with your values

# Start the bot
docker-compose up -d

# View logs
docker-compose logs -f
```

### Using Gradle

```bash
# Set environment variables
export DISCORD_BOT_TOKEN=your_token
export SHADOW_COPY_CHANNEL_ID=your_channel_id
export OPENROUTER_API_KEY=your_api_key

# Run the bot
./gradlew run
```

## Production Deployment

### CI/CD Pipeline

The GitHub Actions workflow automatically:

1. Builds the application
2. Creates Docker image with version tags
3. Pushes to Docker registry
4. Deploys to production server or Dokploy

### Manual Deployment

```bash
# Build Docker image
docker build -t reppo-guardian:latest .

# Run with environment file
docker run -d \
  --env-file .env \
  -v $(pwd)/dataset:/app/dataset \
  -v $(pwd)/data:/app/data \
  --name reppo-guardian \
  reppo-guardian:latest
```

## Dokploy Deployment

### Prerequisites

1. Dokploy server setup
2. Docker registry access
3. Environment variables configured in Dokploy

### Deployment Steps

1. Configure environment variables in Dokploy UI
2. Deploy using the provided Dokploy configuration (`deploy/dokploy.yml`)
3. Dokploy will automatically pull the latest Docker image and start the service

### Volume Management

Dokploy automatically manages volume mounting for:
- SQLite database persistence (`/app/data`)
- Dataset storage (`/app/dataset`)

## Configuration

### Application Configuration

Edit `src/main/resources/application.yaml` for custom settings:

```yaml
discord:
  token: "${DISCORD_BOT_TOKEN}"
  shadow_copy_channel_id: "${SHADOW_COPY_CHANNEL_ID}"

llm:
  provider: "openrouter"
  model: "mistralai/mistral-nemo"
  api_key: "${OPENROUTER_API_KEY}"
  base_url: "${OPENROUTER_BASE_URL}"

logging:
  dataset_path: "${DATASET_PATH}"
  log_level: "INFO"
```

## Monitoring

### Health Checks

- HTTP endpoint: `http://localhost:8080/health`
- Docker health check runs every 30 seconds
- Container restarts on health check failure

### Logs

- Application logs: `docker-compose logs` or Dokploy log viewer
- Dataset logs: `dataset/logs-YYYY-MM-DD.jsonl`
- Error logs: Check container logs for exceptions

## Security

### Secrets Management

- Use environment variables for all sensitive data
- Never commit secrets to version control
- Use GitHub Secrets for CI/CD
- Rotate API keys regularly

### Settings Encryption

- Sensitive settings (API keys, tokens) are automatically encrypted at rest using AES-256-GCM
- The encryption key is loaded from the `SETTINGS_ENCRYPTION_KEY` environment variable
- Each encrypted value uses a random initialization vector (IV) for enhanced security
- In production, use secrets management (Docker secrets, Kubernetes secrets, etc.)
- Key rotation requires manual re-encryption of existing values

### Network Security

- Bot runs in Docker container
- Only necessary ports exposed
- Non-root user for execution
- Private shadow copy channels

## Troubleshooting

### Common Issues

1. **Bot doesn't start**
    - Check DISCORD_BOT_TOKEN is set correctly
    - Verify bot has proper permissions
    - Check network connectivity

2. **LLM classification fails**
    - Verify OPENROUTER_API_KEY is valid
    - Check OpenRouter service status
    - Ensure model is available

3. **Shadow copies not created**
    - Verify SHADOW_COPY_CHANNEL_ID is correct
    - Check bot has permission to post in channel
    - Ensure channel is accessible

4. **Dataset not logging**
    - Check DATASET_PATH permissions
    - Verify disk space available
    - Check file system permissions

### Debug Mode

Set log level to DEBUG in application.yaml:

```yaml
logging:
  log_level: "DEBUG"
```

## Maintenance

### Log Rotation

- Daily log file rotation at midnight
- Automatic cleanup of old logs (configure as needed)
- Monitor disk space usage

### Updates

- CI/CD pipeline handles automatic updates
- Manual updates: pull latest code and redeploy
- Backup configuration before updates

## Support

Refer to tg-admin bot repository for additional infrastructure patterns:
https://github.com/IT-Union-DAO/tg-admin