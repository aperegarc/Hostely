-- Concrete order data on needs, so a distributor can size the deal before paying for the contact.
ALTER TABLE needs
    ADD COLUMN IF NOT EXISTS volume_amount INTEGER,
    ADD COLUMN IF NOT EXISTS volume_unit VARCHAR(16),
    ADD COLUMN IF NOT EXISTS delivery_frequency VARCHAR(16),
    ADD COLUMN IF NOT EXISTS products VARCHAR(300);

ALTER TABLE needs
    ADD CONSTRAINT needs_volume_amount_check
        CHECK (volume_amount IS NULL OR volume_amount BETWEEN 1 AND 100000),
    ADD CONSTRAINT needs_volume_unit_check
        CHECK (volume_unit IS NULL OR volume_unit IN ('KG', 'LITERS', 'UNITS', 'BOXES', 'KEGS')),
    ADD CONSTRAINT needs_volume_pair_check
        CHECK ((volume_amount IS NULL) = (volume_unit IS NULL)),
    ADD CONSTRAINT needs_delivery_frequency_check
        CHECK (delivery_frequency IS NULL OR delivery_frequency IN ('DAILY', 'TWICE_WEEK', 'WEEKLY', 'BIWEEKLY', 'MONTHLY'));
