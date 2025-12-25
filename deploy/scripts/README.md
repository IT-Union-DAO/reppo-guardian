# Deployment Scripts

This directory contains scripts to help deploy and manage the Reppo Guardian Discord bot.

## Scripts Overview

### deploy.sh
Main deployment script that pulls the latest Docker image and starts the service.

### manage.sh
Comprehensive management script for starting, stopping, restarting, and monitoring the service.

### generate-key.sh
Script to generate a proper encryption key for sensitive settings.

## Usage

### Deploying the Application

```bash
# Deploy with latest tag
./deploy/scripts/deploy.sh

# Deploy with specific tag
./deploy/scripts/deploy.sh v1.2.3
```

### Managing the Application

```bash
# Check requirements and start service
DISCORD_BOT_TOKEN=xxx OPENROUTER_API_KEY=yyy SETTINGS_ENCRYPTION_KEY=zzz ./deploy/scripts/manage.sh start

# Stop service
./deploy/scripts/manage.sh stop

# Restart service
DISCORD_BOT_TOKEN=xxx OPENROUTER_API_KEY=yyy SETTINGS_ENCRYPTION_KEY=zzz ./deploy/scripts/manage.sh restart

# Check status
./deploy/scripts/manage.sh status

# View logs
./deploy/scripts/manage.sh logs

# Health check
./deploy/scripts/manage.sh health
```

### Generating Encryption Key

```bash
# Generate a new encryption key
./deploy/scripts/generate-key.sh
```

## Environment Variables

The following environment variables are required:

- `DISCORD_BOT_TOKEN` - Discord bot token
- `OPENROUTER_API_KEY` - OpenRouter API key for LLM access
- `SETTINGS_ENCRYPTION_KEY` - 32-byte base64 encryption key for settings

Optional environment variables:

- `SHADOW_COPY_CHANNEL_ID` - Default shadow copy channel ID
- `OPENROUTER_BASE_URL` - OpenRouter base URL (default: https://openrouter.ai/api/v1)
- `DATASET_PATH` - Dataset path (default: /app/dataset)

## Directory Structure

The scripts will automatically create the following directories for data persistence:

- `./data` - SQLite database storage
- `./dataset` - Training data and logs storage

These directories are mounted as volumes in the Docker container to ensure data persistence across container restarts.