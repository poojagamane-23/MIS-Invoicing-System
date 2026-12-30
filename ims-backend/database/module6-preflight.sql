-- Read-only checks. Back up the existing local and cloud databases first.
-- Select the actual schema in MySQL Workbench before running.
-- BEFORE starting the updated backend:
DESCRIBE estimates;
SHOW CREATE TABLE estimates;

-- AFTER starting the Module 6 backend, check the new columns and relationships.
DESCRIBE estimates;
SHOW INDEX FROM estimates;
SHOW CREATE TABLE estimates;
DESCRIBE estimate_numbers;

SELECT e.estimated_id, c.chain_id AS numeric_chain_id, e.group_name,
       e.brand_name, e.zone_name, e.service, e.qty, e.cost_per_unit,
       e.total_cost, e.delivery_date, e.delivery_details, e.created_at, e.updated_at
FROM estimates e JOIN chains c ON e.chain_id=c.id
ORDER BY e.estimated_id;

-- Verify that totals match quantity x cost per unit, excluding GST:
SELECT estimated_id, qty, cost_per_unit, total_cost
FROM estimates
WHERE estimated_id IS NOT NULL AND total_cost <> ROUND(qty * cost_per_unit,2);

-- Legacy estimates requiring completion (do not invent missing historical data).
SELECT id, estimated_id, description, delivery_date FROM estimates
WHERE estimated_id IS NULL OR service IS NULL OR delivery_date IS NULL;
