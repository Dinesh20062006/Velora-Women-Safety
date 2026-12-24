# VELORA — System Architecture

## Overview
Velora is a modular microservices platform composed of:
1. **React + Vite Frontend (`5173`)**: 22-page responsive web app (Deep Purple & Lavender theme) using React Router DOM, Axios, and Google Maps JavaScript API.
2. **Spring Cloud API Gateway (`8080`)**: Single entry point, CORS configuration, HS256 JWT validation, `X-Auth-Phone` / `X-Auth-Role` header propagation, and `ADMIN` RBAC enforcement on `/api/admin/**`.
3. **Eight Independent Spring Boot Microservices (`8081`–`8088`)**: Each uses clean layered packages (`controller`, `service`, `repository`, `entity`, `dto`, `config`, `exception`), Spring Security, Bean Validation, centralized `@RestControllerAdvice` error handling, and Spring Data JPA.
4. **Python FastAPI ML Service (`8001`)**: Modular route-risk evaluation service (`app.py`, `model.py`, `preprocessing.py`).

## Roles
Exactly three roles exist across the platform:
- `USER` — uses safety features, submits complaints, triggers SOS, views own incidents/notifications.
- `POLICE` — Admin-created & Admin-approved officers reviewing assigned incidents, acknowledging authorized SOS alerts, and updating investigation records.
- `ADMIN` — manages users, police officer accounts & approvals, case assignments, incidents, SOS records, and system-wide reports.

## Gateway Routing Table
| Prefix | Target Service | Port |
|---|---|---:|
| `/api/auth/**` | `auth-service` | 8081 |
| `/api/users/**` | `user-service` | 8082 |
| `/api/incidents/**` | `incident-service` | 8083 |
| `/api/sos/**` | `sos-service` | 8084 |
| `/api/routes/**` | `route-service` | 8085 |
| `/api/chat/**` | `chatbot-service` | 8086 |
| `/api/notifications/**` | `notification-service` | 8087 |
| `/api/admin/**` | `admin-service` (`ADMIN` only) | 8088 |
| `/api/police/dashboard` | `admin-service` (`POLICE` only) | 8088 |
| `/api/police/profile/**` | `user-service` (`POLICE` only) | 8082 |
| `/api/police/sos/**` | `sos-service` (`POLICE` only) | 8084 |
| `/api/police/incidents/**`, `/api/police/cases/**` | `incident-service` (`POLICE` only) | 8083 |
| `/api/police/notifications/**` | `notification-service` (`POLICE` only) | 8087 |
