-- Velora Ecosystem PostgreSQL Schema (Reference & Migration Script)
-- Each microservice owns its dedicated database/schema in production.

-- AUTH DATABASE (velora_auth_db)
CREATE TABLE IF NOT EXISTS otp_challenges (
    id VARCHAR(36) PRIMARY KEY,
    phone VARCHAR(32) NOT NULL,
    otp_hash VARCHAR(128) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_otp_phone_created ON otp_challenges (phone, created_at);

CREATE TABLE IF NOT EXISTS auth_sessions (
    id VARCHAR(36) PRIMARY KEY,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    phone VARCHAR(32) NOT NULL,
    role VARCHAR(16) NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_session_phone ON auth_sessions (phone);

-- USER DATABASE (velora_user_db)
CREATE TABLE IF NOT EXISTS user_profiles (
    id VARCHAR(36) PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(32) NOT NULL UNIQUE,
    email VARCHAR(160),
    role VARCHAR(16) NOT NULL DEFAULT 'USER',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_user_role ON user_profiles (role);

CREATE TABLE IF NOT EXISTS emergency_contacts (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    phone VARCHAR(32) NOT NULL,
    relationship VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ec_user ON emergency_contacts (user_id);

-- INCIDENT DATABASE (velora_incident_db)
CREATE TABLE IF NOT EXISTS incidents (
    id VARCHAR(36) PRIMARY KEY,
    tracking_id VARCHAR(32) NOT NULL UNIQUE,
    reporter_phone VARCHAR(32),
    category VARCHAR(48) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    location VARCHAR(255) NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    severity VARCHAR(24) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SUBMITTED',
    admin_notes VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_inc_status ON incidents (status);
CREATE INDEX IF NOT EXISTS idx_inc_reporter ON incidents (reporter_phone);

CREATE TABLE IF NOT EXISTS incident_attachments (
    id VARCHAR(36) PRIMARY KEY,
    incident_id VARCHAR(36) NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_att_incident ON incident_attachments (incident_id);

-- SOS DATABASE (velora_sos_db)
CREATE TABLE IF NOT EXISTS sos_requests (
    id VARCHAR(36) PRIMARY KEY,
    phone VARCHAR(32) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    notes VARCHAR(500),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    notified_contacts_count INT NOT NULL DEFAULT 0,
    dispatch_mode VARCHAR(48) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_sos_phone_status ON sos_requests (phone, status);

-- ROUTE DATABASE (velora_route_db)
CREATE TABLE IF NOT EXISTS route_analyses (
    id VARCHAR(36) PRIMARY KEY,
    user_phone VARCHAR(32),
    source VARCHAR(255) NOT NULL,
    destination VARCHAR(255) NOT NULL,
    route_name VARCHAR(255) NOT NULL,
    distance_text VARCHAR(64),
    duration_text VARCHAR(64),
    lighting DOUBLE PRECISION,
    cctv DOUBLE PRECISION,
    crowd DOUBLE PRECISION,
    police_proximity DOUBLE PRECISION,
    emergency_proximity DOUBLE PRECISION,
    risk_score DOUBLE PRECISION NOT NULL,
    risk_category VARCHAR(24) NOT NULL,
    recommended BOOLEAN NOT NULL DEFAULT FALSE,
    ml_connected BOOLEAN NOT NULL DEFAULT TRUE,
    explanation VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_route_user ON route_analyses (user_phone);

-- NOTIFICATION DATABASE (velora_notification_db)
CREATE TABLE IF NOT EXISTS notifications (
    id VARCHAR(36) PRIMARY KEY,
    recipient_phone VARCHAR(32) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    type VARCHAR(48) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    delivery_status VARCHAR(48) NOT NULL,
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_notif_phone ON notifications (recipient_phone, read_flag);

-- CHATBOT DATABASE (velora_chatbot_db)
CREATE TABLE IF NOT EXISTS chat_conversations (
    id VARCHAR(36) PRIMARY KEY,
    user_phone VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_conv_phone ON chat_conversations (user_phone);

CREATE TABLE IF NOT EXISTS chat_messages (
    id VARCHAR(36) PRIMARY KEY,
    conversation_id VARCHAR(36) NOT NULL REFERENCES chat_conversations(id) ON DELETE CASCADE,
    sender VARCHAR(16) NOT NULL,
    content VARCHAR(4000) NOT NULL,
    provider VARCHAR(32),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_msg_conv ON chat_messages (conversation_id, created_at);
