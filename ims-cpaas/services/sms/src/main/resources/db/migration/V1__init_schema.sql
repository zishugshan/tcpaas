-- IMS Cloud CPaaS - SMS Service Schema
-- PostgreSQL 15+

-- =============================================================================
-- Table: sms_messages
-- Core table for all SMS/MMS messages (outbound and inbound)
-- =============================================================================
CREATE TABLE IF NOT EXISTS sms_messages (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id           VARCHAR(50) NOT NULL,
    organization_id     VARCHAR(50) NOT NULL,
    project_id          VARCHAR(50),

    -- Addressing
    from_number         VARCHAR(20) NOT NULL,
    to_number           VARCHAR(20) NOT NULL,

    -- Content
    body                TEXT NOT NULL,
    body_encoding       VARCHAR(10) DEFAULT 'GSM7',

    -- Status & Direction
    status              VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
    direction           VARCHAR(10) NOT NULL,
    message_type        VARCHAR(10) DEFAULT 'sms',
    segment_count       INTEGER DEFAULT 1,
    segment_ref         VARCHAR(100),

    -- Billing
    price               DECIMAL(10, 4),
    cost                DECIMAL(10, 4),
    currency            VARCHAR(3) DEFAULT 'USD',

    -- Provider
    provider_name       VARCHAR(50),
    provider_message_id VARCHAR(100),

    -- Correlation & Campaign
    correlation_id      VARCHAR(100),
    campaign_id         UUID,
    template_id         UUID,
    template_variables  JSONB,

    -- Delivery Control
    priority            INTEGER DEFAULT 0,
    ttl_seconds         INTEGER,
    schedule_at         TIMESTAMPTZ,
    sent_at             TIMESTAMPTZ,
    delivered_at        TIMESTAMPTZ,
    status_reason       TEXT,
    error_code          VARCHAR(50),
    retry_count         INTEGER DEFAULT 0,
    max_retries         INTEGER DEFAULT 3,

    -- DLR / Webhook
    dlr_url             VARCHAR(500),
    dlr_method          VARCHAR(10) DEFAULT 'POST',
    webhook_url         VARCHAR(500),

    -- Carrier Info
    mcc_mnc             VARCHAR(10),
    country_code        VARCHAR(5),
    operator_name       VARCHAR(100),

    -- Request Metadata
    source_ip           VARCHAR(45),
    user_agent          VARCHAR(255),
    metadata            JSONB,

    -- Audit
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    -- Constraints
    CONSTRAINT chk_status CHECK (status IN ('QUEUED', 'PENDING', 'SENT', 'DELIVERED', 'FAILED', 'REJECTED', 'SCHEDULED', 'EXPIRED', 'UNKNOWN')),
    CONSTRAINT chk_direction CHECK (direction IN ('OUTBOUND', 'INBOUND')),
    CONSTRAINT chk_segment_count CHECK (segment_count > 0),
    CONSTRAINT chk_retry_count CHECK (retry_count >= 0),
    CONSTRAINT chk_priority CHECK (priority >= 0 AND priority <= 10)
);

