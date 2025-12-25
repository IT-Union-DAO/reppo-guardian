#!/bin/bash

# Dokploy deployment script for Reppo Guardian
# This script is designed to work with Dokploy's deployment process

set -e

# Configuration
SERVICE_NAME="reppo-guardian"
# For GitHub Container Registry (GHCR): set DOCKER_REPO=ghcr.io/IT-Union-DAO/reppo-guardian
# For Docker Hub: set DOCKER_REPO=reppo/reppo-guardian
DOCKER_IMAGE="${DOCKER_REPO:-reppo/reppo-guardian}"
TAG="${1:-latest}"

echo "Deploying $SERVICE_NAME with image $DOCKER_IMAGE:$TAG"

# Pull the latest image
echo "Pulling Docker image..."
docker pull "$DOCKER_IMAGE:$TAG"

# Stop and remove existing container if running
if docker ps -a --format '{{.Names}}' | grep -q "^$SERVICE_NAME$"; then
    echo "Stopping existing container..."
    docker stop "$SERVICE_NAME" || true
    docker rm "$SERVICE_NAME" || true
fi

# Create necessary directories for persistence
mkdir -p ./data ./dataset

# Run the container with volume mounts for persistence
echo "Starting container..."
docker run -d \
    --name "$SERVICE_NAME" \
    --restart unless-stopped \
    -e DISCORD_BOT_TOKEN \
    -e SHADOW_COPY_CHANNEL_ID \
    -e OPENROUTER_API_KEY \
    -e SETTINGS_ENCRYPTION_KEY \
    -e OPENROUTER_BASE_URL \
    -e DATASET_PATH \
    -v "$(pwd)/data:/app/data" \
    -v "$(pwd)/dataset:/app/dataset" \
    "$DOCKER_IMAGE:$TAG"

echo "Deployment completed successfully!"
echo "Container is running with name: $SERVICE_NAME"

# Show container status
docker ps --filter "name=$SERVICE_NAME" --format "table {{.Names}}\t{{.Image}}\t{{.Status}}"