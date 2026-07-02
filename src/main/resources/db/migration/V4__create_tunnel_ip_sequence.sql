-- Create sequence for allocating WireGuard tunnel IP last octets
CREATE SEQUENCE IF NOT EXISTS tunnel_ip_seq
    START WITH 4
    INCREMENT BY 1
    MINVALUE 4
    MAXVALUE 254
    CACHE 1;

-- Add comment to document the sequence purpose
COMMENT ON SEQUENCE tunnel_ip_seq IS 'Generates last octet for WireGuard tunnel IPs (starts at 4, max 254)';
