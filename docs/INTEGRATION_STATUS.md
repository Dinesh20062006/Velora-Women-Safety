# Integration Status

## Implemented Across All 9 Microservices, ML, and Frontend
- **8 Spring Boot Domain Microservices + 9th Spring Cloud API Gateway**:
  - `auth-service` (8081): Phone OTP challenge persistence, 2Factor.in `AUTOGEN` / `VERIFY` SMS OTP adapter + Development OTP fallback, HS256 JWT token issuance and `/api/auth/me` verification.
  - `user-service` (8082): JPA-backed user profiles, roles (`CITIZEN`, `POLICE`, `ADMIN`), and Trusted Emergency Contacts CRUD.
  - `incident-service` (8083): JPA-backed incident reports with category, severity, coordinates, status workflow (`RECEIVED` -> `UNDER_REVIEW` -> `DISPATCHED` -> `RESOLVED`), and automatic notification events.
  - `sos-service` (8084): JPA-backed SOS alerts, trusted contact lookup from `user-service`, dispatch orchestration via `notification-service`, and status lifecycle.
  - `route-service` (8085): Input validation, live HTTP integration with Python FastAPI ML `/predict` and `/compare` (with resilient fallback), and persisted `RouteAnalysis` history.
  - `chatbot-service` (8086): Backend Google Gemini API adapter (`GEMINI_API_KEY`) + context-aware Velora Knowledge Fallback + persisted `ChatHistory`.
  - `notification-service` (8087): JPA-backed in-app notifications, unread counts, SOS dispatch endpoint, and optional Twilio SMS delivery (`TWILIO_FROM_NUMBER`).
  - `admin-service` (8088): Live cross-service aggregation for platform KPIs, 9-service + ML health matrix, incident/SOS status updates, and user role management.
  - `api-gateway` (8080): Path routing, global CORS, and JWT validation + RBAC enforcement (`ADMIN`/`POLICE` for `/api/admin/**`).
- **Python FastAPI ML Service** (`ml/app.py`, port 8001):
  - `POST /predict` and `POST /compare` combining the transparent illustrative formula and a scikit-learn `RandomForestRegressor` trained on synthetic route scenarios, returning feature risk breakdown and safety recommendations.
- **Database Persistence**:
  - Spring Data JPA backed by MySQL 8 (`root` / `Root@123`, `localhost:3306` locally and `mysql:8.0` container in `docker-compose.yml` initialized via `infra/mysql/init-dbs.sql`) with dedicated per-service databases (`velora_auth_db`, `velora_user_db`, `velora_incident_db`, `velora_sos_db`, `velora_route_db`, `velora_chatbot_db`, `velora_notification_db`). Isolated unit tests use in-memory H2.
- **React + Vite Multi-Page Frontend** (`frontend/`, port 5173):
  - Login (OTP + Quick Demo Citizen/Admin), Dashboard, SOS Center (with browser GPS), Complaints, Route Risk Analysis & Comparison, Interactive Safety Map (Google Maps JS API when `VITE_GOOGLE_MAPS_API_KEY` is set + SVG Coordinate Map fallback), AI Safety Assistant, Profile & Trusted Contacts + Notifications, and Admin Operations Dashboard.

## External Credential Requirements (Optional for Demo, Required for Live External APIs)
- **2Factor.in SMS OTP**: Configure `TWOFACTOR_API_KEY` in `.env` for live mobile SMS OTP delivery in `auth-service`. Without it, development OTP fallback is used (`DEV_RANDOM_OTP`).
- **Google Gemini**: Configure `GEMINI_API_KEY` in `.env` for live Gemini AI responses in `chatbot-service`. Without it, the Velora Knowledge Fallback is used.
- **Google Maps**: Configure `VITE_GOOGLE_MAPS_API_KEY` in `.env` / `frontend/.env` for live Google Maps tiles and markers. Without it, the interactive coordinate map fallback renders incidents, SOS pins, and user GPS.
- **Safety Disclaimer**: ML route-risk scores use synthetic demonstration logic and are not validated crime predictions. In any life-threatening emergency, always contact local emergency services (e.g., 112 / 911) directly.
