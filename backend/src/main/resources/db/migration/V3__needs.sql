-- Phase 3: hostelry needs
CREATE TABLE needs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hostelry_id     UUID NOT NULL REFERENCES hostelries (id),
    category_id     UUID NOT NULL REFERENCES categories (id),
    title           VARCHAR(200),
    description     VARCHAR(2000),
    status          VARCHAR(32)  NOT NULL,
    expires_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT needs_status_check CHECK (status IN ('DRAFT', 'ACTIVE', 'CLOSED', 'EXPIRED'))
);

CREATE INDEX idx_needs_hostelry ON needs (hostelry_id);
CREATE INDEX idx_needs_status ON needs (status);
CREATE INDEX idx_needs_category ON needs (category_id);
