-- Update hotspot_session.payment_id from INTEGER to UUID to match TriggerPayment's new UUID ID
ALTER TABLE hotspot_session DROP COLUMN payment_id;
ALTER TABLE hotspot_session ADD COLUMN payment_id UUID;
