-- Consolidated Database Migration Script (Idempotent Version)
-- Generated: 2026-07-27
-- Purpose: Complete database schema that handles existing tables gracefully
-- Execute with: psql -U username -d database_name -f consolidated_migration_idempotent.sql
-- Or run in pgAdmin (execute as a single script)

-- ============================================================================
-- INITIAL SETUP
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ============================================================================
-- SEQUENCES (CREATE IF NOT EXISTS)
-- ============================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_sequences WHERE sequencename = 'net_packages_idxno_seq') THEN
        CREATE SEQUENCE net_packages_idxno_seq;
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM pg_sequences WHERE sequencename = 'customers_idxno_seq') THEN
        CREATE SEQUENCE customers_idxno_seq START WITH 1 INCREMENT BY 1;
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM pg_sequences WHERE sequencename = 'customer_devices_idxno_seq') THEN
        CREATE SEQUENCE customer_devices_idxno_seq;
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM pg_sequences WHERE sequencename = 'tunnel_ip_seq') THEN
        CREATE SEQUENCE tunnel_ip_seq START WITH 4 INCREMENT BY 1 MINVALUE 4 MAXVALUE 65534 CACHE 1;
    END IF;
END
$$;

-- ============================================================================
-- CREATE TABLES (WITHOUT CONSTRAINTS FIRST)
-- ============================================================================

-- net_packages
CREATE TABLE IF NOT EXISTS net_packages (
    idxno BIGINT NOT NULL DEFAULT nextval('net_packages_idxno_seq'),
    package_name VARCHAR(150) NOT NULL,
    price NUMERIC(10,2) NOT NULL,
    package_category VARCHAR(50),
    validity_type VARCHAR(20),
    validity_value INTEGER,
    bandwidth_type VARCHAR(50),
    active_status BOOLEAN DEFAULT TRUE,
    speed_download INTEGER,
    speed_upload INTEGER,
    enable_burst BOOLEAN DEFAULT FALSE,
    rate_limit VARCHAR(50),
    burst_limit VARCHAR(50),
    burst_threshold VARCHAR(50),
    burst_time VARCHAR(50),
    date_created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    approved_by VARCHAR(100),
    is_approved BOOLEAN DEFAULT FALSE
);

-- Add primary key if not exists
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'net_packages_pkey') THEN
        ALTER TABLE net_packages ADD PRIMARY KEY (idxno);
    END IF;
END
$$;

-- otp_tokens
CREATE TABLE IF NOT EXISTS otp_tokens (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    otp VARCHAR(10) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_otp_email ON otp_tokens (email);

-- notification_providers
CREATE TABLE IF NOT EXISTS notification_providers (
    idxno BIGSERIAL PRIMARY KEY,
    channel VARCHAR(20) NOT NULL,
    provider_name VARCHAR(100) NOT NULL,
    api_url TEXT,
    api_key TEXT,
    api_secret TEXT,
    sender_id VARCHAR(100),
    from_email VARCHAR(150),
    from_name VARCHAR(150) UNIQUE,
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_notification_providers_from_email') THEN
        ALTER TABLE notification_providers ADD CONSTRAINT uq_notification_providers_from_email UNIQUE (from_email);
    END IF;
END
$$;

-- customers
CREATE TABLE IF NOT EXISTS customers (
    idxno BIGINT NOT NULL DEFAULT nextval('customers_idxno_seq'),
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    firstname VARCHAR(50) NOT NULL,
    lname VARCHAR(50) NOT NULL,
    email VARCHAR(100) UNIQUE,
    phone_number VARCHAR(20) UNIQUE,
    is_active BOOLEAN DEFAULT TRUE,
    datecreated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    acno VARCHAR(100),
    accesspoint VARCHAR(50),
    ip VARCHAR(255) NOT NULL,
    custtype VARCHAR(50) NOT NULL,
    issub_active BOOLEAN DEFAULT TRUE,
    can_login BOOLEAN DEFAULT TRUE,
    role VARCHAR(20) NOT NULL,
    lastactivedate TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    role_id VARCHAR(50)
);

-- Add columns if they don't exist
ALTER TABLE customers ADD COLUMN IF NOT EXISTS "fullName" VARCHAR(150);
ALTER TABLE customers ADD COLUMN IF NOT EXISTS "package" VARCHAR(255);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'customers_pkey') THEN
        ALTER TABLE customers ADD PRIMARY KEY (idxno);
    END IF;
END
$$;

-- trigger_payments (add missing columns without changing PK)
DO $$
BEGIN
    -- Check if trigger_payments table exists
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'trigger_payments' AND table_schema = 'public') THEN
        -- Add missing columns if they don't exist
        ALTER TABLE trigger_payments ADD COLUMN IF NOT EXISTS id UUID DEFAULT gen_random_uuid();
        ALTER TABLE trigger_payments ADD COLUMN IF NOT EXISTS checkout_request_id VARCHAR(100);
        ALTER TABLE trigger_payments ADD COLUMN IF NOT EXISTS mpesa_receipt VARCHAR(100);
        ALTER TABLE trigger_payments ADD COLUMN IF NOT EXISTS status VARCHAR(50) DEFAULT 'PENDING';
        
        -- Set id values for existing rows that have NULL id
        UPDATE trigger_payments SET id = gen_random_uuid() WHERE id IS NULL;
    ELSE
        -- Table doesn't exist, create it with new schema
        CREATE TABLE trigger_payments (
            id UUID DEFAULT gen_random_uuid(),
            package_id INTEGER,
            package_uuid UUID,
            datecreated TIMESTAMP,
            paymentmode VARCHAR(50),
            customer_number VARCHAR(100),
            issuccessfull BOOLEAN,
            voucher_code VARCHAR(20),
            checkout_request_id VARCHAR(100),
            mpesa_receipt VARCHAR(100),
            status VARCHAR(50) DEFAULT 'PENDING'
        );
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_trigger_payments_checkout_request_id ON trigger_payments(checkout_request_id);
CREATE INDEX IF NOT EXISTS idx_trigger_payments_mpesa_receipt ON trigger_payments(mpesa_receipt);

