-- Read-only checks for Module 5. Select ims_db locally or the correct cloud database.
-- Back up data before startup and before pushing to Render.
-- BEFORE starting the updated backend:
DESCRIBE subzones;
SHOW INDEX FROM subzones;
SELECT z.id,z.name,z.brand_id,b.brand_id AS numeric_brand_id,b.name AS existing_brand_name
FROM subzones z LEFT JOIN brands b ON z.brand_id=b.id;

-- AFTER starting and inspecting Hibernate DDL logs:
DESCRIBE subzones;
SHOW INDEX FROM subzones;
SHOW CREATE TABLE subzones;
SELECT z.zone_id,z.zone_name,z.brand_id,b.brand_id AS numeric_brand_id,
       b.brand_name,c.company_name,g.name AS group_name,z.is_active,z.created_at,z.updated_at
FROM subzones z
LEFT JOIN brands b ON z.brand_id=b.id
LEFT JOIN chains c ON b.chain_id=c.id
LEFT JOIN client_groups g ON c.group_id=g.id
ORDER BY z.zone_id;

-- Verify brand hierarchy including inactive zones.
SELECT b.brand_id,b.brand_name,COUNT(z.id) AS zones
FROM brands b LEFT JOIN subzones z ON z.brand_id=b.id
GROUP BY b.id,b.brand_id,b.brand_name;
-- Legacy records need correct setup, not arbitrary associations.
SELECT id,name,brand_id FROM subzones
WHERE zone_id IS NULL OR zone_name IS NULL OR brand_id IS NULL;
-- Existing client relationships may identify correct owners for old zones.
SELECT z.id,z.name,cl.brand_id,b.name AS brand_name,COUNT(*) AS client_count
FROM subzones z JOIN clients cl ON cl.subzone_id=z.id
JOIN brands b ON cl.brand_id=b.id
GROUP BY z.id,z.name,cl.brand_id,b.name;
