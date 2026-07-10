ALTER TABLE pppoe_payments ADD COLUMN IF NOT EXISTS checkout_request_id VARCHAR(100);
CREATE INDEX IF NOT EXISTS idx_pppoe_payments_checkout_request_id ON pppoe_payments(checkout_request_id);
