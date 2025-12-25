## Why
The Reppo Guardian Discord anti-scam bot needs a robust deployment and build pipeline to enable automated CI/CD, secure secret management, and reliable production deployments. Currently, the project has a basic CI/CD pipeline but lacks comprehensive deployment automation, environment-specific configuration management, and integration with modern deployment platforms like Dokploy.

## What Changes
- Add comprehensive build pipeline with artifact generation and publishing
- Implement secure deployment pipeline with Dokploy integration
- Add environment variable and secret management with hidden values
- Configure SQLite database volume mounting for persistent data storage
- Create deployment scripts compatible with Dokploy
- Add health checks and monitoring capabilities

## Impact
- Affected specs: build-pipeline, deployment-pipeline
- Affected code: GitHub Actions workflows, Docker configuration, deployment scripts
- Enables production-ready deployment with automated CI/CD using Dokploy