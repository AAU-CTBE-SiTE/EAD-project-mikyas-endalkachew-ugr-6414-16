# Emergency Incident Coordination and Dispatch System

Educational capstone project for Enterprise Application Development.
Uses simulated incidents, users, teams, and locations.

## Architecture

```text
                    Next.js (TypeScript) Frontend
                                 |
                                 v
                        Spring Cloud Gateway
                                 |
             +-------------------+-------------------+
             |                   |                   |
             v                   v                   v
     auth-user-service  emergency-core-service   ai-service
             |                   |                   |
             v                   v                   v
          user_db          emergency_db           ai_db
                                                     |
                                                     v
                                                   Ollama
                                        (tool calls -> emergency-core)

Supporting: Eureka Server | Config Server (GitHub) | OpenTelemetry + Jaeger | Actuator
```

## Planned Services
- auth-user-service — Authentication, JWT, RBAC, users (user_db)
- emergency-core-service — Incidents, teams, assignments, history (emergency_db)
- ai-service — Spring AI + Ollama tool-calling assistant (ai_db)
- eureka-server — Service discovery
- config-server — Centralized GitHub-backed config
- gateway — Single API entry point, CORS, routing, Swagger aggregation
- frontend — Next.js + TypeScript web client

## Quick Start
*(To be completed as Docker Compose is added.)*