-- network_routers
CREATE TABLE IF NOT EXISTS network_routers (
    idxno BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    ip_address VARCHAR(255) NOT NULL,
    mac_address VARCHAR(255),
    router_type VARCHAR(255),
    location VARCHAR(255),
    status BOOLEAN,
    last_online TIMESTAMP,
    uptime VARCHAR(255),
    firmware_version VARCHAR(255),
    model VARCHAR(255),
    serial_number VARCHAR(255),
    capacity INTEGER,
    current_load INTEGER,
    parent_mikrotik_id UUID,
    connection_type VARCHAR(255),
    interface_uplink VARCHAR(255),
    latitude NUMERIC(10, 6),
    longitude NUMERIC(10, 6),
    installation_date TIMESTAMP,
    last_maintenance TIMESTAMP,
    notes TEXT,
    date_added TIMESTAMP,
    parent_router_id BIGINT,
    hierarchy_level INTEGER,
    root_router_id BIGINT,
    path TEXT,
    uplink_router_port VARCHAR(255),
    downstream_count INTEGER,
    is_gateway BOOLEAN,
    management_ip VARCHAR(255),
    management_vlan INTEGER,
    last_discovered_at TIMESTAMP,
    discovery_status VARCHAR(255),
    authentication_status VARCHAR(255),
    api_port INTEGER,
    ssh_port INTEGER,
    snmp_enabled BOOLEAN,
    wireguard_enabled BOOLEAN,
    parent_interface VARCHAR(255),
    topology_group VARCHAR(255),
    node_status VARCHAR(255),
    auto_discovered BOOLEAN,
    credential_id BIGINT,
    station_idxno BIGINT,
    router_username VARCHAR(255),
    router_password VARCHAR(255),
    pppoe_enabled BOOLEAN,
    hotspot_enabled BOOLEAN
);

