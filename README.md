# VELORA — Intelligent Women's Safety Ecosystem

Full-stack, 9-service Spring Boot microservices + Python FastAPI ML + React.js platform with **USER**, **POLICE**, and **ADMIN** roles.

## Architecture Summary
- **Frontend (`frontend/`, port `5173`)**: React + React Router DOM + Axios + Google Maps JS API (with interactive fallback), including User Dashboard (Deep Purple & Lavender), Admin Console, and Police Dashboard (Deep Navy & Blue).
- **API Gateway (`8080`)**: Spring Cloud Gateway routing, CORS, HS256 JWT validation, and `ADMIN` RBAC enforcement.
- **8 Domain Microservices (`8081`–`8088`)**: Layered (`controller`, `service`, `repository`, `entity`, `dto`, `config`, `exception`) with Spring Security, Bean Validation, and JPA (MySQL 8 & PostgreSQL drivers included).
- **Python ML Service (`ml/`, port `8001`)**: `app.py`, `model.py`, `preprocessing.py` providing illustrative route-risk prediction and comparison.

## Quick Start (Local Windows + MySQL 8)
Default local datasource connects to `jdbc:mysql://localhost:3306/velora_*_db` (`root` / `Root@123`).

1. **Python ML Service**:
   ```powershell
   cd ml
   python -m uvicorn app:app --host 0.0.0.0 --port 8001
   ```
2. **All 9 Spring Boot Services**:
   Build/package once (`mvn package`) or launch:
   ```powershell
   cd services/<service-name>
   mvn spring-boot:run
   ```
3. **Frontend**:
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

## Docker Compose
```bash
cp .env.example .env
docker compose up --build
```

## Authentication & Development Mode
- No hardcoded OTP is used. When `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, and `TWILIO_VERIFY_SERVICE_SID` are unset, `auth-service` generates a cryptographically random 6-digit OTP (`AUTH_DEV_MODE=true`), stores its SHA-256 hash in the database, and returns `devOtp` in the OTP request response for verification.
- Phone numbers listed in `ADMIN_PHONES` (default `+919999999990`) are assigned the `ADMIN` role; all other numbers receive `USER`.
- See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md), and [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md).
