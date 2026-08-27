-- Richer distributor shop window + hostelero-initiated interest
ALTER TABLE distributors
    ADD COLUMN commercial_description VARCHAR(1000),
    ADD COLUMN catalog_pdf_storage_key VARCHAR(80),
    ADD COLUMN catalog_pdf_original_name VARCHAR(255),
    ADD COLUMN catalog_pdf_public BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE interests
    ADD COLUMN hostelry_id UUID REFERENCES hostelries (id);

UPDATE interests i
SET hostelry_id = n.hostelry_id
FROM matches m
JOIN needs n ON n.id = m.need_id
WHERE i.match_id = m.id;

CREATE INDEX idx_interests_hostelry ON interests (hostelry_id);
