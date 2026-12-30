# Module 3 - Chain Management

The supplied CodeB requirements cover chain/company add, update, view, filter by group, unique GSTN, active-group selection, one-to-many group/chain relationship, and guarded soft deletion. The complete package includes Modules 1 and 2 too.

## Run
Use the main README for Eclipse, MySQL and React. Sign in as administrator and choose Customer Setup > Chain Management. Sales users can view the dashboard but not edit. No new Render variables or service are needed.

## Database design and upgrade

| PDF field | Implementation |
|---|---|
| chain_id int(pk) | New unique integer chain_id, allocated by chain_numbers; existing chains.id string remains the primary key to preserve existing foreign keys. |
| company_name varchar(255) | Company name column, synchronized with existing name column. |
| gstn_no varchar(15) unique | Unique GSTN field, normalized uppercase; required for new or edited chain. |
| is_active boolean | True by default, false for soft deletion. |
| created_at datetime | Hibernate creation timestamp for new rows. |
| updated_at datetime | Hibernate modification timestamp. |
| group_id (relationship) | Foreign key to client_groups.id; one group can have many chains. Required for all new/edited chains. |

Legacy records created before Module 3 can lack GSTN, group, numeric ID or timestamps. These nullable fields permit a non-destructive migration. They display "Needs setup" and retain their legacy ID until edited with a real GSTN and correct active group. Original historical creation times cannot be reconstructed. Existing customer, estimate, invoice and brand FK references use the legacy id and remain valid. New chain IDs shown in the UI are numeric; API path parameters and existing relationships use the stable legacy id. A strict physical integer-PK conversion would require a separate coordinated data migration, not Hibernate update.

1. Back up your local and Railway data. Run the read-only checks in ims-backend/database/module3-preflight.sql before deployment.
2. Start the updated backend using your existing database (ddl-auto=update). Inspect startup logs for DDL errors.
3. Verify all new columns, the group FK and unique indexes on chains.chain_id/gstn_no. Do not assume a successful boot means schema update succeeded.
4. For preexisting chains, edit and enter the correct GSTN and active group. If old clients reference more than one incompatible group, reconcile them with the administrator first; the backend rejects inconsistent moves. Do not invent or delete historical records. Existing direct group-chain links remain for backward compatibility.
5. Ensure the previous authentication and Group Management functionality still works.

## API
Authenticated GET routes for Admin and Sales. Admin-only POST/PUT/DELETE/PATCH require the existing session cookie and CSRF token.
- GET /api/chains (optional ?groupId=...)
- GET /api/chains/{id}
- POST /api/chains with {"companyName":"Demo Company","gstnNo":"27ABCDE1234F8Z5","groupId":"existing-group-id"}
- PUT /api/chains/{id} same fields
- DELETE /api/chains/{id} sets is_active=false only when no brand or existing legacy group, client, estimate or invoice references exist.
- PATCH /api/chains/{id}/active with {"active":true} restores a configured chain with active group.

GSTN is validated by a 15-character format check and unique constraint across active/inactive chains and all groups. Format validation is not tax registration verification. Example numbers are synthetic for local test data only.
The Group Management module now rejects deactivating groups referenced by any chain, including inactive chains because the relationships remain. Group and chain choice fields respect active status. The existing basic Brands screen has an optional Chain / Company field to test brand protection before the next module. Brand management has not been redesigned.

## Local test plan
1. Create active groups A and B; create a third unused group and deactivate it.
2. Open Add Chain and verify only A/B appear in the group dropdown.
3. Submit empty fields or malformed GSTN; check validation.
4. Add two companies to A with different synthetic valid-format GSTNs (e.g. 27ABCDE1234F8Z5 and 27ABCDE1234F9Z5). Confirm distinct numeric chain IDs and status Active.
5. Add duplicate GSTN under B; rejected (including lowercase).
6. Filter by A, then B; verify results. Search company or GSTN.
7. Edit an unlinked chain's name, GSTN and group to B; same chain ID, updated fields.
8. Delete an unused chain; record remains inactive. Reactivate it.
9. Create a brand in Brands using its Chain / Company dropdown. Attempt to deactivate that chain; rejected. Verify group deletion is also rejected while it has a chain.
10. With a Sales account check list is read-only. Test existing login/logout and billing flow.
11. Query chains in MySQL and verify group_id, gstn_no, timestamps, and is_active.
12. Run GroupManagementTest, ChainManagementTest, AuthFlowTest and BillingFlowTest in Eclipse or Maven.

## Deployment
Use existing GitHub repository, Render Docker web service, Railway DB. Backup data before pushing and redeploying. Never commit real credentials. Existing local vs cloud data remain separate.

## Verification
React production build passed. Backend tests are supplied; Maven and cached dependencies were unavailable here, so they were not executed. MySQL schema upgrade and live deployment have not been verified. Source snapshot builds on the previous complete Module 2 package (not a fresh clone of the deployed repository); preserve any local changes when copying into your Git repository. Email delivery limitation from Module 1 remains unchanged.
