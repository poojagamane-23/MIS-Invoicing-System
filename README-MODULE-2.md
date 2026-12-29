# Module 2 — Group Management (LedgerDesk)

This complete project includes the Module 2 changes described below. Follow the main README to import and run the full project.

## Requirements covered
- Group Management dashboard with search, status filter, count cards and all groups (including inactive).
- Add Group form: generated unique ID (existing string IDs remain compatible), unique non-blank name, validation messages.
- Update form: name change, immutable ID, existing chain and subzone links retained on name-only edits.
- Delete button: confirmation, then soft delete through `is_active=false`. The existing row is never physically deleted.
- Deactivation is rejected if the group has a direct chain link or a client using the group (clients have a chain ID).
- Reactivate inactive groups; inactive groups cannot be assigned to new clients. Names remain reserved even while inactive.
- Return to the Group Management dashboard on successful add/update/delete.
- Existing session authentication, CSRF, Admin/Sales access rules and other modules are preserved; Admin writes, Sales reads.

## Installation
Follow README.md for the complete Eclipse/VS Code project setup. The existing deployment and database can be reused.

## Module 2 files
Backend:
- entity/ClientGroup.java: status column and DB unique name constraint.
- repository/ClientGroupRepository.java: duplicate check and locking.
- repository/ClientRepository.java: detect chain-linked clients.
- service/CustomerService.java: create, rename, guarded soft delete/restore, active group validation.
- controller/CustomerController.java: activation endpoint (existing security rules).
- src/test/java/com/codeb/ims/GroupManagementTest.java: integration regression tests.
- database/module2-preflight.sql: existing database schema/data checks.

Frontend:
- src/GroupManagement.jsx: dashboard, form validation, filtering, actions.
- src/group-management.css: responsive UI styles, matching existing theme.
- src/App.jsx: integrates Group Management into the existing app and filters inactive group options.
- src/config.js: sidebar and module labels.

## API (same origin /api, login session and CSRF required for writes)
| Method | Path | Example body |
|---|---|---|
| GET | /api/groups | — |
| GET | /api/groups/{id} | — |
| POST | /api/groups | {"name":"Example Group"} |
| PUT | /api/groups/{id} | {"name":"Updated Group"} |
| DELETE | /api/groups/{id} | — (soft delete) |
| PATCH | /api/groups/{id}/active | {"active":true} |

Admin manages groups, Sales has read-only access. A duplicate name or an attempt to delete a linked group returns HTTP 409. Invalid name returns HTTP 400. A successful delete returns HTTP 204 while the stored record remains. A GET result contains `id`, `name`, `isActive`, `chainId`, and existing optional details.

## Test checklist
- Add a unique group; ID appears automatically and status Active.
- Submit empty/whitespace name; validation message.
- Add an existing name (including case differences); rejected.
- Edit name; ID remains same, chain link remains intact.
- Delete an unlinked active group; it remains visible as Inactive.
- Reactivate the inactive group.
- Create a group with a chain relationship (using existing API or pre-existing linked group); deletion is rejected.
- Attempt to delete a group referenced by an existing client; rejected.
- Inactive group cannot be selected for a new client.
- Sales sign-in: Groups list visible, no add/edit/delete/reactivate actions. Existing API security prevents writes.
- Existing login/logout, client and billing workflow still work.
- Verify `SELECT id, name, is_active, chain_id FROM client_groups;` on the existing database.

## Verification and assumptions
Frontend production build completed successfully with Vite. The new backend JUnit tests are provided but not run here because Maven/dependencies were not available in this workspace. Real MySQL migration, browser interaction, and deployment have not been verified. The full project uses the previously supplied Module 1 source, not a fresh clone of your GitHub repository: compare any changed files with your current repository before copying. Retain the current hosting changes and credentials.

The group table remains `client_groups` for compatibility; the previous project's string IDs are retained rather than introducing a breaking integer-ID migration. The supplied Module 2 requirements do not specify an ID datatype. The existing group-to-chain reference and client-to-group/chain relationships are checked; any future chain-module relationship must also be included in the deactivation check. Database name uniqueness is backed by a unique index on name and an application-level case-insensitive check. Use a case-insensitive MySQL name collation and resolve existing duplicates first.

Source requirements: Introduction___content (3).pdf and Functionalities in Group Management___content.pdf supplied by user.
