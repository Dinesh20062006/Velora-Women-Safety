# VELORA — Database Design

Each data-owning microservice manages its own dedicated database via Spring Data JPA.
Migration scripts are located in `database/migrations/`:
- [V1__velora_schema_postgres.sql](file:///d:/Student_Hub/03_Projects/Major_Projects/Velora_Microservices_9_Service_Project/Velora_Microservices/database/migrations/V1__velora_schema_postgres.sql)
- [V1__velora_databases_mysql.sql](file:///d:/Student_Hub/03_Projects/Major_Projects/Velora_Microservices_9_Service_Project/Velora_Microservices/database/migrations/V1__velora_databases_mysql.sql)
- [V2__police_dashboard_schema.sql](file:///d:/Student_Hub/03_Projects/Major_Projects/Velora_Microservices_9_Service_Project/Velora_Microservices/database/migrations/V2__police_dashboard_schema.sql)

## Databases & Entities

| Service | Database | Entities | Key Relationships & Indexes |
|---|---|---|---|
| `auth-service` | `velora_auth_db` | `OtpChallenge`, `AuthSession` | Indexed on `(phone, created_at)`, unique `token_hash` |
| `user-service` | `velora_user_db` | `UserProfile`, `UserRole` (`USER`, `ADMIN`, `POLICE`), `EmergencyContact`, `PoliceOfficer` | `EmergencyContact.user_id` & `PoliceOfficer.user_id` FK -> `user_profiles(id)` |
| `incident-service` | `velora_incident_db` | `Incident`, `IncidentStatus`, `IncidentAttachment`, `IncidentAssignment`, `InvestigationRecord` | Unique `tracking_id`, FKs to `incidents(id)` |
| `sos-service` | `velora_sos_db` | `SOSRequest`, `SosStatus`, `SOSResponse` | Indexed on `(phone, status)`, `SOSResponse.sos_id` FK -> `sos_requests(id)` |
| `route-service` | `velora_route_db` | `RouteAnalysis` | Indexed on `user_phone` |
| `notification-service` | `velora_notification_db` | `Notification` | Indexed on `(recipient_phone, read_flag)` |
| `chatbot-service` | `velora_chatbot_db` | `ChatConversation`, `ChatMessage` | `ChatMessage.conversation_id` FK -> `chat_conversations(id)` |

Both MySQL (`com.mysql.cj.jdbc.Driver`) and PostgreSQL (`org.postgresql.Driver`) drivers are packaged in all JPA services and configurable via `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_DRIVER`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.
