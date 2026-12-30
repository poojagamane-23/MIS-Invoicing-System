# Module 6 — Estimate Management

This complete project retains Modules 1–5 (authentication, groups, chains, brands
and zones) and existing clients, sales, payment, invoice and MIS functionality.
The new page is Sales & Billing > Estimate Management. Admin and Sales can
create, update and delete unpaid estimates. The sample in the provided
functionality PDF shows one service per estimate; multiple services can be
recorded as separate estimates. Each estimate links to an existing client and
chain, keeping the earlier invoicing workflow intact.

## Setup
1. Back up the current database and source code, stop the previous backend.
2. Extract the ZIP. Import ims-backend into Eclipse as an Existing Maven
   Project (select pom.xml; Java 21). Remove the old Eclipse project from the
   workspace without deleting files if its name conflicts.
3. Use the existing MySQL database ims_db and environment variables DB_URL,
   DB_USER, DB_PASSWORD. The main application.properties is already configured
   for these; no password should be committed. Run the before-start checks from
   ims-backend/database/module6-preflight.sql.
4. Run ImsBackendApplication.java. Hibernate ddl-auto=update adds fields;
   inspect logs for schema errors, then run the after-start checks.
5. In VS Code open mis-frontend. Run npm install, then npm run dev.
   Open http://localhost:5173 and log in.
6. Ensure there is an active Group > Chain > Brand > Zone. Create a client
   under Sales & Billing > Clients with these matching hierarchy choices.
   Then go to Estimate Management.

## Features
- Dashboard total count, estimated amount, GST-inclusive total and accepted count.
- Search by client ID, company, service, chain or estimate ID; group, brand
  and status filters.
- Cascading group, chain ID/company, brand, zone and client dropdowns.
- One service (100 characters maximum), 1–10000 units, positive cost per unit
  to two decimal places, automatic pre-GST amount, optional GST rate, status.
- Required delivery date (not earlier than estimate date) and optional
  delivery details (100 characters maximum).
- Generated numeric estimate ID, linked client and chain, saved hierarchy
  names, creation and modification timestamps.
- Update and save; deletion confirmation popup; cancel leaves record intact.
- Existing session and CSRF protection. Server derives chain and hierarchy
  from client, validates active and consistent relationships, and recalculates
  amounts. Estimates with recorded payments cannot be changed or deleted.
  Full payment still generates an invoice in the existing billing service.

## Database design
Table: estimates.

| Requested field | Implementation |
| --- | --- |
| estimated_id INT PK | Unique integer estimated_id allocated through estimate_numbers; existing string id remains physical PK. |
| chain_id INT FK | Existing string chain_id FK to chains.id remains; numeric Chain ID exposed as chainNumber. |
| group_name VARCHAR(50) | Saved group name; rejects longer names (use a group of at most 50 characters). |
| brand_name VARCHAR(50) | Saved brand name. |
| zone_name VARCHAR(50) | Saved zone name. |
| service VARCHAR(100) | Service description, also synced to existing description. |
| qty INT | Units; synced to quantity. |
| cost_per_unit FLOAT | DECIMAL(15,2) for exact currency; synced to rate. |
| total_cost FLOAT | DECIMAL(15,2), qty x unit cost excluding GST; synced to subtotal. |
| delivery_date DATE | Required for new/edited estimates. |
| delivery_details VARCHAR(100) | Optional milestone/address/details. |
| created_at DATETIME | Hibernate creation timestamp. |
| updated_at DATETIME | Hibernate update timestamp. |

Physical integer PK/FK types are deliberately not replaced because prior
relationships to clients, payments and invoices use string IDs. This is not
an exact physical match to the assignment database design; converting all keys
requires a separate coordinated migration. The numeric business ID is unique.
Amount columns use decimal rather than floating point to avoid currency rounding
errors. New fields can be nullable in the database for preexisting rows. New
or edited records populate them; legacy estimates display Needs setup and can
be completed if unpaid. For paid old estimates preserve original data, even
when delivery details or dates are unknown. Do not invent historic timestamps.
The earlier GST-inclusive total remains unchanged for payments and invoices.

## Test checklist
1. Create/select a configured client with matching active group, chain, brand
   and zone. Select these in Create Estimate.
2. Enter Equipment maintenance, quantity 5, per-unit cost 1000, GST 18%,
   estimate date today, future delivery date, and delivery details On-site
   maintenance. Expect 5000 before GST, 900 GST and 5900 including GST.
3. Save and verify table values, generated ID, and database query.
4. Filter by group and brand; search by client/company. Clear filters.
5. Edit quantity to 6, save; expect 6000 before GST, 7080 including GST.
   Check updated_at; numeric estimate ID remains unchanged.
6. Reject invalid quantities, nonpositive or overprecision rates, missing
   required fields, unrelated/inactive customer hierarchy, and delivery dates
   earlier than the estimate date.
7. Click Delete, cancel; verify it remains. Click Delete, confirm; verify it
   disappears. Test with an unpaid sample.
8. Create another estimate, record a partial payment; editing/deletion is
   blocked. Record the remaining amount; check that one invoice is generated.
9. Test with Sales role and Admin role; unauthenticated requests are rejected.
10. Recheck previous modules after upgrading.

## REST API
GET /api/estimates; GET /api/estimates/{id}; POST /api/estimates;
PUT /api/estimates/{id}; DELETE /api/estimates/{id}.
Use stable string id in URL, not estimatedId. POST/PUT example:
```json
{
  "clientId": "existing-client-string-id",
  "date": "2026-12-30",
  "description": "Equipment maintenance",
  "quantity": 5,
  "rate": 1000,
  "gst": 18,
  "status": "Draft",
  "deliveryDate": "2027-01-10",
  "deliveryDetails": "On-site maintenance"
}
```
Session cookie and CSRF token required for writes. Aliases service, qty and
costPerUnit are accepted. The server does not trust totals from clients.

## Deploy after testing
Copy updated project files into your existing Git working tree, preserving
.git and reviewing your local customizations. Commit and push to main. Keep
the existing Render Docker web service and Railway MySQL database, along with
their environment variables. No additional server or MySQL service is needed.
Back up the cloud database first and verify logs, schema and hosted workflows.
The provided Dockerfile builds React and serves it with Spring Boot.

## Verification status
Vite production build completed successfully. The BillingFlowTest now asserts
estimate creation, edit, delete, date validation, fields and payment locking.
Backend compilation/integration tests, real MySQL and live deployment were not
run here because Maven/dependencies and a connected database were unavailable.
Run Maven test from Eclipse before deployment. This package is based on the
previous supplied Module 5 source snapshot, not a clone of the user's live repo.

Requirements: the three supplied Estimate Management PDFs (Introduction,
Functionality, Database Design). 
