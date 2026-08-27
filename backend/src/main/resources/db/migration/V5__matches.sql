-- Phase 5: persisted matches
CREATE TABLE matches (
    id                                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    need_id                             UUID NOT NULL REFERENCES needs (id),
    distributor_id                      UUID NOT NULL REFERENCES distributors (id),
    coverage_area_id                    UUID REFERENCES coverage_areas (id),
    status                              VARCHAR(32) NOT NULL,
    matched_on_location                 BOOLEAN NOT NULL DEFAULT TRUE,
    matched_on_category                 BOOLEAN NOT NULL DEFAULT TRUE,
    matched_on_establishment_type       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at                          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT matches_need_distributor_unique UNIQUE (need_id, distributor_id),
    CONSTRAINT matches_status_check CHECK (status IN ('OPEN', 'INTERESTED', 'UNLOCKED', 'CONTACTED', 'CLOSED'))
);

CREATE INDEX idx_matches_distributor_status ON matches (distributor_id, status);
CREATE INDEX idx_matches_need ON matches (need_id);
