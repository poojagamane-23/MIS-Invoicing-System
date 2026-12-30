# Module 5 - Zone Management

Complete LedgerDesk full-stack project based on the previously supplied Module 4
package. It retains the login/registration, group, chain and brand modules,
the existing React/Vite frontend, Spring Boot backend, MySQL, session/CSRF
security, Docker deployment, and earlier draft MIS functionality.

## Implemented requirements

- Zone dashboard with total groups, chains, brands, zones, active and inactive zones.
- Display Zone ID, Zone Name, Brand, Company, Group, Status and admin actions.
- Filter by brand, company and group (independently or combined), search and status.
- Add zone with a required 1-50 character name and brand. The dropdown lists
  brands from the database, disabling inactive or incomplete entries.
- Multiple zones can belong to one brand. Company/group/GSTN are derived from
  the associated brand and chain, not copied into independent records.
- Update zone name and assigned brand while preserving Zone ID. Client/group
  relationships block incompatible changes.
- Soft delete (is_active=false) and reactivate. Return to the refreshed zone
  dashboard after add, update and delete. Historical records remain intact.
- Admin writes and Sales read-only access. Server validates all inputs.
- Client editor limits zones to the selected brand and available active records.

The earlier Module 4 temporary Subzones form is superseded by this complete
Zone Management screen. The existing route, table and relationships are retained.

## Database design and safe upgrade

| Required field | Implementation |
| --- | --- |
| zone_id INT primary key | Unique integer zone_id generated through zone_numbers. The existing string id remains the physical PK for compatibility. |
| zone_name VARCHAR(50) | zone_name with length 50; kept synchronized with original name. |
| brand_id INT foreign key | Existing brand_id is a string FK to brands.id. Numeric Brand ID is available through the related brand as brandNumber in the API. |
| is_active BOOLEAN | true by default; false for soft deletion. |
| created_at DATETIME | Hibernate creation timestamp. |
| updated_at DATETIME | Hibernate modification timestamp. |

The assignment's exact PK/FK types differ from the existing deployed schema.
Do not drop tables to force a change. The original keys are necessary to
preserve existing client and group references. A full numeric PK/FK conversion
requires a separate coordinated migration, including Modules 2-4. Table name:
subzones. New business fields are required by the service for new/edited
records, but new columns and brand links can be nullable in the physical
schema so preexisting data is not destroyed. Old records display Needs setup
until edited with the real brand and correct name (maximum 50 characters).
Historical creation times may be unknown and cannot be reconstructed.
Legacy descriptions and IDs are retained.

Zones can be deactivated even with existing client/group references: the soft
delete retains historical records and prevents selection for new assignments.
Brand deletion still checks any linked zone, including inactive zones, because
those relationships remain. Editing an existing client with an incomplete or
inactive zone may require completing/reactivating or selecting a matching active
zone. An existing group or client linked to a zone prevents moving that zone
to a conflicting group/brand. Legacy direct group-subzone links are retained;
a newly selected group-zone relationship must match the zone's derived group.

Back up your MySQL schema, then:
1. Run the pre-start queries in ims-backend/database/module5-preflight.sql.
2. Start the new backend with the same database. Inspect logs for schema errors.
3. Run the post-start queries to verify new fields, indexes and foreign keys.
4. Complete older brand and zone records using actual relationships. Where
   existing client assignments conflict, reconcile them manually first.
5. Verify previous modules, client creation, and billing before deploying.

## Run locally

1. Extract the complete ZIP. Stop your previous backend.
2. In Eclipse, import ims-backend using Existing Maven Projects, select pom.xml.
   If Eclipse already has a project named ims-backend in its workspace, remove
   that project from the workspace without deleting its files, or use a separate workspace.
3. Use Java 21. Configure the same environment variables as before (DB_URL,
   DB_USER, DB_PASSWORD) and optional admin bootstrap settings. Use the main
   src/main/resources/application.properties, not the H2 test configuration.
4. Run ImsBackendApplication.java.
5. In VS Code open mis-frontend, execute npm install and npm run dev.
6. Open http://localhost:5173, sign in as admin and choose Customer Setup >
   Zone Management.

## REST API

Use the stable string id in request paths and parent IDs. Numeric zoneId and
brandNumber are display identifiers. Admin writes require the existing session
and CSRF token. Sales can read.
- GET /api/subzones?brandId=...&chainId=...&groupId=... (all optional)
- GET /api/subzones/{id}
- POST /api/subzones { "zoneName": "Marol", "brandId": "existing-brand-string-id" }
- PUT /api/subzones/{id} with the same fields
- DELETE /api/subzones/{id} (204 after setting inactive)
- PATCH /api/subzones/{id}/active { "active": true }
Old JSON name alias and optional string id are accepted, but brandId is mandatory.

## Manual testing

1. Use two active brands belonging to two separate companies/groups.
2. Add Marol and Kurla under Royal Feast Express. Add Nashik Central under
   Spice Route Express. Confirm unique zone IDs and correct parent hierarchy.
3. Try blank name or missing brand. Check unavailable brands cannot be selected.
   Backend also rejects names longer than 50 characters.
4. Filter by brand, company, group and combinations; search by name/ID.
5. Edit an unlinked zone: rename Marol to Andheri and change its brand. Check
   unchanged Zone ID and updated company/group.
6. Delete a zone and confirm it is retained with is_active=0. Reactivate it.
7. Verify brand deletion remains blocked by linked zones, even after soft deletion.
8. Create a client using a matching active zone, then check reassigning the
   zone to another brand is blocked. Deactivate that zone; existing client
   remains readable, and new assignment to inactive zone is blocked.
9. Check Sales read-only access and all earlier modules.
10. Run Maven tests in Eclipse or mvn test; verify SQL results and schema logs.

## Deployment

Use the same GitHub repository, Render Docker web service and Railway MySQL.
No new services or environment variables are required. Back up cloud data
before copying files into the existing Git repo and pushing. Review local
changes, never commit credentials, and check Render logs/live functionality.
Local and cloud database records are separate.

## Verification status

React production build passed. ZoneManagementTest and updated earlier integration
tests and Postman collection are provided. Maven/backend dependencies and live
MySQL are unavailable in this environment, so backend tests, schema upgrade,
and live deployment need verification locally/online. This source is a continuation
of the supplied Module 4 project, not a fresh checkout of the deployed GitHub repo.
