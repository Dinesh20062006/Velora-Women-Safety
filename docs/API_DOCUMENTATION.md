# VELORA — REST API Documentation

All frontend requests target the API Gateway at `http://localhost:8080/api`.
Include `Authorization: Bearer <token>` after verifying OTP.

## 1. Auth Service (`/api/auth`)
- `POST /api/auth/register` — `{ "fullName", "phone", "email" }` → registers user & dispatches OTP.
- `POST /api/auth/send-otp` — `{ "phone" }` → sends Twilio Verify OTP or generates random 6-digit dev OTP (`devOtp` when `AUTH_DEV_MODE=true`).
- `POST /api/auth/verify-otp` — `{ "phone", "otp" }` → returns `{ "token", "user", "mode" }`.
- `POST /api/auth/logout` — revokes current JWT session.
- `GET /api/auth/me` — validates JWT and returns current user claims & profile.

## 2. User Service (`/api/users`)
- `GET /api/users/{phone}` — fetches profile + emergency contacts.
- `PUT /api/users/{phone}` — updates `{ "fullName", "email" }`.
- `GET /api/users/{phone}/contacts` — lists emergency contacts.
- `POST /api/users/{phone}/contacts` — adds `{ "name", "phone", "relationship" }`.
- `PUT /api/users/{phone}/contacts/{contactId}` — updates emergency contact.
- `DELETE /api/users/{phone}/contacts/{contactId}` — removes emergency contact.

## 3. Incident Service (`/api/incidents`)
- `GET /api/incidents` — optional `?status=`, `?phone=`.
- `GET /api/incidents/{id}` — lookup by UUID or `trackingId` (`VEL-INC-XXXXXX`).
- `POST /api/incidents` — multipart (`title`, `description`, `category`, `location`, `severity`, `latitude`, `longitude`, `files`) or JSON (`/api/incidents/json`).
- `GET /api/incidents/attachments/{attachmentId}` — serves uploaded evidence image.
- `PATCH /api/incidents/{id}/status` — `{ "status": "SUBMITTED|UNDER_REVIEW|IN_PROGRESS|RESOLVED|REJECTED", "adminNotes" }`.

## 4. SOS Service (`/api/sos`)
- `POST /api/sos` — `{ "phone", "latitude", "longitude", "notes" }` (rejects duplicate ACTIVE SOS within 60s with HTTP `409`).
- `GET /api/sos/user/{phone}` — user's SOS history.
- `PATCH /api/sos/{id}/cancel` — cancels active SOS.
- `PATCH /api/sos/{id}/resolve` — marks SOS resolved.

## 5. Route Service (`/api/routes`) & Python ML (`/predict`, `/compare`)
- `POST /api/routes/analyze` — `{ "source", "destination", "routes": [...] }` → forwards to FastAPI ML `/compare`, stores `RouteAnalysis`, returns lowest-risk recommendation.
- `GET /api/routes/history` — optional `?phone=`.

## 6. Chatbot Service (`/api/chat`)
- `POST /api/chat` — `{ "message", "phone", "conversationId?" }` → calls Gemini API when configured, else explicit `DEV_FALLBACK`.
- `GET /api/chat/history/{phone}` — conversation messages.

## 7. Notification Service (`/api/notifications`)
- `GET /api/notifications` — optional `?phone=`.
- `GET /api/notifications/unread-count?phone=...`
- `PATCH /api/notifications/{id}/read`
- `PATCH /api/notifications/read-all?phone=...`

## 8. Admin Service (`/api/admin`, requires `ADMIN` role JWT)
- `GET /api/admin/summary` — platform KPIs + 9-service & ML health matrix + recent activity.
- `GET /api/admin/users`, `PATCH /api/admin/users/{phone}/role`, `PATCH /api/admin/users/{phone}/status`
- `POST /api/admin/police`, `GET /api/admin/police`, `PUT /api/admin/police/{id}/approve`, `PUT /api/admin/police/{id}/assign-case`
- `GET /api/admin/incidents`, `PATCH /api/admin/incidents/{id}/status`
- `GET /api/admin/sos`, `PATCH /api/admin/sos/{id}/status`
- `GET /api/admin/reports` — category/status/risk analytics.

## 9. Police Endpoints (`/api/police`, requires `POLICE` role JWT)
- `POST /api/auth/police/login` — `{ "officialPoliceId", "identifier", "password" }`.
- `POST /api/auth/police/forgot-password`, `POST /api/auth/police/reset-password`
- `GET /api/police/dashboard` — officer's assigned incident & authorized SOS summary.
- `GET /api/police/profile`, `PUT /api/police/profile` — read/update permitted officer contact details.
- `GET /api/police/sos`, `GET /api/police/sos/{id}`, `PUT /api/police/sos/{id}/acknowledge`, `PUT /api/police/sos/{id}/status`
- `GET /api/police/incidents`, `GET /api/police/incidents/{id}`, `PUT /api/police/incidents/{id}/accept`, `PUT /api/police/incidents/{id}/status`, `POST /api/police/incidents/{id}/notes`
- `GET /api/police/cases/history` — paginated search/filter over assigned cases + audit action history.
- `GET /api/police/notifications`, `PUT /api/police/notifications/{id}/read`
