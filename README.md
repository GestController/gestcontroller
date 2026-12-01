# GestController

Intelligent platform for hospital staff access management and monitoring.

## Structure

```
gestcontroller/
├── services/          # Microservices (Spring Boot)
├── libs/              # Shared libraries and contracts
├── apps/              # Frontend applications
├── infra/             # Terraform and infrastructure
├── docs/              # Documentation
└── .github/           # GitHub Actions workflows
```

## Requirements

- Java 21
- Gradle 8.x

## Build

```bash
./gradlew build
```

## Run a service

```bash
./gradlew :services:identity-service:bootRun
# or
./gradlew :services:access-policy-service:bootRun
```

## Health endpoints

- Identity: `http://localhost:8081/api/identities/health`
- Access Policy: `http://localhost:8082/api/policies/health`
- Actuator: `http://localhost:8081/actuator/health`
