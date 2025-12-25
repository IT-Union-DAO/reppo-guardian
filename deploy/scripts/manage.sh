#!/bin/bash

# Management script for Reppo Guardian
# Provides commands to start, stop, restart, and check status of the application

set -e

SERVICE_NAME="reppo-guardian"
DOCKER_IMAGE="${DOCKER_REPO:-reppo/reppo-guardian}"
TAG="${1:-latest}"

usage() {
    echo "Usage: $0 {start|stop|restart|status|logs|health}"
    echo
    echo "Commands:"
    echo "  start   - Start the Reppo Guardian service"
    echo "  stop    - Stop the Reppo Guardian service"
    echo "  restart - Restart the Reppo Guardian service"
    echo "  status  - Check the status of the Reppo Guardian service"
    echo "  logs    - Show the logs of the Reppo Guardian service"
    echo "  health  - Check the health of the Reppo Guardian service"
    echo
    echo "Environment variables required:"
    echo "  DISCORD_BOT_TOKEN      - Discord bot token"
    echo "  OPENROUTER_API_KEY     - OpenRouter API key"
    echo "  SETTINGS_ENCRYPTION_KEY - 32-byte base64 encryption key"
    echo
    echo "Optional environment variables:"
    echo "  SHADOW_COPY_CHANNEL_ID - Default shadow copy channel ID"
    echo "  OPENROUTER_BASE_URL    - OpenRouter base URL (default: https://openrouter.ai/api/v1)"
    echo "  DATASET_PATH           - Dataset path (default: /app/dataset)"
    echo
    echo "Example:"
    echo "  DISCORD_BOT_TOKEN=xxx OPENROUTER_API_KEY=yyy SETTINGS_ENCRYPTION_KEY=zzz $0 start"
}

check_requirements() {
    # Check if Docker is installed
    if ! command -v docker &> /dev/null; then
        echo "Error: Docker is not installed or not in PATH"
        exit 1
    fi
    
    # Check if required environment variables are set
    if [ -z "$DISCORD_BOT_TOKEN" ]; then
        echo "Error: DISCORD_BOT_TOKEN environment variable is not set"
        exit 1
    fi
    
    if [ -z "$OPENROUTER_API_KEY" ]; then
        echo "Error: OPENROUTER_API_KEY environment variable is not set"
        exit 1
    fi
    
    if [ -z "$SETTINGS_ENCRYPTION_KEY" ]; then
        echo "Error: SETTINGS_ENCRYPTION_KEY environment variable is not set"
        echo "Generate one with: openssl rand -base64 32"
        exit 1
    fi
}

start_service() {
    echo "Starting $SERVICE_NAME service..."
    
    # Check if service is already running
    if docker ps --format '{{.Names}}' | grep -q "^$SERVICE_NAME$"; then
        echo "$SERVICE_NAME is already running"
        return 0
    fi
    
    # Create necessary directories for persistence
    mkdir -p ./data ./dataset
    
    # Run the container with volume mounts for persistence
    docker run -d \
        --name "$SERVICE_NAME" \
        --restart unless-stopped \
        -e DISCORD_BOT_TOKEN \
        -e SHADOW_COPY_CHANNEL_ID \
        -e OPENROUTER_API_KEY \
        -e SETTINGS_ENCRYPTION_KEY \
        -e OPENROUTER_BASE_URL="${OPENROUTER_BASE_URL:-https://openrouter.ai/api/v1}" \
        -e DATASET_PATH="${DATASET_PATH:-/app/dataset}" \
        -v "$(pwd)/data:/app/data" \
        -v "$(pwd)/dataset:/app/dataset" \
        -p 8080:8080 \
        "$DOCKER_IMAGE:$TAG"
    
    echo "$SERVICE_NAME started successfully"
}

stop_service() {
    echo "Stopping $SERVICE_NAME service..."
    
    # Check if service is running
    if ! docker ps -a --format '{{.Names}}' | grep -q "^$SERVICE_NAME$"; then
        echo "$SERVICE_NAME is not running"
        return 0
    fi
    
    # Stop and remove the container
    docker stop "$SERVICE_NAME" || true
    docker rm "$SERVICE_NAME" || true
    
    echo "$SERVICE_NAME stopped successfully"
}

restart_service() {
    echo "Restarting $SERVICE_NAME service..."
    stop_service
    sleep 2
    start_service
}

status_service() {
    if docker ps --format '{{.Names}}' | grep -q "^$SERVICE_NAME$"; then
        echo "$SERVICE_NAME is running"
        docker ps --filter "name=$SERVICE_NAME" --format "table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}"
    elif docker ps -a --format '{{.Names}}' | grep -q "^$SERVICE_NAME$"; then
        echo "$SERVICE_NAME is stopped"
        docker ps -a --filter "name=$SERVICE_NAME" --format "table {{.Names}}\t{{.Image}}\t{{.Status}}"
    else
        echo "$SERVICE_NAME is not installed"
    fi
}

logs_service() {
    if docker ps -a --format '{{.Names}}' | grep -q "^$SERVICE_NAME$"; then
        docker logs -f "$SERVICE_NAME"
    else
        echo "$SERVICE_NAME is not installed"
    fi
}

health_check() {
    if docker ps --format '{{.Names}}' | grep -q "^$SERVICE_NAME$"; then
        echo "Checking health of $SERVICE_NAME..."
        # Try to curl the health endpoint
        if docker exec "$SERVICE_NAME" curl -f http://localhost:8080/health > /dev/null 2>&1; then
            echo "$SERVICE_NAME is healthy"
        else
            echo "$SERVICE_NAME is not responding to health checks"
        fi
    else
        echo "$SERVICE_NAME is not running"
    fi
}

# Main script logic
case "$1" in
    start)
        check_requirements
        start_service
        ;;
    stop)
        stop_service
        ;;
    restart)
        check_requirements
        restart_service
        ;;
    status)
        status_service
        ;;
    logs)
        logs_service
        ;;
    health)
        health_check
        ;;
    *)
        usage
        exit 1
        ;;
esac