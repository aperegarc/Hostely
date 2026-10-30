-- Delivery terms a hostelero can compare before knowing who the distributor is.
ALTER TABLE distributors
    ADD COLUMN IF NOT EXISTS delivery_days VARCHAR(64),
    ADD COLUMN IF NOT EXISTS min_order_euros INTEGER,
    ADD COLUMN IF NOT EXISTS lead_time VARCHAR(16);

ALTER TABLE distributors
    ADD CONSTRAINT distributors_min_order_check
        CHECK (min_order_euros IS NULL OR min_order_euros BETWEEN 0 AND 100000),
    ADD CONSTRAINT distributors_lead_time_check
        CHECK (lead_time IS NULL OR lead_time IN ('SAME_DAY', 'NEXT_DAY', 'TWO_THREE_DAYS', 'WEEKLY'));
