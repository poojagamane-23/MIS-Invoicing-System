-- BACK UP the existing ims_db or Railway database before upgrading.
-- These queries are read-only. Select the intended database first.
SHOW COLUMNS FROM chains;
SHOW INDEX FROM chains;
SELECT id, name FROM chains;
SELECT c.id AS legacy_chain_id, c.name,
       g.id AS legacy_group_id, g.name AS legacy_group_name
FROM chains c LEFT JOIN client_groups g ON g.chain_id = c.id;
SELECT chain_id, group_id, COUNT(*) AS client_count
FROM clients GROUP BY chain_id, group_id;

-- Hibernate ddl-auto=update adds new nullable chain fields and unique constraints.
-- After the first successful startup, run the following read-only checks.
-- Required: column chain_id (int), company_name, gstn_no, group_id,
-- is_active (default true), created_at, updated_at, and unique indexes on chain_id/gstn_no.
-- Existing PK id (varchar) is intentionally retained for foreign-key compatibility.
-- Do NOT drop tables, change primary keys, or insert directly into chain_numbers.
-- SELECT id, chain_id, company_name, gstn_no, group_id, is_active, created_at, updated_at FROM chains;
-- SHOW INDEX FROM chains;
-- SELECT gstn_no, COUNT(*) FROM chains WHERE gstn_no IS NOT NULL GROUP BY gstn_no HAVING COUNT(*) > 1;
-- Legacy rows remain visible as Needs setup. Edit each with its real GSTN and correct active group.
-- Existing original creation date is unknown; don't invent dates or GST numbers.
