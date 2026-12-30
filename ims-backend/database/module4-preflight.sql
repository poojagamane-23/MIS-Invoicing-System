-- Read-only checks. Select the correct database in MySQL Workbench first.
-- Back up your local/cloud database before running the updated backend.
-- Run these first three queries BEFORE startup to inspect existing data.
SHOW COLUMNS FROM brands;
SHOW INDEX FROM brands;
SELECT b.id,b.name,b.chain_id,c.chain_id AS numeric_chain_id,c.company_name
FROM brands b LEFT JOIN chains c ON b.chain_id=c.id;

-- AFTER startup: verify the new columns and unique key.
DESCRIBE brands;
SHOW INDEX FROM brands;
SHOW CREATE TABLE brands;
SHOW CREATE TABLE subzones;
SELECT b.brand_id,b.brand_name,b.chain_id,c.chain_id AS numeric_chain_id,
       c.company_name,g.name AS group_name,b.is_active,b.created_at,b.updated_at
FROM brands b
LEFT JOIN chains c ON b.chain_id=c.id
LEFT JOIN client_groups g ON c.group_id=g.id
ORDER BY b.brand_id;

-- Check the real zone relationship used to block brand deactivation.
SELECT b.brand_id,b.brand_name,z.id AS zone_id,z.name AS zone_name
FROM brands b JOIN subzones z ON z.brand_id=b.id;
SELECT b.brand_id,COUNT(z.id) AS linked_zones
FROM brands b LEFT JOIN subzones z ON z.brand_id=b.id GROUP BY b.id,b.brand_id;

-- Old brands may need editing to complete setup. Do not invent associations.
SELECT id,name,chain_id FROM brands
WHERE brand_id IS NULL OR brand_name IS NULL OR chain_id IS NULL;
