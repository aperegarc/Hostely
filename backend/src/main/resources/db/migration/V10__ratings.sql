CREATE TABLE ratings (
    id              UUID PRIMARY KEY,
    match_id        UUID NOT NULL REFERENCES matches (id),
    rater_user_id   UUID NOT NULL REFERENCES users (id),
    subject_type    VARCHAR(32) NOT NULL,
    subject_id      UUID NOT NULL,
    score           SMALLINT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ratings_score_range CHECK (score BETWEEN 1 AND 5),
    CONSTRAINT ratings_subject_type CHECK (subject_type IN ('HOSTELRY', 'DISTRIBUTOR')),
    CONSTRAINT ratings_match_rater_unique UNIQUE (match_id, rater_user_id),
    CONSTRAINT ratings_match_subject_unique UNIQUE (match_id, subject_type)
);

CREATE INDEX ratings_subject_idx ON ratings (subject_type, subject_id);
