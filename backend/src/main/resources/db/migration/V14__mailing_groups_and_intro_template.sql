-- Editable introduction email + mailing groups of connected businesses.
ALTER TABLE distributors
    ADD COLUMN intro_subject VARCHAR(200),
    ADD COLUMN intro_body    TEXT;

CREATE TABLE mailing_groups (
    id             UUID PRIMARY KEY,
    distributor_id UUID         NOT NULL REFERENCES distributors (id) ON DELETE CASCADE,
    name           VARCHAR(120) NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT mailing_groups_name_unique UNIQUE (distributor_id, name)
);

CREATE INDEX mailing_groups_distributor_idx ON mailing_groups (distributor_id, name);

CREATE TABLE mailing_group_members (
    group_id UUID NOT NULL REFERENCES mailing_groups (id) ON DELETE CASCADE,
    match_id UUID NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    PRIMARY KEY (group_id, match_id)
);

CREATE INDEX mailing_group_members_match_idx ON mailing_group_members (match_id);
