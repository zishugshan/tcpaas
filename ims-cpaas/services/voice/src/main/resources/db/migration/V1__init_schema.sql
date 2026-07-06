-- Voice Service Schema
-- Tables for calls, recordings, conferences, participants, IVR flows, queues, ring groups, SIP trunks

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Voice Calls
CREATE TABLE IF NOT EXISTS voice_calls (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    call_id VARCHAR(50) NOT NULL UNIQUE,
    tenant_id VARCHAR(100) NOT NULL,
    org_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(100) NOT NULL,
    from_number VARCHAR(20) NOT NULL,
    to_number VARCHAR(20) NOT NULL,
    direction VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
    session_id VARCHAR(100),
    call_sip_id VARCHAR(100),
    display_name VARCHAR(255),
    sip_headers TEXT,
    sip_trunk_id VARCHAR(50),
    queue_id VARCHAR(50),
    ring_group_id VARCHAR(50),
    ivr_flow_id VARCHAR(50),
    conference_id VARCHAR(50),
    recording_id VARCHAR(50),
    record_call BOOLEAN DEFAULT FALSE,
    duration BIGINT,
    answered_at TIMESTAMP WITH TIME ZONE,
    ended_at TIMESTAMP WITH TIME ZONE,
    cost NUMERIC(10,4),
    rate_per_minute NUMERIC(10,4),
    billing_duration_seconds INTEGER,
    error_message TEXT,
    call_webhook_url VARCHAR(500),
    status_callback_url VARCHAR(500),
    custom_headers JSONB,
    call_metadata JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_call_tenant ON voice_calls(tenant_id);
CREATE INDEX idx_call_status ON voice_calls(status);
CREATE INDEX idx_call_org_project ON voice_calls(org_id, project_id);
CREATE INDEX idx_call_session ON voice_calls(session_id);
CREATE INDEX idx_call_queue ON voice_calls(queue_id);
CREATE INDEX idx_call_created ON voice_calls(created_at DESC);

-- Call Recordings
CREATE TABLE IF NOT EXISTS call_recordings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recording_id VARCHAR(50) NOT NULL UNIQUE,
    call_id VARCHAR(50) NOT NULL,
    tenant_id VARCHAR(100) NOT NULL,
    org_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(100) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'INITIATING',
    media_server_id VARCHAR(100),
    file_url VARCHAR(1000),
    file_path VARCHAR(1000),
    file_name VARCHAR(500),
    format VARCHAR(10) DEFAULT 'wav',
    file_size_bytes BIGINT,
    duration BIGINT,
    stereo BOOLEAN DEFAULT FALSE,
    recording_type VARCHAR(50),
    sip_call_id VARCHAR(100),
    recording_webhook_url VARCHAR(500),
    error_message TEXT,
    started_at TIMESTAMP WITH TIME ZONE,
    stopped_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_recording_call ON call_recordings(call_id);
CREATE INDEX idx_recording_tenant ON call_recordings(tenant_id);

-- Conferences
CREATE TABLE IF NOT EXISTS conferences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conference_id VARCHAR(50) NOT NULL UNIQUE,
    tenant_id VARCHAR(100) NOT NULL,
    org_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(100) NOT NULL,
    name VARCHAR(255),
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    media_server_id VARCHAR(100),
    conference_sip_uri VARCHAR(500),
    muted BOOLEAN DEFAULT FALSE,
    record_conference BOOLEAN DEFAULT FALSE,
    enable_dtmf BOOLEAN DEFAULT TRUE,
    pin_code VARCHAR(20),
    max_participants INTEGER DEFAULT 50,
    duration BIGINT,
    beep_sound VARCHAR(500),
    welcome_message TEXT,
    started_at TIMESTAMP WITH TIME ZONE,
    ended_at TIMESTAMP WITH TIME ZONE,
    error_message TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_conf_tenant ON conferences(tenant_id);
CREATE INDEX idx_conf_status ON conferences(status);

-- Conference Participants
CREATE TABLE IF NOT EXISTS conference_participants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conference_id VARCHAR(50) NOT NULL,
    call_id VARCHAR(50) NOT NULL,
    participant_id VARCHAR(50) NOT NULL,
    phone_number VARCHAR(20),
    display_name VARCHAR(255),
    muted BOOLEAN DEFAULT FALSE,
    deaf BOOLEAN DEFAULT FALSE,
    is_speaker BOOLEAN DEFAULT FALSE,
    joined_at TIMESTAMP WITH TIME ZONE,
    left_at TIMESTAMP WITH TIME ZONE,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_part_conf ON conference_participants(conference_id);
CREATE INDEX idx_part_call ON conference_participants(call_id);

-- IVR Flows
CREATE TABLE IF NOT EXISTS ivr_flows (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    flow_id VARCHAR(50) NOT NULL UNIQUE,
    tenant_id VARCHAR(100) NOT NULL,
    org_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    greeting_message TEXT,
    greeting_audio_url VARCHAR(500),
    fallback_message TEXT,
    menu_options JSONB NOT NULL DEFAULT '{}',
    timeout_seconds INTEGER DEFAULT 5,
    max_attempts INTEGER DEFAULT 3,
    enabled BOOLEAN DEFAULT TRUE,
    default_flow BOOLEAN DEFAULT FALSE,
    flow_definition JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_ivr_tenant ON ivr_flows(tenant_id);
CREATE INDEX idx_ivr_name ON ivr_flows(name);

-- Call Queues
CREATE TABLE IF NOT EXISTS call_queues (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    queue_id VARCHAR(50) NOT NULL UNIQUE,
    tenant_id VARCHAR(100) NOT NULL,
    org_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    strategy VARCHAR(50) DEFAULT 'FIFO',
    max_wait_time_seconds INTEGER DEFAULT 300,
    max_queue_size INTEGER DEFAULT 100,
    music_on_hold_url VARCHAR(500),
    agent_ids JSONB,
    skills JSONB,
    enabled BOOLEAN DEFAULT TRUE,
    wrap_up_time VARCHAR(20),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_queue_tenant ON call_queues(tenant_id);
CREATE INDEX idx_queue_name ON call_queues(name);

-- Ring Groups
CREATE TABLE IF NOT EXISTS ring_groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ring_group_id VARCHAR(50) NOT NULL UNIQUE,
    tenant_id VARCHAR(100) NOT NULL,
    org_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    strategy VARCHAR(50) NOT NULL DEFAULT 'SEQUENTIAL',
    ring_timeout_seconds INTEGER DEFAULT 20,
    members JSONB NOT NULL DEFAULT '[]',
    extension VARCHAR(50),
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_rg_tenant ON ring_groups(tenant_id);
CREATE INDEX idx_rg_name ON ring_groups(name);

-- SIP Trunks
CREATE TABLE IF NOT EXISTS sip_trunks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trunk_id VARCHAR(50) NOT NULL UNIQUE,
    tenant_id VARCHAR(100) NOT NULL,
    org_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    host VARCHAR(255) NOT NULL,
    port INTEGER DEFAULT 5060,
    transport VARCHAR(10) DEFAULT 'UDP',
    username VARCHAR(100),
    password VARCHAR(255),
    sip_domain VARCHAR(255),
    outbound_proxy VARCHAR(255),
    register BOOLEAN DEFAULT FALSE,
    registration_expiry_seconds INTEGER DEFAULT 3600,
    codecs TEXT,
    enabled BOOLEAN DEFAULT TRUE,
    acl JSONB,
    custom_sip_headers JSONB,
    max_concurrent_calls INTEGER DEFAULT 100,
    dnis_routing JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_sip_tenant ON sip_trunks(tenant_id);
CREATE INDEX idx_sip_name ON sip_trunks(name);
