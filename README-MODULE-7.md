# Module 7 - Invoice Management

Complete full-stack LedgerDesk source (Modules 1-6 retained). This package is
based on the supplied Module 6 source snapshot, not a clone of the live GitHub
repository. Invoice Management replaces the original generic invoice screen.

## Workflow

1. Create an estimate for a configured client, with service, units, rate,
   delivery details and delivery date. Choose GST rate in the estimate.
2. Record a confirmed partial or full payment in Payments, selecting date and
   time, method and unique reference. The backend creates or updates a single
   cumulative invoice for that estimate and calculates the remaining balance.
3. In Estimate Management click Generate Invoice. The form is prefilled and
   read-only except recipient email. An estimate must have a recorded payment.
4. Enter an email (maximum 50 characters) and click Generate Invoice & Send
   Email. The saved invoice is shown as a real downloadable PDF. The backend
   fetches service, costs and company GSTIN from linked estimate/chain and
   calculates payment totals from recorded payments. Invoice number is
   generated automatically (1000-9999). The invoice is saved before email.
5. Invoice Management contains total, partial, paid and outstanding summaries,
   search by invoice no, estimate ID, chain ID and company, PDF, Edit email,
   Send email, and Delete with confirmation. Deletion detaches payments but
   does not remove them. Generate again from the estimate to restore an invoice
   with a fresh unique number. Additional payments also recreate a deleted invoice.
6. Admin and Sales roles can use invoice functions with session and CSRF.
   An unpaid estimate may be updated or deleted as before. Once payment exists,
   client, estimate date, quantity, unit rate and GST are locked to preserve
   financial consistency; service, delivery details and status can still be
   changed and the linked invoice is synchronized. Use Generate again to send
   the updated invoice. This is a protective limitation compared with unrestricted
   changes described in the PDF. Previously issued invoice copies are not recalled.

One invoice per estimate shows cumulative payments rather than a separate invoice
per installment. Partial payment creates the invoice immediately, while real
email is sent when the user explicitly generates or clicks Send email. PDF is
generated on demand, not stored as a separate file. The PDF is a demonstration
invoice, not a certified statutory GST tax invoice. Chain GSTIN is retrieved from
the linked chain, not used to infer a tax rate.

## Database design

Existing physical string keys remain necessary for previously deployed relationships.

| Requested field | Implementation |
| --- | --- |
| id INT auto-increment PK | Existing string id physical PK; extra invoice_numeric_id unique integer allocated by invoice_numbers identity table. |
| Invoice_no INT four digits | invoice_no unique integer, generated 1000-9999, never reused; clear error if exhausted. |
| estimated_id INT FK | estimated_id numeric snapshot; existing estimate_id physical string FK to estimates.id retained. |
| chain_id INT FK | Existing string chain_id FK to chains.id; numeric chain number accessible through chain. |
| service_details VARCHAR(50) | VARCHAR(100), to retain Module 6 service descriptions; original description also retained (legacy descriptions may be longer). |
| qty INT | qty, synchronized with quantity. |
| cost_per_qty FLOAT | DECIMAL(15,2), synchronized with rate. |
| amount_payable FLOAT | DECIMAL(15,2), total including GST. |
| balance FLOAT | DECIMAL(15,2), amount payable minus confirmed payments. |
| date_of_payment DATETIME | Latest recorded payment date/time. Older payments with no time fall back to midnight, not an exact historical timestamp. |
| date_of_service DATE | Estimated expected delivery date. |
| delivery_details VARCHAR(100) | Saved estimate delivery details. |
| email_id VARCHAR(50) | Recipient email validated; long original client email requires a suitable recipient. |

Extra amount_paid, company_name, chain_gstn and payment paid_at fields support
display and accounting. Monetary fields use DECIMAL rather than float.
This schema includes the data required but is not an exact physical match.
Numeric key conversion would need a separate coordinated data migration. Do
not drop existing data. Legacy invoices may have null new fields and can be
regenerated using their real estimate/payment information; missing dates are
displayed as not recorded. The 100-character service_details snapshot truncates
only legacy descriptions longer than 100; full original description is preserved
in PDF and UI. New database columns may be nullable for legacy migration.

