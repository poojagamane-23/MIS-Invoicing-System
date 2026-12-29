-- Run against your EXISTING database, not a new database.
-- Back up first. These three statements only inspect data/schema.
SELECT LOWER(TRIM(name)) AS normalized_name, COUNT(*) AS duplicate_count
FROM client_groups
GROUP BY LOWER(TRIM(name))
HAVING COUNT(*) > 1;

SHOW COLUMNS FROM client_groups LIKE 'is_active';
SHOW INDEX FROM client_groups WHERE Column_name = 'name';

-- If duplicate_count rows appear, resolve names manually before adding uniqueness.
-- Never delete existing groups merely to make this migration work.
-- Hibernate ddl-auto=update normally adds the column and constraint.
-- Manual fallback ONLY if each respective column/index is absent:
-- ALTER TABLE client_groups ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;
-- ALTER TABLE client_groups ADD CONSTRAINT uk_client_groups_name UNIQUE (name);
