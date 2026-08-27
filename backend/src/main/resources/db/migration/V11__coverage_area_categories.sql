CREATE TABLE coverage_area_categories (
    coverage_area_id UUID NOT NULL REFERENCES coverage_areas (id) ON DELETE CASCADE,
    category_id      UUID NOT NULL REFERENCES categories (id),
    PRIMARY KEY (coverage_area_id, category_id)
);

INSERT INTO coverage_area_categories (coverage_area_id, category_id)
SELECT ca.id, dc.category_id
FROM coverage_areas ca
JOIN distributor_categories dc ON dc.distributor_id = ca.distributor_id;
