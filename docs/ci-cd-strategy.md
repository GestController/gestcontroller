# CI/CD Strategy – GestController Monorepo

## Overview

The project uses a single GitHub repository with a Gradle multi-project build.  
CI/CD is implemented with GitHub Actions.

## Branches

- `qa` → Integration and testing environment
- `prod` → Production (protected, requires approval)

## Pull Request Pipeline (`.github/workflows/pr-ci.yml`)

Triggered on every pull request to `qa` or `prod`.

Steps:
1. Checkout code
2. Set up JDK 21
3. Build and test all services (`./gradlew build`)

Future improvement: path filters so only changed services are built.

## Deployment Strategy

| Environment | Trigger              | Target          |
|-------------|----------------------|-----------------|
| QA          | Merge to `qa`        | ECS Fargate QA  |
| PROD        | Manual tag + approval| ECS Fargate PROD|

## Terraform

Infrastructure is defined in `infra/terraform/`.  
State is stored remotely (S3) once the lab is available.

## Local Development

```bash
./gradlew :services:identity-service:bootRun
./gradlew :services:access-policy-service:bootRun
```

n8n can be run locally and workflows exported to `infra/n8n/`.
