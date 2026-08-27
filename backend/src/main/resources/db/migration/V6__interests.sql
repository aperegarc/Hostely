-- Phase 6: distributor interest (does not reveal hostelry PII)
CREATE TABLE interests (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id        UUID NOT NULL UNIQUE REFERENCES matches (id),
    distributor_id  UUID NOT NULL REFERENCES distributors (id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_interests_distributor ON interests (distributor_id);
