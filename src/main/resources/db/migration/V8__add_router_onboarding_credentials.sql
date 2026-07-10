-- V8__add_router_onboarding_credentials.sql
-- Sprint 3.2: Router Onboarding - Add credential storage to network_routers

ALTER TABLE network_routers
ADD COLUMN IF NOT EXISTS router_username VARCHAR(100),
ADD COLUMN IF NOT EXISTS router_password TEXT;