## Run in Eclipse and VS Code

Back up the local and Railway databases. Stop the old backend and frontend.
Extract ZIP; import ims-backend as Existing Maven Project with Java 21. Select
pom.xml. If Eclipse name conflicts, remove previous project from workspace
without deleting its files. Maven must download the PDFBox dependency.
Use existing local DB_URL, DB_USER, DB_PASSWORD and administrator credentials.
The main application.properties already has ddl-auto=update. Run the read-only
before/after queries in database/module7-preflight.sql and inspect startup logs.
Run ImsBackendApplication.java. In mis-frontend run npm install and npm run dev.
Open http://localhost:5173. Confirm the sidebar shows Invoice Management.

## Email delivery
Default INVOICE_MAIL_MODE=console is a safe preview. It returns PREVIEW and does
not send email. It does not log recipient or PDF content. To send actual PDF
attachments, set one of:
- Local SMTP: INVOICE_MAIL_MODE=smtp, INVOICE_MAIL_FROM=verified sender,
  and existing SMTP_HOST / SMTP_PORT / SMTP_USER / SMTP_PASSWORD / SMTP_AUTH /
  SMTP_STARTTLS settings.
- Render free web service: INVOICE_MAIL_MODE=brevo, INVOICE_MAIL_FROM=verified
  sender address, BREVO_API_KEY=your transactional API key. Configure only in
  Render Environment, not in Git. Create/verify your sender in Brevo first.

Render free web services block SMTP ports 25, 465 and 587, so use a provider
HTTPS REST API. The implementation uses Brevo's transactional endpoint with a
base64 PDF attachment. See https://developers.brevo.com/reference/send-transac-email
and https://render.com/docs/outbound-connections. A provider may impose limits.
SENT means accepted by the transport/provider, not guaranteed inbox delivery.
FAILED preserves the invoice and allows retry; check inbox/provider before
retrying if the prior send timed out. Actual credentials and email sending
have not been tested here. Existing registration email configuration is separate.

## Test
- Create estimate: 5 units at INR 1000, GST 18%, payable 5900.
- Click Generate Invoice before payment: save blocked.
- Record INR 2000 payment with unique reference. Invoice number is four digits,
  status Partial, paid 2000, balance 3900. Check GSTIN from chain.
- Generate Invoice with your test email. Preview PDF, download, check all fields.
  Console mode returns PREVIEW, never actual email. With a configured provider,
  verify attachment arrives at your own verified test inbox.
- Record remaining INR 3900, expect same number, paid 5900, balance 0, Paid.
- Search by invoice number, numeric estimate ID, chain ID and company.
- Edit recipient; non-email invoice fields cannot be changed directly. Edit
  service/delivery details in estimate and regenerate, confirm updated PDF.
- Try changing financial fields after payment: rejected. Attempt overpayment:
  rejected. Delete confirmation Cancel leaves invoice, confirm removes invoice
  while payments remain. Generate again and check a new invoice number.
- Verify previous modules and MySQL query before pushing.

REST endpoints: GET /api/invoices, GET /api/invoices/{id}, POST
/api/estimates/{id}/invoice with JSON {"emailId":"test@example.com"},
PATCH /api/invoices/{id}/email same body, GET /api/invoices/{id}/pdf,
POST /api/invoices/{id}/send, DELETE /api/invoices/{id}. Use original string IDs
in paths. Session and CSRF required for writes.

## GitHub, Render, Railway
Preserve your existing Git history; copy all updated project files into the
existing working tree, review changes and push main. Ensure InvoiceManagement.jsx,
invoice-management.css, updated App.jsx/config.js and backend files are committed.
Keep the existing Render Docker service and Railway database. After deploy,
check the sidebar and create a test partial invoice on hosted application;
confirm database updates, PDF and mail independently. Do not assume local records
are copied to cloud. No additional database is needed.

## Verification status
React production build tested successfully. BillingFlowTest updated to cover
partial and full payment, PDF endpoint, email preview, deletion/regeneration,
recipient and metadata updates. Java compilation/tests, Docker build, real
MySQL and real provider email delivery were not executed in this workspace
because Maven/dependencies and connected services were unavailable. Run Maven
tests in Eclipse before deployment.
