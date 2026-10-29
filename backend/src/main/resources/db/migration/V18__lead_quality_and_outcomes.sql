-- Lead qualification on needs and deal outcomes on accepted connections.
ALTER TABLE needs
    ADD COLUMN IF NOT EXISTS urgency VARCHAR(32),
    ADD COLUMN IF NOT EXISTS monthly_spend VARCHAR(32),
    ADD COLUMN IF NOT EXISTS switch_reason VARCHAR(32);

ALTER TABLE needs
    ADD CONSTRAINT needs_urgency_check
        CHECK (urgency IS NULL OR urgency IN ('NOW', 'THIS_MONTH', 'EXPLORING')),
    ADD CONSTRAINT needs_monthly_spend_check
        CHECK (monthly_spend IS NULL OR monthly_spend IN ('UNDER_300', 'FROM_300_TO_1000', 'FROM_1000_TO_3000', 'OVER_3000')),
    ADD CONSTRAINT needs_switch_reason_check
        CHECK (switch_reason IS NULL OR switch_reason IN ('NEW_OPENING', 'PRICE', 'SERVICE', 'MORE_OPTIONS', 'OTHER'));

ALTER TABLE matches
    ADD COLUMN IF NOT EXISTS outcome VARCHAR(16),
    ADD COLUMN IF NOT EXISTS outcome_at TIMESTAMPTZ;

ALTER TABLE matches
    ADD CONSTRAINT matches_outcome_check CHECK (outcome IS NULL OR outcome IN ('WON', 'LOST'));