-- regions
CREATE TABLE IF NOT EXISTS regions (
    idxno BIGSERIAL PRIMARY KEY,
    region_code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- locations
CREATE TABLE IF NOT EXISTS locations (
    idxno BIGSERIAL PRIMARY KEY,
    region_idxno BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    latitude NUMERIC(10, 6),
    longitude NUMERIC(10, 6),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Add foreign key if not exists
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_location_region') THEN
        ALTER TABLE locations ADD CONSTRAINT fk_location_region FOREIGN KEY (region_idxno) REFERENCES regions(idxno) ON DELETE RESTRICT;
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_location_region ON locations(region_idxno);

-- stations
CREATE TABLE IF NOT EXISTS stations (
    idxno BIGSERIAL PRIMARY KEY,
    location_idxno BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    power_type VARCHAR(50) DEFAULT 'GRID',
    backhaul_type VARCHAR(50) DEFAULT 'FIBER',
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_station_location') THEN
        ALTER TABLE stations ADD CONSTRAINT fk_station_location FOREIGN KEY (location_idxno) REFERENCES locations(idxno) ON DELETE RESTRICT;
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_station_location ON stations(location_idxno);

-- Add station_idxno to network_routers if not exists
ALTER TABLE network_routers ADD COLUMN IF NOT EXISTS station_idxno BIGINT;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_router_station') THEN
        ALTER TABLE network_routers ADD CONSTRAINT fk_router_station FOREIGN KEY (station_idxno) REFERENCES stations(idxno) ON DELETE SET NULL;
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_router_station ON network_routers(station_idxno);

-- router_health_snapshots
CREATE TABLE IF NOT EXISTS router_health_snapshots (
    idxno BIGSERIAL PRIMARY KEY,
    router_id BIGINT NOT NULL,
    cpu_usage INT NOT NULL,
    total_memory BIGINT NOT NULL,
    free_memory BIGINT NOT NULL,
    temperature NUMERIC(5, 2),
    active_pppoe_sessions INT DEFAULT 0,
    active_hotspot_sessions INT DEFAULT 0,
    uptime VARCHAR(50) NOT NULL,
    latency_ms INT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_snapshot_router') THEN
        ALTER TABLE router_health_snapshots ADD CONSTRAINT fk_snapshot_router FOREIGN KEY (router_id) REFERENCES network_routers(idxno) ON DELETE CASCADE;
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_snapshot_router_time ON router_health_snapshots(router_id, created_at DESC);

-- Add VPN columns if not exist
ALTER TABLE network_routers ADD COLUMN IF NOT EXISTS vpn_ip VARCHAR(50);
ALTER TABLE network_routers ADD COLUMN IF NOT EXISTS wireguard_public_key VARCHAR(100);

-- network_device
CREATE TABLE IF NOT EXISTS network_device (
    id UUID DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    ip_address VARCHAR(100) NOT NULL,
    port INTEGER,
    device_type VARCHAR(20),
    username VARCHAR(100),
    password TEXT,
    snmp_community VARCHAR(100),
    snmp_version VARCHAR(10),
    site VARCHAR(100),
    region VARCHAR(100),
    location VARCHAR(100),
    active BOOLEAN DEFAULT TRUE,
    online BOOLEAN DEFAULT FALSE,
    last_checked_at TIMESTAMP,
    last_seen_at TIMESTAMP,
    cpu_load VARCHAR(10),
    uptime VARCHAR(50),
    max_sessions INTEGER,
    current_sessions INTEGER,
    description TEXT,
    created_at TIMESTAMP,
    vpn_ip VARCHAR(50),
    wireguard_public_key VARCHAR(100) UNIQUE,
    wireguard_status VARCHAR(20),
    hotspot_subnet VARCHAR(20),
    jsonrecord TEXT,
    last_status_update TIMESTAMP
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'network_device_pkey') THEN
        ALTER TABLE network_device ADD PRIMARY KEY (id);
    END IF;
END
$$;

-- pppoe_payments
CREATE TABLE IF NOT EXISTS pppoe_payments (
    id UUID DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL,
    phone_number VARCHAR(20),
    mpesa_receipt VARCHAR(100) UNIQUE,
    checkout_request_id VARCHAR(100),
    amount NUMERIC(19, 2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'pppoe_payments_pkey') THEN
        ALTER TABLE pppoe_payments ADD PRIMARY KEY (id);
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_pppoe_payments_checkout_request_id ON pppoe_payments(checkout_request_id);

-- hotspot_session
CREATE TABLE IF NOT EXISTS hotspot_session (
    id BIGSERIAL PRIMARY KEY,
    device_id UUID NOT NULL,
    mac_address VARCHAR(50) NOT NULL,
    ip_address VARCHAR(50),
    client_phone VARCHAR(20) NOT NULL,
    payer_phone VARCHAR(20) NOT NULL,
    mpesa_reference VARCHAR(100),
    voucher_code VARCHAR(20),
    amount_paid NUMERIC(10, 2),
    package_id BIGINT,
    package_name VARCHAR(100),
    bandwidth_profile VARCHAR(100),
    duration_hours INTEGER,
    session_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    ended_at TIMESTAMP,
    session_timeout BIGINT,
    payment_id UUID,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_hotspot_session_device') THEN
        ALTER TABLE hotspot_session ADD CONSTRAINT fk_hotspot_session_device FOREIGN KEY (device_id) REFERENCES network_device(id) ON DELETE CASCADE;
    END IF;
END
$$;

-- expenses
CREATE TABLE IF NOT EXISTS expenses (
    id BIGSERIAL PRIMARY KEY,
    category VARCHAR(50) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    description TEXT,
    expense_date DATE NOT NULL,
    created_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_expenses_date ON expenses(expense_date);
CREATE INDEX IF NOT EXISTS idx_expenses_category ON expenses(category);

-- statements
DO $$
BEGIN
    -- Check if statements table exists
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'statements' AND table_schema = 'public') THEN
        -- Table exists, add missing columns if needed
        ALTER TABLE statements ADD COLUMN IF NOT EXISTS statement_date DATE;
        ALTER TABLE statements ADD COLUMN IF NOT EXISTS start_date DATE;
        ALTER TABLE statements ADD COLUMN IF NOT EXISTS end_date DATE;
        ALTER TABLE statements ADD COLUMN IF NOT EXISTS total_amount DECIMAL(19, 2);
        ALTER TABLE statements ADD COLUMN IF NOT EXISTS pdf_url VARCHAR(500);
        ALTER TABLE statements ADD COLUMN IF NOT EXISTS generated_at TIMESTAMP;
    ELSE
        -- Table doesn't exist, create it
        CREATE TABLE statements (
            id BIGSERIAL PRIMARY KEY,
            customer_id BIGINT NOT NULL,
            statement_date DATE,
            start_date DATE,
            end_date DATE,
            total_amount DECIMAL(19, 2),
            pdf_url VARCHAR(500),
            generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        );
    END IF;
END
$$;

-- Create indexes only if columns exist
DO $$
BEGIN
    -- Check if customer_id column exists
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'statements' AND column_name = 'customer_id') THEN
        CREATE INDEX IF NOT EXISTS idx_statements_customer ON statements(customer_id);
    END IF;
    
    -- Check if statement_date column exists
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'statements' AND column_name = 'statement_date') THEN
        CREATE INDEX IF NOT EXISTS idx_statements_date ON statements(statement_date);
    END IF;
END
$$;

-- customer_devices
CREATE TABLE IF NOT EXISTS customer_devices (
    idxno BIGINT NOT NULL DEFAULT nextval('customer_devices_idxno_seq'),
    customer_idxno BIGINT NOT NULL,
    mac_address VARCHAR(17) NOT NULL,
    device_name VARCHAR(100) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'pk_customer_devices') THEN
        ALTER TABLE customer_devices ADD CONSTRAINT pk_customer_devices PRIMARY KEY (idxno);
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_customer_devices_customer') THEN
        ALTER TABLE customer_devices ADD CONSTRAINT fk_customer_devices_customer FOREIGN KEY (customer_idxno) REFERENCES customers(idxno);
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_customer_devices_mac_address') THEN
        ALTER TABLE customer_devices ADD CONSTRAINT uq_customer_devices_mac_address UNIQUE (mac_address);
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_customer_devices_status') THEN
        ALTER TABLE customer_devices ADD CONSTRAINT ck_customer_devices_status CHECK (status IN ('ACTIVE', 'DISABLED'));
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_customer_devices_mac_address') THEN
        ALTER TABLE customer_devices ADD CONSTRAINT ck_customer_devices_mac_address CHECK (mac_address ~ '^[0-9A-F]{2}(:[0-9A-F]{2}){5}$');
    END IF;
END
$$;

ALTER SEQUENCE customer_devices_idxno_seq OWNED BY customer_devices.idxno;

CREATE INDEX IF NOT EXISTS idx_customer_devices_customer_idxno ON customer_devices (customer_idxno);
CREATE INDEX IF NOT EXISTS idx_customer_devices_status ON customer_devices (status);

-- ============================================================================
-- FINAL UPDATES
-- ============================================================================

-- Update tunnel_ip_seq maxvalue
ALTER SEQUENCE tunnel_ip_seq MAXVALUE 65534;

-- Add comments (wrapped in DO blocks)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='customers' AND column_name='fullName') THEN
        COMMENT ON COLUMN customers."fullName" IS 'Computed full name (firstname + lname), read-only';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='customers' AND column_name='package') THEN
        COMMENT ON COLUMN customers."package" IS 'Name of the assigned PPPoE package';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='customers' AND column_name='idxno') THEN
        COMMENT ON COLUMN customers.idxno IS 'Primary key, generated from customers_idxno_seq';
    END IF;
END
$$;

COMMENT ON SEQUENCE tunnel_ip_seq IS 'Generates sequential IDs for WireGuard tunnel IPs in 10.8.0.0/16 range (max 65534)';

-- ============================================================================
-- COMPLETION MESSAGE
-- ============================================================================

SELECT 'Consolidated migration completed successfully!' AS status;
