-- Ghost-business reports: distributor flags an unlocked contact; admin can refund.
ALTER TABLE credit_transactions DROP CONSTRAINT credit_transactions_type_check;
ALTER TABLE credit_transactions ADD CONSTRAINT credit_transactions_type_check
    CHECK (type IN ('PURCHASE', 'UNLOCK', 'PROMO', 'ADJUSTMENT', 'GRANT', 'REFUND'));

CREATE TABLE hostelry_reports (
    id                   UUID PRIMARY KEY,
    match_id             UUID        NOT NULL UNIQUE REFERENCES matches (id),
    unlock_id            UUID        NOT NULL REFERENCES lead_unlocks (id),
    distributor_id       UUID        NOT NULL REFERENCES distributors (id),
    hostelry_id          UUID        NOT NULL REFERENCES hostelries (id),
    reason               VARCHAR(32) NOT NULL,
    details              VARCHAR(500),
    status               VARCHAR(32) NOT NULL,
    credits_spent        INTEGER     NOT NULL,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at          TIMESTAMPTZ,
    resolved_by_user_id  UUID REFERENCES users (id),
    CONSTRAINT hostelry_reports_reason CHECK (reason IN ('GHOST', 'CLOSED', 'UNREACHABLE', 'OTHER')),
    CONSTRAINT hostelry_reports_status CHECK (status IN ('OPEN', 'ACCEPTED', 'REJECTED')),
    CONSTRAINT hostelry_reports_credits_positive CHECK (credits_spent > 0)
);

CREATE INDEX hostelry_reports_status_idx ON hostelry_reports (status, created_at DESC);
