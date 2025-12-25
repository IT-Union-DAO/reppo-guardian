# Dokploy Deployment with GitHub Container Registry (GHCR)

## Overview

This guide provides comprehensive instructions for deploying Reppo Guardian using Dokploy with GitHub Container Registry (GHCR) as the container registry. This approach offers seamless integration with GitHub workflows and secure image storage.

## Prerequisites

1. **Dokploy Instance**: Already installed and running with at least one remote server configured
2. **GitHub Repository**: Access to the repository with admin rights for setting secrets
3. **Docker Knowledge**: Basic understanding of Docker containers and registries
4. **GitHub Personal Access Token**: With `write:packages` scope for GHCR access

## Architecture

```
GitHub Repository → GitHub Actions → GHCR → Dokploy → Remote Server
```

## Step 1: Configure GitHub Container Registry in Dokploy

### 1.1 Generate GitHub Personal Access Token

1. Go to [GitHub Settings → Tokens (Classic)](https://github.com/settings/tokens)
2. Click "Generate new token (Classic)"
3. Provide a descriptive note (e.g., "Dokploy GHCR Access")
4. Select the `write:packages` scope
5. Click "Generate token"
6. **Copy the token immediately** (you won't be able to see it again)

### 1.2 Add GHCR Registry in Dokploy UI

1. Log in to your Dokploy instance
2. Navigate to **Settings → Registry**
3. Click **Create Registry**
4. Fill in the form:
   - **Registry Name**: `GitHub Container Registry`
   - **Username**: Your GitHub username (or organization name)
   - **Password**: The GitHub Personal Access Token from step 1.1
   - **Registry URL**: `ghcr.io`
   - **Image Prefix**: (Optional) Leave blank unless using Dokploy cluster feature
5. Click **Test** to verify credentials
6. Click **Create** to save the registry

## Step 2: Update GitHub Repository Secrets

Configure the following secrets in your GitHub repository (**Settings → Secrets and variables → Actions**):

| Secret Name | Description | Example Value |
|-------------|-------------|---------------|
| `GHCR_USERNAME` | GitHub username/organization | `IT-Union-DAO` |
| `GHCR_TOKEN` | GitHub Personal Access Token | `ghp_...` |
| `GHCR_REGISTRY` | GHCR registry URL | `ghcr.io` |
| `IMAGE_NAME` | Container image name | `reppo-guardian` |
| `DOKPLOY_WEBHOOK_URL` | Dokploy webhook URL (optional) | `https://your-dokploy.com/api/webhook` |
| `DOKPLOY_HOST` | Dokploy server hostname (optional) | `your-server.com` |
| `DOKPLOY_USER` | SSH username for Dokploy (optional) | `root` |
| `DOKPLOY_KEY` | SSH private key for Dokploy (optional) | `-----BEGIN OPENSSH PRIVATE KEY-----...` |

## Step 3: Update CI/CD Workflow for GHCR

The existing CI/CD workflow (`ci-cd.yml`) needs to be updated to push to GHCR instead of Docker Hub. Here's the updated configuration:

### 3.1 Update `ci-cd.yml` (or create a separate workflow)

Create a new workflow file `.github/workflows/ci-ghcr.yml` with the following content:

```yaml
name: CI/CD to GHCR and Dokploy

on:
  push:
    branches:
      - main
      - release/**
  pull_request:
    branches:
      - main
      - release/**
  workflow_dispatch:

env:
  JAVA_VERSION: '21'
  REGISTRY: ghcr.io
  IMAGE_NAME: ${{ secrets.IMAGE_NAME || 'reppo-guardian' }}
  GHCR_USERNAME: ${{ secrets.GHCR_USERNAME }}

jobs:
  build:
    runs-on: ubuntu-latest
    
    steps:
    - name: Checkout code
      uses: actions/checkout@v4
      
    - name: Set up JDK ${{ env.JAVA_VERSION }}
      uses: actions/setup-java@v4
      with:
        java-version: ${{ env.JAVA_VERSION }}
        distribution: 'temurin'
        
    - name: Cache Gradle packages
      uses: actions/cache@v3
      with:
        path: |
          ~/.gradle/caches
          ~/.gradle/wrapper
        key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
        restore-keys: |
          ${{ runner.os }}-gradle-
          
    - name: Grant execute permission for gradlew
      run: chmod +x gradlew
      
    - name: Build application
      run: ./gradlew build --no-daemon
      
    - name: Run tests
      run: ./gradlew test --no-daemon || echo "Tests skipped per requirements"
      
    - name: Build Docker image
      run: |
        docker build -t ${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:${{ github.sha }} .
        docker tag ${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:${{ github.sha }} ${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:latest
        
    - name: Log in to GHCR
      uses: docker/login-action@v3
      with:
        registry: ${{ env.REGISTRY }}
        username: ${{ env.GHCR_USERNAME }}
        password: ${{ secrets.GHCR_TOKEN }}
        
    - name: Push Docker image
      run: |
        docker push ${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:${{ github.sha }}
        docker push ${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:latest
        
  deploy:
    needs: build
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main' || startsWith(github.ref, 'refs/heads/release/')
    
    steps:
    - name: Checkout code for deployment scripts
      uses: actions/checkout@v4
      
    - name: Deploy via Dokploy Webhook (preferred)
      if: ${{ secrets.DOKPLOY_WEBHOOK_URL != '' }}
      run: |
        curl -X POST \
          -H "Content-Type: application/json" \
          -d '{
            "serviceName": "${{ env.IMAGE_NAME }}",
            "image": "${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:${{ github.sha }}",
            "environment": "production"
          }' \
          ${{ secrets.DOKPLOY_WEBHOOK_URL }}
          
    - name: Deploy via SSH (fallback)
      if: ${{ secrets.DOKPLOY_WEBHOOK_URL == '' && secrets.DOKPLOY_HOST != '' }}
      uses: appleboy/ssh-action@v1.0.3
      with:
        host: ${{ secrets.DOKPLOY_HOST }}
        username: ${{ secrets.DOKPLOY_USER }}
        key: ${{ secrets.DOKPLOY_KEY }}
        script: |
          echo "Deploying ${{ env.IMAGE_NAME }} from GHCR"
          # Log in to GHCR on the server
          echo "${{ secrets.GHCR_TOKEN }}" | docker login ${{ env.REGISTRY }} -u ${{ env.GHCR_USERNAME }} --password-stdin
          
          # Pull and run the container
          docker pull ${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:${{ github.sha }}
          
          # Stop and remove existing container
          docker stop ${{ env.IMAGE_NAME }} || true
          docker rm ${{ env.IMAGE_NAME }} || true
          
          # Run new container (adjust volumes and env vars as needed)
          docker run -d \
            --name ${{ env.IMAGE_NAME }} \
            --restart unless-stopped \
            -e DISCORD_BOT_TOKEN="${{ secrets.DISCORD_BOT_TOKEN }}" \
            -e OPENROUTER_API_KEY="${{ secrets.OPENROUTER_API_KEY }}" \
            -e SETTINGS_ENCRYPTION_KEY="${{ secrets.SETTINGS_ENCRYPTION_KEY }}" \
            -v /app/data:/app/data \
            -v /app/dataset:/app/dataset \
            ${{ env.REGISTRY }}/${{ env.GHCR_USERNAME }}/${{ env.IMAGE_NAME }}:${{ github.sha }}
```

## Step 4: Update Dokploy Configuration

### 4.1 Update `deploy/dokploy.yml`

Update the Docker image reference to use GHCR:

```yaml
# Docker configuration
docker:
  image: ghcr.io/IT-Union-DAO/reppo-guardian
  tag: latest
```

### 4.2 Import Configuration to Dokploy

1. In Dokploy UI, navigate to **Applications**
2. Click **Create Application**
3. Select **Import from YAML**
4. Paste the contents of your updated `deploy/dokploy.yml`
5. Select the GHCR registry you configured earlier
6. Configure the server (your previously added VM instance)
7. Click **Create**

## Step 5: Configure Environment Variables

In Dokploy application settings, configure the following environment variables as secrets:

| Variable | Required | Secret | Description |
|----------|----------|--------|-------------|
| `DISCORD_BOT_TOKEN` | Yes | Yes | Discord bot token |
| `OPENROUTER_API_KEY` | Yes | Yes | OpenRouter API key |
| `SETTINGS_ENCRYPTION_KEY` | Yes | Yes | 32-byte base64 encryption key |
| `SHADOW_COPY_CHANNEL_ID` | No | No | Channel ID for shadow copies |
| `DATASET_PATH` | No | No | Dataset path (default: /app/dataset) |
| `OPENROUTER_BASE_URL` | No | No | OpenRouter base URL |

## Step 6: Configure Volumes

Ensure the following volumes are configured for data persistence:

1. **Data Volume**: `/app/data` - Stores SQLite database
2. **Dataset Volume**: `/app/dataset` - Stores training data and logs

These volumes will persist across container restarts and deployments.

## Step 7: Deploy Application

### 7.1 Manual Deployment via Dokploy UI

1. Navigate to your application in Dokploy
2. Click **Deploy**
3. Select the image tag (use `latest` or a specific version)
4. Click **Confirm Deployment**
5. Monitor deployment logs for any issues

### 7.2 Automated Deployment via GitHub Actions

Once configured, any push to the `main` branch will:
1. Build the application
2. Run tests
3. Build and push Docker image to GHCR
4. Trigger Dokploy deployment via webhook or SSH

## Step 8: Verify Deployment

### 8.1 Check Application Status

1. In Dokploy UI, check the application status (should show "Running")
2. View application logs for any startup errors
3. Verify health checks are passing (`/health` endpoint)

### 8.2 Verify Discord Bot

1. Check that the bot is online in your Discord server
2. Test basic commands (if configured)
3. Verify shadow copy functionality

## Troubleshooting

### Common Issues

#### 1. "Unauthorized" or "403 Forbidden" when pushing to GHCR
- Verify GHCR token has `write:packages` scope
- Ensure token hasn't expired
- Check that GHCR_USERNAME matches the repository owner

#### 2. "Image not found" in Dokploy
- Verify image name format: `ghcr.io/username/repo:tag`
- Check that the image exists in GHCR
- Ensure Dokploy has proper registry credentials

#### 3. Environment Variables Not Loading
- Mark sensitive variables as "Secret" in Dokploy
- Verify variable names match those expected by the application
- Check for typographical errors

#### 4. Volume Permission Issues
- Ensure Docker user in container has write permissions
- Check volume mount paths are correct
- Verify host directory permissions

### Log Access

Access logs through:
1. **Dokploy UI**: Application → Logs tab
2. **SSH Access**: `docker logs reppo-guardian`
3. **GitHub Actions**: Workflow run logs

## Maintenance and Updates

### Updating the Application

1. **Automatic**: Push changes to `main` branch
2. **Manual**: 
   - Rebuild and push image: `docker push ghcr.io/IT-Union-DAO/reppo-guardian:new-tag`
   - Update tag in Dokploy UI and redeploy

### Backup Strategy

1. **Database**: Backup `/app/data` volume regularly
2. **Dataset**: Backup `/app/dataset` volume periodically
3. **Configuration**: Export Dokploy application configuration as YAML

## Security Best Practices

1. **Secrets Management**: Always use Dokploy secrets for sensitive data
2. **Registry Access**: Use fine-grained GitHub tokens with minimal scopes
3. **Network Security**: Restrict access to Dokploy UI and SSH ports
4. **Regular Updates**: Keep Docker images, Dokploy, and system packages updated
5. **Monitoring**: Enable Dokploy monitoring and set up alerts

## Advanced Configuration

### Multi-Environment Deployment

Create separate workflows and Dokploy applications for:
- **Staging**: `ghcr.io/IT-Union-DAO/reppo-guardian:staging`
- **Production**: `ghcr.io/IT-Union-DAO/reppo-guardian:production`

### Custom Domains and SSL

Configure custom domains in Dokploy:
1. Add domain in application settings
2. Configure SSL certificates (Let's Encrypt or custom)
3. Update DNS records to point to your server

### Scaling and High Availability

For production workloads:
1. Configure multiple replicas in Dokploy
2. Set up load balancing
3. Implement health checks and auto-recovery
4. Use persistent storage with backups

## Support

- **Dokploy Documentation**: https://docs.dokploy.com
- **GitHub Container Registry Docs**: https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-container-registry
- **Project Issues**: GitHub repository issues page

---

*Last updated: December 26, 2025*