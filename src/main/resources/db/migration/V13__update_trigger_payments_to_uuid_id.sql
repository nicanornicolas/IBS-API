-- Update trigger_payments table to use UUID ID for consistency with other entities
ALTER TABLE trigger_payments DROP CONSTRAINT trigger_payments_pkey;
ALTER TABLE trigger_payments ADD COLUMN id UUID DEFAULT gen_random_uuid();
UPDATE trigger_payments SET id = gen_random_uuid() WHERE id IS NULL;
ALTER TABLE trigger_payments DROP COLUMN idxno;
ALTER TABLE trigger_payments ADD PRIMARY KEY (id);
