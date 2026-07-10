-- V7__infrastructure_hierarchy.sql
-- Internet Billing System - Infrastructure Foundation

-- 1. Create Regions Table
CREATE TABLE IF NOT EXISTS regions (
    idxno BIGSERIAL PRIMARY KEY,
    region_code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 2. Create Locations Table
CREATE TABLE IF NOT EXISTS locations (
    idxno BIGSERIAL PRIMARY KEY,
    region_idxno BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    latitude NUMERIC(10, 6),
    longitude NUMERIC(10, 6),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_location_region FOREIGN KEY (region_idxno) REFERENCES regions(idxno) ON DELETE RESTRICT
);

-- Create index for quick relational scanning
CREATE INDEX idx_location_region ON locations(region_idxno);

-- 3. Create Stations (POP) Table
CREATE TABLE IF NOT EXISTS stations (
    idxno BIGSERIAL PRIMARY KEY,
    location_idxno BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    power_type VARCHAR(50) DEFAULT 'GRID',
    backhaul_type VARCHAR(50) DEFAULT 'FIBER',
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_station_location FOREIGN KEY (location_idxno) REFERENCES locations(idxno) ON DELETE RESTRICT
);

CREATE INDEX idx_station_location ON stations(location_idxno);

-- 4. Alter Existing network_routers Table to Link to Stations
ALTER TABLE network_routers
ADD COLUMN IF NOT EXISTS station_idxno BIGINT,
ADD CONSTRAINT fk_router_station FOREIGN KEY (station_idxno) REFERENCES stations(idxno) ON DELETE SET NULL;

CREATE INDEX idx_router_station ON network_routers(station_idxno);