-- Indexes for sms_messages
CREATE INDEX IF NOT EXISTS idx_sms_messages_tenant ON sms_messages (tenant_id);
CREATE INDEX IF NOT EXISTS idx_sms_messages_org ON sms_messages (organization_id);
CREATE INDEX IF NOT EXISTS idx_sms_messages_status ON sms_messages (status);
CREATE INDEX IF NOT EXISTS idx_sms_messages_direction ON sms_messages (direction);
CREATE INDEX IF NOT EXISTS idx_sms_messages_to ON sms_messages (to_number);
CREATE INDEX IF NOT EXISTS idx_sms_messages_from ON sms_messages (from_number);
CREATE INDEX IF NOT EXISTS idx_sms_messages_created ON sms_messages (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_sms_messages_correlation ON sms_messages (correlation_id);
CREATE INDEX IF NOT EXISTS idx_sms_messages_campaign ON sms_messages (campaign_id);
CREATE INDEX IF NOT EXISTS idx_sms_messages_provider_msg ON sms_messages (provider_message_id);
CREATE INDEX IF NOT EXISTS idx_sms_messages_schedule ON sms_messages (schedule_at) WHERE status = 'SCHEDULED';
CREATE INDEX IF NOT EXISTS idx_sms_messages_retry ON sms_messages (status, retry_count, max_retries, updated_at);

-- Partitioning by creation date (monthly)
CREATE INDEX IF NOT EXISTS idx_sms_messages_created_month ON sms_messages (date_trunc('month', created_at));

-- =============================================================================
-- Table: sms_templates
-- Message templates with variable substitution support
-- =============================================================================
CREATE TABLE IF NOT EXISTS sms_templates (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id             VARCHAR(50) NOT NULL,
    organization_id       VARCHAR(50) NOT NULL,
    name                  VARCHAR(100) NOT NULL,
    body                  TEXT NOT NULL,
    description           TEXT,
    category              VARCHAR(50),
    variables_count       INTEGER DEFAULT 0,
    is_active             BOOLEAN DEFAULT TRUE,
    dlr_url               VARCHAR(500),
    from_number_override  VARCHAR(20),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    -- Constraints
    CONSTRAINT chk_variables_count CHECK (variables_count >= 0),
    CONSTRAINT uq_template_name UNIQUE (tenant_id, name)
);

CREATE INDEX IF NOT EXISTS idx_sms_templates_tenant ON sms_templates (tenant_id);
CREATE INDEX IF NOT EXISTS idx_sms_templates_org ON sms_templates (organization_id);
CREATE INDEX IF NOT EXISTS idx_sms_templates_name ON sms_templates (name);
CREATE INDEX IF NOT EXISTS idx_sms_templates_active ON sms_templates (tenant_id, is_active);

-- =============================================================================
-- Table: sms_campaigns
-- Campaign management for bulk SMS sending
-- =============================================================================
CREATE TABLE IF NOT EXISTS sms_campaigns (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id               VARCHAR(50) NOT NULL,
    organization_id         VARCHAR(50) NOT NULL,
    name                    VARCHAR(200) NOT NULL,
    description             TEXT,
    status                  VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    template_id             UUID,
    from_number             VARCHAR(20),
    scheduled_start         TIMESTAMPTZ,
    scheduled_end           TIMESTAMPTZ,
    total_recipients        INTEGER DEFAULT 0,
    sent_count              INTEGER DEFAULT 0,
    delivered_count         INTEGER DEFAULT 0,
    failed_count            INTEGER DEFAULT 0,
    max_messages_per_second INTEGER DEFAULT 10,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    -- Constraints
    CONSTRAINT chk_campaign_status CHECK (status IN ('DRAFT', 'SCHEDULED', 'RUNNING', 'PAUSED', 'COMPLETED', 'CANCELLED', 'FAILED')),
    CONSTRAINT chk_max_mps CHECK (max_messages_per_second > 0 AND max_messages_per_second <= 1000),
    CONSTRAINT fk_campaign_template FOREIGN KEY (template_id) REFERENCES sms_templates(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_sms_campaigns_tenant ON sms_campaigns (tenant_id);
CREATE INDEX IF NOT EXISTS idx_sms_campaigns_org ON sms_campaigns (organization_id);
CREATE INDEX IF NOT EXISTS idx_sms_campaigns_status ON sms_campaigns (status);
CREATE INDEX IF NOT EXISTS idx_sms_campaigns_schedule ON sms_campaigns (scheduled_start) WHERE status = 'SCHEDULED';
CREATE INDEX IF NOT EXISTS idx_sms_campaigns_created ON sms_campaigns (created_at DESC);

-- =============================================================================
-- Table: sms_campaign_members
-- Individual recipients within a campaign
-- =============================================================================
CREATE TABLE IF NOT EXISTS sms_campaign_members (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    campaign_id         UUID NOT NULL,
    phone_number        VARCHAR(20) NOT NULL,
    name                VARCHAR(100),
    status              VARCHAR(20) DEFAULT 'QUEUED',
    message_id          UUID,
    template_variables  TEXT,
    error_code          VARCHAR(50),
    sent_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    -- Constraints
    CONSTRAINT fk_member_campaign FOREIGN KEY (campaign_id) REFERENCES sms_campaigns(id) ON DELETE CASCADE,
    CONSTRAINT chk_member_status CHECK (status IN ('QUEUED', 'PENDING', 'SENT', 'DELIVERED', 'FAILED', 'REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_campaign_member_campaign ON sms_campaign_members (campaign_id);
CREATE INDEX IF NOT EXISTS idx_campaign_member_phone ON sms_campaign_members (phone_number);
CREATE INDEX IF NOT EXISTS idx_campaign_member_status ON sms_campaign_members (status);

-- =============================================================================
-- Table: provider_configs
-- Dynamic SMS provider configuration
-- =============================================================================
CREATE TABLE IF NOT EXISTS provider_configs (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id           VARCHAR(50),
    name                VARCHAR(100) NOT NULL,
    provider_type       VARCHAR(20) NOT NULL,
    priority            INTEGER DEFAULT 100,
    enabled             BOOLEAN DEFAULT TRUE,
    cost_per_segment    DECIMAL(10, 6) DEFAULT 0.0,
    supported_countries TEXT[] DEFAULT '{}',
    properties          JSONB DEFAULT '{}',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    -- Constraints
    CONSTRAINT chk_provider_type CHECK (provider_type IN ('smpp', 'http', 'ims', 'custom')),
    CONSTRAINT uq_provider_name UNIQUE (name, tenant_id)
);

CREATE INDEX IF NOT EXISTS idx_provider_configs_tenant ON provider_configs (tenant_id);
CREATE INDEX IF NOT EXISTS idx_provider_configs_enabled ON provider_configs (enabled);

-- =============================================================================
-- Audit trigger function for updated_at
-- =============================================================================
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_sms_messages_updated_at
    BEFORE UPDATE ON sms_messages
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_sms_templates_updated_at
    BEFORE UPDATE ON sms_templates
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_sms_campaigns_updated_at
    BEFORE UPDATE ON sms_campaigns
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_provider_configs_updated_at
    BEFORE UPDATE ON provider_configs
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- =============================================================================
-- Additional performance optimizations
-- =============================================================================

-- Auto-vacuum tuning for high-throughput tables
ALTER TABLE sms_messages SET (
    autovacuum_vacuum_scale_factor = 0.01,
    autovacuum_analyze_scale_factor = 0.005,
    autovacuum_vacuum_threshold = 10000
);

-- Grant permissions (adjust as needed)
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO sms_user;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO sms_user;
