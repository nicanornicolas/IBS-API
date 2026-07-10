-- Upgrade tunnel_ip_seq from /24 (max 254) to /16 (max 65534) to support
-- the 10.8.0.0/16 WireGuard subnet for ISP-scale router provisioning
ALTER SEQUENCE tunnel_ip_seq MAXVALUE 65534;

COMMENT ON SEQUENCE tunnel_ip_seq IS 'Generates sequential IDs for WireGuard tunnel IPs in 10.8.0.0/16 range (max 65534)';

-- Add WireGuard VPN tracking columns to network_routers
ALTER TABLE network_routers ADD COLUMN IF NOT EXISTS vpn_ip VARCHAR(50);
ALTER TABLE network_routers ADD COLUMN IF NOT EXISTS wireguard_public_key VARCHAR(100);
