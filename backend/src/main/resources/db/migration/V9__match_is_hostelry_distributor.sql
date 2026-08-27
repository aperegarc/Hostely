-- A match is one commercial relationship: hostelero × distributor.
-- Compatible needs hang off the match; unlocking pays once for the contact.
ALTER TABLE matches
    ADD COLUMN hostelry_id UUID REFERENCES hostelries (id);

UPDATE matches m
SET hostelry_id = n.hostelry_id
FROM needs n
WHERE n.id = m.need_id;

ALTER TABLE matches
    ALTER COLUMN hostelry_id SET NOT NULL;

CREATE TABLE match_needs (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id          UUID NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    need_id           UUID NOT NULL REFERENCES needs (id),
    coverage_area_id  UUID REFERENCES coverage_areas (id),
    CONSTRAINT match_needs_match_need_unique UNIQUE (match_id, need_id)
);

CREATE INDEX idx_match_needs_need ON match_needs (need_id);

INSERT INTO match_needs (match_id, need_id, coverage_area_id)
SELECT id, need_id, coverage_area_id
FROM matches;

CREATE TABLE match_keepers AS
SELECT DISTINCT ON (hostelry_id, distributor_id)
       id AS keeper_id,
       hostelry_id,
       distributor_id
FROM matches
ORDER BY hostelry_id, distributor_id,
         CASE status
             WHEN 'UNLOCKED' THEN 1
             WHEN 'CONTACTED' THEN 2
             WHEN 'INTERESTED' THEN 3
             WHEN 'OPEN' THEN 4
             ELSE 5
         END,
         created_at ASC;

UPDATE match_needs mn
SET match_id = k.keeper_id
FROM matches m
JOIN match_keepers k
  ON k.hostelry_id = m.hostelry_id
 AND k.distributor_id = m.distributor_id
WHERE mn.match_id = m.id
  AND m.id <> k.keeper_id;

DELETE FROM interests i
USING matches m
JOIN match_keepers k
  ON k.hostelry_id = m.hostelry_id
 AND k.distributor_id = m.distributor_id
WHERE i.match_id = m.id
  AND m.id <> k.keeper_id
  AND EXISTS (SELECT 1 FROM interests x WHERE x.match_id = k.keeper_id);

UPDATE interests i
SET match_id = k.keeper_id
FROM matches m
JOIN match_keepers k
  ON k.hostelry_id = m.hostelry_id
 AND k.distributor_id = m.distributor_id
WHERE i.match_id = m.id
  AND m.id <> k.keeper_id;

DELETE FROM lead_unlocks lu
USING matches m
JOIN match_keepers k
  ON k.hostelry_id = m.hostelry_id
 AND k.distributor_id = m.distributor_id
WHERE lu.match_id = m.id
  AND m.id <> k.keeper_id
  AND EXISTS (SELECT 1 FROM lead_unlocks x WHERE x.match_id = k.keeper_id);

UPDATE lead_unlocks lu
SET match_id = k.keeper_id
FROM matches m
JOIN match_keepers k
  ON k.hostelry_id = m.hostelry_id
 AND k.distributor_id = m.distributor_id
WHERE lu.match_id = m.id
  AND m.id <> k.keeper_id;

UPDATE credit_transactions tx
SET match_id = k.keeper_id
FROM matches m
JOIN match_keepers k
  ON k.hostelry_id = m.hostelry_id
 AND k.distributor_id = m.distributor_id
WHERE tx.match_id = m.id
  AND m.id <> k.keeper_id;

DELETE FROM matches
WHERE id NOT IN (SELECT keeper_id FROM match_keepers);

DROP TABLE match_keepers;

ALTER TABLE matches DROP CONSTRAINT matches_need_distributor_unique;
DROP INDEX IF EXISTS idx_matches_need;
ALTER TABLE matches DROP COLUMN need_id;
ALTER TABLE matches ADD CONSTRAINT matches_hostelry_distributor_unique UNIQUE (hostelry_id, distributor_id);
CREATE INDEX idx_matches_hostelry ON matches (hostelry_id);
