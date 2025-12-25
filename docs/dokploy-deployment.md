# Dokploy Deployment Guide

## Overview

This guide explains how to deploy the Reppo Guardian Discord bot using Dokploy, a modern deployment platform for Docker applications.

## Prerequisites

1. Dokploy server instance
2. Docker registry access (Docker Hub or private registry)
3. Properly configured environment variables

## Dokploy Configuration

### Service Configuration

The `deploy/dokploy.yml` file contains the base configuration for deploying to Dokploy:

```yaml
# Service configuration
service:
  name: reppo-guardian
  description: "Discord Anti-Scam Bot with AI-powered scam detection"

# Docker configuration
docker:
  image: reppo/reppo-guardian
  tag: latest
  
# Environment variables
env:
  - name: DISCORD_BOT_TOKEN
    description: "Discord bot token"
    required: true
    secret: true
    
  - name: SHADOW_COPY_CHANNEL_ID
    description: "Channel ID for shadow copies"
    required: true
    
  - name: OPENROUTER_API_KEY
    description: "OpenRouter API key for LLM access"
    required: true
    secret: true
    
  - name: SETTINGS_ENCRYPTION_KEY
    description: "32-byte base64 encryption key for settings"
    required: true
    secret: true
    
  - name: DATASET_PATH
    description: "Path to dataset directory"
    default: "/app/dataset"
    
  - name: OPENROUTER_BASE_URL
    description: "OpenRouter base URL"
    default: "https://openrouter.ai/api/v1"

# Volume mounts for data persistence
volumes:
  - name: data
    path: /app/data
    description: "Database storage directory"
    
  - name: dataset
    path: /app/dataset
    description: "Dataset storage directory"

# Health check configuration
healthcheck:
  path: /health
  port: 8080
  interval: 30
  timeout: 10
  retries: 3
```

## Deployment Methods

### 1. GitHub Actions Deployment

The project includes a GitHub Actions workflow (`deploy-dokploy.yml`) that can automatically deploy to Dokploy when changes are pushed to the main branch.

To use this method:

1. Configure the following secrets in your GitHub repository:
   - `DOCKER_USERNAME` - Docker registry username
   - `DOCKER_PASSWORD` - Docker registry password
   - `DOCKER_REPO` - Docker repository path (e.g., "username/reppo-guardian")
   - `DOKPLOY_WEBHOOK_URL` - Dokploy webhook URL for deployment (optional)
   - `DOKPLOY_HOST` - Dokploy server hostname (optional)
   - `DOKPLOY_USER` - SSH username for Dokploy server (optional)
   - `DOKPLOY_KEY` - SSH private key for Dokploy server (optional)

2. Push changes to the main branch or manually trigger the workflow

### 2. Manual Deployment

You can also deploy manually using the provided deployment script:

```bash
# Navigate to the deploy directory
cd deploy/scripts

# Make the script executable
chmod +x deploy.sh

# Set environment variables
export DISCORD_BOT_TOKEN=your_token
export SHADOW_COPY_CHANNEL_ID=your_channel_id
export OPENROUTER_API_KEY=your_api_key
export SETTINGS_ENCRYPTION_KEY=your_encryption_key

# Deploy with latest tag
./deploy.sh latest

# Or deploy with a specific version
./deploy.sh v1.2.3
```

## Environment Variables

The following environment variables must be configured in Dokploy:

| Variable | Required | Description |
|----------|----------|-------------|
| `DISCORD_BOT_TOKEN` | Yes | Discord bot token |
| `SHADOW_COPY_CHANNEL_ID` | Yes | Channel ID for shadow copies |
| `OPENROUTER_API_KEY` | Yes | OpenRouter API key |
| `SETTINGS_ENCRYPTION_KEY` | Yes | 32-byte base64 encryption key |
| `DATASET_PATH` | No | Dataset storage path (default: /app/dataset) |
| `OPENROUTER_BASE_URL` | No | OpenRouter base URL (default: https://openrouter.ai/api/v1) |

## Volume Management

Dokploy automatically manages two volumes for data persistence:

1. **Data Volume** (`/app/data`) - Stores the SQLite database file
2. **Dataset Volume** (`/app/dataset`) - Stores training data and logs

These volumes ensure data persistence across container restarts and deployments.

## Health Checks

The application includes a health check endpoint at `http://localhost:8080/health` that returns:

```json
{
  "status": "healthy",
  "timestamp": 1234567890123
}
```

Dokploy uses this endpoint to monitor application health and automatically restart unhealthy containers.

## Monitoring and Logs

Dokploy provides a web interface for monitoring application status and viewing logs. You can:

1. View real-time application logs
2. Monitor resource usage (CPU, memory)
3. Check deployment history
4. View health check status

## Security Considerations

1. All sensitive variables should be marked as secrets in Dokploy
2. Use strong, randomly generated encryption keys
3. Regularly rotate API keys and tokens
4. Restrict Discord bot permissions to only what's necessary
5. Keep the Dokploy server and Docker images up to date

## Troubleshooting

### Common Issues

1. **Deployment fails with "image not found"**
   - Verify Docker image exists in registry
   - Check Docker repository and tag names
   - Ensure Docker registry credentials are correct

2. **Bot not responding in Discord**
   - Check Discord bot token
   - Verify bot has proper permissions in the server
   - Check application logs for errors

3. **Health checks failing**
   - Check if the application is running
   - Verify port 8080 is accessible
   - Check firewall settings

### Log Access

View application logs through the Dokploy web interface or using Docker commands:

```bash
# View logs via Docker (if you have SSH access)
docker logs reppo-guardian

# View recent logs
docker logs --tail 100 reppo-guardian

# View logs with timestamps
docker logs -t reppo-guardian
```

## Updates and Maintenance

To update the application:

1. Push new code to the main branch (triggers automatic deployment)
2. Manually trigger the GitHub Actions workflow
3. Use the Dokploy web interface to redeploy

For major version updates, consider:
1. Backing up the database volume
2. Testing in a staging environment first
3. Scheduling updates during low-traffic periods