-- Velora V2 Migration: Police Role, PoliceOfficer, IncidentAssignment, InvestigationRecord, SOSResponse

-- USER DATABASE (velora_user_db)
CREATE TABLE IF NOT EXISTS police_officers (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL UNIQUE REFERENCES user_profiles(id) ON DELETE CASCADE,
    official_police_id VARCHAR(64) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    contact_number VARCHAR(32) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    designation VARCHAR(80) NOT NULL,
    police_station VARCHAR(120) NOT NULL,
    district VARCHAR(80) NOT NULL,
    account_status VARCHAR(24) NOT NULL DEFAULT 'PENDING_APPROVAL',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_police_official_id ON police_officers (official_police_id);
CREATE INDEX IF NOT EXISTS idx_police_status ON police_officers (account_status);

-- INCIDENT DATABASE (velora_incident_db)
-- Extends incidents with assigned_officer_id, assigned_officer_name, assigned_officer_code
CREATE TABLE IF NOT EXISTS incident_assignments (
    id VARCHAR(36) PRIMARY KEY,
    incident_id VARCHAR(36) NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    police_officer_id VARCHAR(36) NOT NULL,
    official_police_id VARCHAR(64) NOT NULL,
    officer_name VARCHAR(120) NOT NULL,
    assigned_by VARCHAR(64) NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assignment_status VARCHAR(32) NOT NULL DEFAULT 'ASSIGNED'
);
CREATE INDEX IF NOT EXISTS idx_assign_incident ON incident_assignments (incident_id);
CREATE INDEX IF NOT EXISTS idx_assign_officer ON incident_assignments (police_officer_id);

CREATE TABLE IF NOT EXISTS investigation_records (
    id VARCHAR(36) PRIMARY KEY,
    incident_id VARCHAR(36) NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    police_officer_id VARCHAR(36) NOT NULL,
    official_police_id VARCHAR(64) NOT NULL,
    action_description VARCHAR(255) NOT NULL,
    notes VARCHAR(2000),
    previous_status VARCHAR(40),
    new_status VARCHAR(40),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_inv_incident ON investigation_records (incident_id, created_at);

-- SOS DATABASE (velora_sos_db)
-- Extends sos_requests with assigned_officer_id, assigned_officer_name, authorized_for_police
CREATE TABLE IF NOT EXISTS sos_responses (
    id VARCHAR(36) PRIMARY KEY,
    sos_id VARCHAR(36) NOT NULL REFERENCES sos_requests(id) ON DELETE CASCADE,
    police_officer_id VARCHAR(36) NOT NULL,
    official_police_id VARCHAR(64) NOT NULL,
    response_status VARCHAR(32) NOT NULL,
    response_notes VARCHAR(1000),
    acknowledged_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_sos_resp_sos ON sos_responses (sos_id);
CREATE INDEX IF NOT EXISTS idx_sos_resp_officer ON sos_responses (police_officer_id);
