-- Instagram-like hostelery profile + paid shop-window promotions (not connection unlocks).
ALTER TABLE hostelries
    ADD COLUMN bio VARCHAR(280),
    ADD COLUMN avatar_storage_key VARCHAR(80),
    ADD COLUMN cover_storage_key VARCHAR(80);

CREATE TABLE hostelry_photos (
    id           UUID PRIMARY KEY,
    hostelry_id  UUID        NOT NULL REFERENCES hostelries (id) ON DELETE CASCADE,
    storage_key  VARCHAR(80) NOT NULL,
    sort_order   SMALLINT    NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX hostelry_photos_hostelry_idx ON hostelry_photos (hostelry_id, sort_order);

CREATE TABLE promotions (
    id                  UUID PRIMARY KEY,
    distributor_id      UUID         NOT NULL REFERENCES distributors (id),
    category_id         UUID         REFERENCES categories (id),
    headline            VARCHAR(80)  NOT NULL,
    body                VARCHAR(280),
    image_storage_key   VARCHAR(80),
    status              VARCHAR(32)  NOT NULL,
    starts_at           TIMESTAMPTZ  NOT NULL,
    ends_at             TIMESTAMPTZ  NOT NULL,
    credits_spent       INTEGER      NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT promotions_status_check CHECK (status IN ('ACTIVE', 'PAUSED')),
    CONSTRAINT promotions_credits_positive CHECK (credits_spent > 0)
);

CREATE INDEX promotions_distributor_idx ON promotions (distributor_id, created_at DESC);
CREATE INDEX promotions_active_idx ON promotions (status, ends_at);
