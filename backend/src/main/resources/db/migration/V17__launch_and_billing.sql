-- Launch-region ops, purchase tracking, interest reminders, pack prices.
ALTER TABLE credit_packages
    ADD COLUMN IF NOT EXISTS price_cents INTEGER NOT NULL DEFAULT 0;

UPDATE credit_packages SET price_cents = 2900 WHERE name = 'Starter' AND price_cents = 0;
UPDATE credit_packages SET price_cents = 9900 WHERE name = 'Growth' AND price_cents = 0;
UPDATE credit_packages SET price_cents = 19900 WHERE name = 'Business' AND price_cents = 0;

ALTER TABLE matches
    ADD COLUMN IF NOT EXISTS interest_reminder_sent_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS credit_purchases (
    id                  UUID PRIMARY KEY,
    distributor_id      UUID         NOT NULL REFERENCES distributors (id),
    package_id          UUID         NOT NULL REFERENCES credit_packages (id),
    stripe_session_id   VARCHAR(255) NOT NULL UNIQUE,
    status              VARCHAR(32)  NOT NULL,
    credits             INTEGER      NOT NULL,
    amount_cents        INTEGER      NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    paid_at             TIMESTAMPTZ,
    CONSTRAINT credit_purchases_status_check CHECK (status IN ('PENDING', 'PAID', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_credit_purchases_distributor ON credit_purchases (distributor_id, created_at DESC);
