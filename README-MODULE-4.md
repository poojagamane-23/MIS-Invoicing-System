# Module 4 - Brand Management

This complete project continues the supplied Module 3 package with the same React/Vite UI, Spring Boot backend, MySQL database, session authentication, Docker deployment, and Modules 1-3. Preserve any subsequent local edits before copying this package into your Git repository.

## Requirements implemented

- Dashboard totals for groups, chains, brands, active and inactive brands.
- Brand list includes ID, group, company, name, status and admin actions.
- Filter by company and group (including both together); search and status filters.
- Add a name of 1-50 characters and select a configured active chain from the company dropdown. The server saves the chain relationship and generates a unique integer display Brand ID.
- Many brands can belong to one chain. A chain's group and GSTN are derived from the chain, not copied into unrelated records.
- Edit the brand name and owning company; maintain the Brand ID. Client relationships block incompatible changes.
- Delete is soft deletion using is_active=false; no permanent brand deletion endpoint. Server checks direct zone links and existing client links before deactivation. After success, the brand dashboard refreshes and shows a success message.
- Reactivation requires a complete brand and active company.
- Admin-only write operations and Sales read-only access, preserving CSRF and session authentication.
- The existing basic Subzones page now has an optional Brand dropdown so one brand can be linked to multiple zones and deletion protection can be tested. This is only the supporting relationship, not a complete redesign of the future Zone Management module.

## Database design and existing data

| Required PDF field | Implementation |
| --- | --- |
| brand_id INT primary key | Unique integer brand_id allocated using brand_numbers; existing string id retains physical primary key to preserve clients/subzones references. |
| brand_name VARCHAR(50) | brand_name length 50, synchronized with existing name field. |
| chain_id INT foreign key | Existing chain_id is a string foreign key to chains.id. The unique numeric chains.chain_id is available through the linked chain and is returned as chainNumber in API. |
| is_active BOOLEAN | true by default; false after soft deletion. |
| created_at DATETIME | Hibernate creation timestamp for new records. |
| updated_at DATETIME | Hibernate update timestamp. |

The physical primary/foreign key types intentionally differ from the assignment diagram because the existing deployed database already has foreign keys referencing string IDs. A strict physical integer-PK/FK conversion needs a coordinated schema/data migration across client, chain, and zone references. Do not drop or recreate existing tables to achieve it. New brand rows have all required business fields; for non-destructive upgrades the new integer and name/timestamp columns and legacy chain link can remain nullable at database level. The server requires the name and active configured chain on every brand save. Existing incomplete rows display Needs setup until edited with the real company and correct name; their historical creation time may not be known. Existing subzones without a brand are retained. Direct zone links use subzones.brand_id -> brands.id; client-linked legacy zones also protect their brand through the client guard.

Before starting or deploying:
1. Back up the MySQL database. Select the correct schema (local ims_db; cloud may use another name).
2. Execute only the pre-start portion of ims-backend/database/module4-preflight.sql.
3. Start the backend (ddl-auto=update); inspect logs for DDL failures. Run the post-start queries to verify fields, indexes, and foreign keys. This does not delete existing records.
4. Complete any legacy brands using the real owning chain and a name within 50 characters. If a legacy chain is incomplete, complete Chain Management first. Review existing client affiliations before moving a brand.
5. Connect legacy zones through the Subzones form when their owner is known.

## Run locally

Import ims-backend as an Existing Maven Project in Eclipse with Java 21. Use the main src/main/resources/application.properties (NOT the test resource). Keep your existing MySQL settings via Eclipse Run Configurations > Environment:
- DB_URL=jdbc:mysql://localhost:3306/ims_db
- DB_USER=your local username
- DB_PASSWORD=your local password
- Optional ADMIN_EMAIL and ADMIN_PASSWORD if you need to bootstrap a new administrator; do not commit secrets.

Run ImsBackendApplication.java. In VS Code open mis-frontend, run npm install and npm run dev. Open http://localhost:5173, sign in, then Customer Setup > Brand Management.

## REST API

All write requests use the existing session + CSRF. Use the string id returned by the API in paths and chainId request fields; the numeric Brand ID and Chain Number are display identifiers.
- GET /api/brands?chainId=...&groupId=... (parameters optional)
- GET /api/brands/{id}
- POST /api/brands { "brandName": "Royal Feast Express", "chainId": "existing-chain-string-id" }
- PUT /api/brands/{id} with the same fields
- DELETE /api/brands/{id} -> 204 when deactivated, 409 when linked to a zone or client
- PATCH /api/brands/{id}/active { "active": true }
- POST /api/subzones { "name": "Pune East", "brandId": "existing-brand-string-id" } (optional legacy id/description also supported)
The old JSON name alias and optional string id remain accepted for brand creates/updates with a valid chain.

## Manual tests

1. Sign in as admin; create two active groups and three configured chains in earlier modules if needed.
2. Add Royal Feast Express and Royal Feast Catering under Royal Feast Mumbai; add Spice Route Cafe under Spice Route Nashik. Verify distinct Brand IDs, active status and totals.
3. Try missing name, more than 50 characters or no company; the server rejects invalid requests. Inactive or incomplete chains are excluded from the dropdown.
4. Filter by Royal Feast Mumbai, then by Royal Feast Group. Apply both filters at once. Search by brand or ID.
5. Edit an unlinked brand, change its name and company, verify same ID and new group in listing.
6. Delete an unlinked brand and confirm deactivation. Verify the record remains with is_active=0 in MySQL. Reactivate and verify is_active=1.
7. Go to Customer Setup > Subzones and click Add Subzone. Enter a unique ID (e.g. SZ-BR01), name (e.g. Mumbai Central), select Royal Feast Express in the Brand dropdown, and save. Add a second zone to the same brand. Return to Brand Management and attempt to delete Royal Feast Express. A relationship error must appear and the brand remains Active.
8. Try deleting a chain linked to a brand; it must still be protected. Verify Group Management protection and login/logout.
9. Sign in as Sales and check that brand list is read-only. Verify existing client form only allows matching brand/chain selections.
10. Run the verification queries and Maven tests before deployment: mvn test (or Eclipse Run As > Maven test).

## Deployment

Continue using the same GitHub repository and existing Render Docker service with Railway MySQL. Back up cloud database first. The Dockerfile and environment names are unchanged. After copying the full project into your existing Git repository, review git diff and secrets, commit and push. Check Render deployment logs and test the hosted module. Local and cloud database data are separate.

## Verification status

React production build passed in the available environment. BrandManagementTest and updated prior tests are included. Maven/dependencies and a live MySQL instance were not available in this environment; backend integration tests, schema migration, and deployment must be verified locally/online before submission. This is the existing Module 3 source snapshot, not a fresh clone of the latest deployed GitHub commit.

**Module 5 note:** The basic Subzones form described here is superseded by Zone Management. A brand is now mandatory when adding or updating a zone. See README-MODULE-5.md.
