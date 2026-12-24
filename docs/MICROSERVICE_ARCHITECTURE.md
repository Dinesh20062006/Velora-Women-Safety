# Velora – Microservice Architecture

The React frontend communicates exclusively with the Spring Cloud API Gateway on port `8080`.
The gateway validates JWT tokens, enforces role-based access control on `/api/admin/**`, attaches `X-Auth-Phone` and `X-Auth-Role` headers, and routes requests to the eight backend microservices.

```text
React Frontend (5173)
    |
    v  (HTTP REST + Bearer JWT)
API Gateway (8080)
    |-- /api/auth/**          -> Auth Service (8081) [Twilio Verify + JWT]
    |                              |-- ensures profile -> User Service (8082)
    |                              `-- login notice    -> Notification Service (8087)
    |-- /api/users/**         -> User Service (8082) [Profiles + Roles + Trusted Contacts]
    |-- /api/incidents/**     -> Incident Service (8083) -> Notification Service (8087)
    |-- /api/sos/**           -> SOS Service (8084)
    |                              |-- reads contacts  -> User Service (8082)
    |                              `-- dispatches SOS  -> Notification Service (8087)
    |-- /api/routes/**        -> Route Service (8085) -> Python ML Service (8001)
    |-- /api/chat/**          -> Chatbot Service (8086) [Gemini API / Fallback]
    |-- /api/notifications/** -> Notification Service (8087) [In-App + Twilio SMS]
    `-- /api/admin/**         -> Admin Service (8088) [Aggregates all 8 services + ML]
```

## Persistence
Each data-owning microservice uses Spring Data JPA connected to MySQL 8 (`localhost:3306` locally with `root` / `Root@123`, or the `mysql` service in Docker Compose) with dedicated per-service databases (`velora_auth_db`, `velora_user_db`, `velora_incident_db`, `velora_sos_db`, `velora_route_db`, `velora_chatbot_db`, `velora_notification_db`) initialized via `infra/mysql/init-dbs.sql`.
