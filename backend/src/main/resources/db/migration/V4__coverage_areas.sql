-- Phase 4: distributor coverage polygons
CREATE TABLE coverage_areas (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    distributor_id  UUID NOT NULL REFERENCES distributors (id) ON DELETE CASCADE,
    name            VARCHAR(200) NOT NULL,
    geom            geometry(Polygon, 4326) NOT NULL,
    area_km2        DOUBLE PRECISION NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT coverage_areas_area_positive CHECK (area_km2 > 0)
);

CREATE INDEX idx_coverage_areas_geom ON coverage_areas USING GIST (geom);
CREATE INDEX idx_coverage_areas_distributor ON coverage_areas (distributor_id);
