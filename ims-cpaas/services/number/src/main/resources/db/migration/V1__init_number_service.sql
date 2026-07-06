CREATE TABLE phone_numbers (
    id UUID PRIMARY KEY,
    tenant_id VARCHAR(255) NOT NULL,
    organization_id VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20) NOT NULL UNIQUE,
    formatted_number VARCHAR(20),
    country_code VARCHAR(10),
    region VARCHAR(10),
    locality VARCHAR(10),
    carrier VARCHAR(50),
    number_type VARCHAR(50),
    status VARCHAR(20) NOT NULL,
    monthly_price DECIMAL(10, 4),
    setup_price DECIMAL(10, 4),
    currency VARCHAR(3),
    provider VARCHAR(100),
    provider_reference VARCHAR(100),
    notes TEXT,
    sms_enabled BOOLEAN,
    voice_enabled BOOLEAN,
    mms_enabled BOOLEAN,
    is_toll_free BOOLEAN,
    auto_renew BOOLEAN DEFAULT TRUE,
    billing_group VARCHAR(255),
    activation_date TIMESTAMP WITH TIME ZONE,
    expiration_date TIMESTAMP WITH TIME ZONE,
    last_renewed_date TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT
);

CREATE TABLE phone_number_capabilities (
    phone_number_id UUID NOT NULL REFERENCES phone_numbers(id) ON DELETE CASCADE,
    capability VARCHAR(10) NOT NULL
);

CREATE TABLE number_orders (
    id UUID PRIMARY KEY,
    tenant_id VARCHAR(255) NOT NULL,
    organization_id VARCHAR(255) NOT NULL,
    order_reference VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(25) NOT NULL,
    quantity INTEGER NOT NULL,
    success_count INTEGER,
    failure_count INTEGER,
    total_cost DECIMAL(12, 4),
    currency VARCHAR(3),
    country_code VARCHAR(10),
    region VARCHAR(10),
    number_type VARCHAR(50),
    notes TEXT,
    created_by VARCHAR(255),
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT
);

CREATE TABLE number_order_numbers (
    order_id UUID NOT NULL REFERENCES number_orders(id) ON DELETE CASCADE,
    phone_number VARCHAR(20) NOT NULL
);

CREATE TABLE number_order_capabilities (
    order_id UUID NOT NULL REFERENCES number_orders(id) ON DELETE CASCADE,
    capability VARCHAR(10) NOT NULL
);

CREATE TABLE number_ports (
    id UUID PRIMARY KEY,
    tenant_id VARCHAR(255) NOT NULL,
    organization_id VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    port_type VARCHAR(10) NOT NULL,
    port_status VARCHAR(20) NOT NULL,
    losing_carrier VARCHAR(100),
    gaining_carrier VARCHAR(100),
    account_number VARCHAR(100),
    pin VARCHAR(100),
    authorized_name VARCHAR(200),
    service_address TEXT,
    btl TEXT,
    requested_port_date DATE,
    scheduled_date DATE,
    completed_date DATE,
    rejection_reason TEXT,
    notes TEXT,
    created_by VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT
);

CREATE TABLE number_reservations (
    id UUID PRIMARY KEY,
    tenant_id VARCHAR(255) NOT NULL,
    organization_id VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    reserved_by VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_phone_numbers_tenant ON phone_numbers(tenant_id);
CREATE INDEX idx_phone_numbers_org ON phone_numbers(organization_id);
CREATE INDEX idx_phone_numbers_number ON phone_numbers(phone_number);
CREATE INDEX idx_phone_numbers_status ON phone_numbers(status);
CREATE INDEX idx_phone_numbers_tenant_status ON phone_numbers(tenant_id, status);
CREATE INDEX idx_phone_numbers_country ON phone_numbers(country_code);
CREATE INDEX idx_phone_numbers_region ON phone_numbers(region);
CREATE INDEX idx_pnc_number_id ON phone_number_capabilities(phone_number_id);
CREATE INDEX idx_number_orders_tenant ON number_orders(tenant_id);
CREATE INDEX idx_number_orders_org ON number_orders(organization_id);
CREATE INDEX idx_number_orders_status ON number_orders(status);
CREATE INDEX idx_number_orders_tenant_status ON number_orders(tenant_id, status);
CREATE INDEX idx_non_order_id ON number_order_numbers(order_id);
CREATE INDEX idx_noc_order_id ON number_order_capabilities(order_id);
CREATE INDEX idx_number_ports_tenant ON number_ports(tenant_id);
CREATE INDEX idx_number_ports_org ON number_ports(organization_id);
CREATE INDEX idx_number_ports_number ON number_ports(phone_number);
CREATE INDEX idx_number_ports_status ON number_ports(port_status);
CREATE INDEX idx_number_ports_type ON number_ports(port_type);
CREATE INDEX idx_nr_tenant ON number_reservations(tenant_id);
CREATE INDEX idx_nr_org ON number_reservations(organization_id);
CREATE INDEX idx_nr_number ON number_reservations(phone_number);
CREATE INDEX idx_nr_expires ON number_reservations(expires_at);
CREATE INDEX idx_nr_status ON number_reservations(status);
