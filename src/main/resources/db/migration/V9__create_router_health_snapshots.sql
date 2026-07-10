-- V9__create_router_health_snapshots.sql
-- Internet Billing System - Telemetry & Monitoring Infrastructure

CREATE TABLE IF NOT EXISTS router_health_snapshots (
    idxno BIGSERIAL PRIMARY KEY,
    router_id BIGINT NOT NULL,                  -- References network_routers.idxno
    cpu_usage INT NOT NULL,                  -- Integer percentage (0-100)
    total_memory BIGINT NOT NULL,            -- Total RAM in bytes
    free_memory BIGINT NOT NULL,             -- Free RAM in bytes
    temperature NUMERIC(5, 2),               -- Thermal metrics in Celcius (e.g., 42.50)
    active_pppoe_sessions INT DEFAULT 0,     -- Active PPPoE counts
    active_hotspot_sessions INT DEFAULT 0,   -- Active Captive Portal counts
    uptime VARCHAR(50) NOT NULL,             -- Uptime string format from RouterOS
    latency_ms INT DEFAULT 0,                -- Ping latency over WireGuard tunnel
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_snapshot_router FOREIGN KEY (router_id) REFERENCES network_routers(idxno) ON DELETE CASCADE
);

-- Compound index to enable high-speed pagination and graphing of historical metrics
CREATE INDEX idx_snapshot_router_time ON router_health_snapshots(router_id, created_at DESC);
