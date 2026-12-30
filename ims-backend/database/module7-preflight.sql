-- Back up your database. Select ims_db locally or the actual Railway schema.
-- Before start: inspect existing keys and payments. These commands are read-only.
SHOW CREATE TABLE invoices;
SHOW CREATE TABLE payments;

-- After the updated backend has started successfully:
DESCRIBE invoices;
SHOW INDEX FROM invoices;
SHOW CREATE TABLE invoices;
DESCRIBE invoice_numbers;
DESCRIBE payments;

SELECT i.invoice_numeric_id, i.invoice_no, i.estimated_id,
       c.chain_id AS numeric_chain_id, i.service_details, i.qty, i.cost_per_qty,
       i.amount_payable, i.amount_paid, i.balance, i.date_of_payment,
       i.date_of_service, i.delivery_details, i.email_id, i.chain_gstn, i.status
FROM invoices i JOIN chains c ON i.chain_id=c.id
ORDER BY i.invoice_no;

-- Check amounts and the retained FK to the estimate.
SELECT i.invoice_no,i.amount_payable,i.amount_paid,i.balance,
       COALESCE(SUM(p.amount),0) AS recorded_payments
FROM invoices i LEFT JOIN payments p ON p.estimate_id=i.estimate_id
WHERE i.invoice_no IS NOT NULL
GROUP BY i.id,i.invoice_no,i.amount_payable,i.amount_paid,i.balance
HAVING i.amount_paid<>recorded_payments OR i.amount_payable-i.amount_paid<>i.balance;

-- Legacy invoices may need explicit regeneration; never fabricate historical data.
SELECT id,invoice_no,estimated_id,date_of_service FROM invoices WHERE invoice_no IS NULL;
