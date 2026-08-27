-- Phase 7: credit ledger and contact unlock
CREATE TABLE credit_packages (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(80) NOT NULL,
    credits         INTEGER     NOT NULL,
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT credit_packages_credits_positive CHECK (credits > 0)
);

CREATE TABLE credit_wallets (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    distributor_id  UUID NOT NULL UNIQUE REFERENCES distributors (id),
    balance         INTEGER     NOT NULL DEFAULT 0,
    version         BIGINT      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT credit_wallets_balance_non_negative CHECK (balance >= 0)
);

CREATE TABLE credit_transactions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wallet_id       UUID NOT NULL REFERENCES credit_wallets (id),
    type            VARCHAR(32) NOT NULL,
    amount          INTEGER     NOT NULL,
    balance_after   INTEGER     NOT NULL,
    reference       VARCHAR(120),
    match_id        UUID REFERENCES matches (id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT credit_transactions_type_check CHECK (type IN ('PURCHASE', 'UNLOCK', 'PROMO', 'ADJUSTMENT', 'GRANT')),
    CONSTRAINT credit_transactions_amount_nonzero CHECK (amount <> 0)
);

CREATE INDEX idx_credit_transactions_wallet ON credit_transactions (wallet_id, created_at DESC);

CREATE TABLE lead_unlocks (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id        UUID NOT NULL UNIQUE REFERENCES matches (id),
    distributor_id  UUID NOT NULL REFERENCES distributors (id),
    credits_spent   INTEGER     NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO credit_packages (name, credits) VALUES
    ('Starter', 10),
    ('Growth', 50),
    ('Business', 100);
