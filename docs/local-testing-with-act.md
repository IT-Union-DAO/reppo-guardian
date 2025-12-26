# Local Testing with Act

This guide explains how to test GitHub Actions workflows locally using [nektos/act](https://github.com/nektos/act),
which allows you to run workflows without pushing to GitHub.

## Prerequisites

1. Install act following the [official installation guide](https://github.com/nektos/act#installation)
2. Docker must be installed and running on your system
3. A `.env` file with your secrets (based on `act.env`)

## Setup

### 1. Create Your Environment File

Copy the `act.env` file to `.env` and fill in your actual values:

```bash
cp act.env .env
```

### 2. Configure Required Secrets

For basic testing, you'll need at minimum:

- `DOCKER_USERNAME` and `DOCKER_PASSWORD` (or `GHCR_USERNAME` and `GHCR_TOKEN`)
- Any application-specific secrets your workflows might need

Example minimal `.env` for GHCR:

```
GHCR_USERNAME=your-github-username
GHCR_TOKEN=your-github-token-with-packages-scope
DOCKER_IMAGE_NAME=reppo-guardian
JAVA_VERSION=21
```

## Running Workflows Locally

### Run All Jobs in a Workflow

```bash
# Run the CI/CD workflow
act push -W .github/workflows/build-artifact.yml

# Run the deployment workflow
act push -W .github/workflows/deploy-dokploy.yml
```

### Run Specific Jobs

```bash
# Run only the build job from ci-cd workflow
act push -W .github/workflows/build-artifact.yml -j build

# Run only the publish job from ci-cd workflow
act push -W .github/workflows/build-artifact.yml -j publish

# Run only the deploy job from deploy-dokploy workflow
act push -W .github/workflows/deploy-dokploy.yml -j deploy
```

### Run with Custom Event

```bash
# Simulate a pull request
act pull_request -W .github/workflows/build-artifact.yml

# Simulate a workflow dispatch
act workflow_dispatch -W .github/workflows/deploy-dokploy.yml
```

### Run with Specific Environment Variables

```bash
# Use a different environment file
act push -W .github/workflows/build-artifact.yml --env-file .env.local

# Override specific variables
act push -W .github/workflows/build-artifact.yml -e '{"github": {"ref": "refs/heads/develop"}}'
```

## Common Testing Scenarios

### 1. Test GHCR Image Building and Pushing

Ensure you have `GHCR_USERNAME` and `GHCR_TOKEN` set in your `.env` file:

```bash
act push -W .github/workflows/build-artifact.yml -j publish --secret-file .env
```

**Note**: You may need to select an image size when running for the first time. Choose "Medium" for most use cases.

**Note**: The workflow now automatically converts GitHub usernames to lowercase to comply with Docker repository naming
requirements.

### 2. Test Dokploy Deployment via Webhook

Set `DOKPLOY_WEBHOOK_URL` in your `.env` file:

```bash
act workflow_dispatch -W .github/workflows/deploy-dokploy.yml --secret-file .env
```

### 3. Test Dokploy Deployment via SSH

Set `DOKPLOY_HOST`, `DOKPLOY_USER`, and `DOKPLOY_KEY` in your `.env` file:

```bash
act workflow_dispatch -W .github/workflows/deploy-dokploy.yml --secret-file .env
```

## Debugging Tips

### 1. Verbose Output

```bash
act push -W .github/workflows/build-artifact.yml -v
```

### 2. Dry Run (Preview)

```bash
act push -W .github/workflows/build-artifact.yml -n
```

**Note**: If act asks you to choose an image size, select "Medium" for most workflows. This choice will be saved for
future runs.

### 3. Interactive Mode

```bash
act push -W .github/workflows/build-artifact.yml -i
```

### 4. Use Specific Runner Image

```bash
# Use a specific Ubuntu version
act push -W .github/workflows/build-artifact.yml --container-architecture linux/amd64
```

## Limitations

1. **Docker-in-Docker**: Some Docker operations might not work exactly as on GitHub
2. **Secrets**: Some GitHub-specific secrets won't be available locally
3. **Services**: GitHub-hosted services won't be available
4. **Resource Limits**: Your local machine's resources will be used

## Troubleshooting

### 1. "Username and password required" Error

Ensure you have set either:

- `GHCR_USERNAME` and `GHCR_TOKEN` for GitHub Container Registry
- `DOCKER_USERNAME` and `DOCKER_PASSWORD` for Docker Hub

**Note**: The workflows now automatically convert usernames to lowercase to comply with Docker repository naming
requirements.

### 2. "Image not found" Error

Verify that:

- Your registry credentials are correct
- The token has the required scopes (`write:packages` for GHCR)
- The repository name is correct

### 3. SSH Connection Issues

For SSH deployment testing:

- Ensure your SSH key is properly formatted
- Verify the host is accessible from your local machine
- Check that the user has appropriate permissions

### 4. File Not Found Errors

Make sure:

- You're running act from the repository root
- All necessary files are committed (act mounts the workspace)
- File paths in workflows are correct

## Advanced Usage

### 1. Custom Workflow Inputs

For workflows with inputs, you can simulate them:

```bash
act workflow_dispatch -W .github/workflows/deploy-dokploy.yml -e '{"inputs": {"environment": "staging", "version": "latest"}}'
```

### 2. Matrix Testing

Test different combinations:

```bash
act push -W .github/workflows/build-artifact.yml --matrix java-version:21
```

### 3. Artifact Handling

Note that artifact upload/download steps will be simulated but won't actually transfer files between jobs locally.

## Best Practices

1. **Use .env files**: Keep secrets in `.env` files and add them to `.gitignore`
2. **Test incrementally**: Start with simple jobs and gradually test complex workflows
3. **Check differences**: Be aware that local testing may behave differently than GitHub-hosted runners
4. **Validate syntax**: Use `act -n` to preview what will run before executing
5. **Clean up**: Some tests may leave Docker images or containers on your system

## Example Test Sequence

1. First, test that your environment is set up correctly:
   ```bash
   act -n push -W .github/workflows/build-artifact.yml
   ```

2. Then run a simple job to verify basic functionality:
   ```bash
   act push -W .github/workflows/build-artifact.yml -j build --secret-file .env
   ```

3. Finally, test the full workflow:
   ```bash
   act push -W .github/workflows/build-artifact.yml --secret-file .env
   ```

This approach allows you to develop and debug your GitHub Actions workflows locally before pushing to GitHub, saving
time and avoiding unnecessary commits.