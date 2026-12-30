# LedgerDesk — MIS and Invoicing System
Complete Java 21 / Spring Boot / React / MySQL project containing Module 1 (User Login and Registration), Module 2 (Group Management), Module 3 (Chain Management), Module 4 (Brand Management), Module 5 (Zone Management), Module 6 (Estimate Management), Module 7 (Invoice Management), and the existing IMS workspace modules.

## 1. Start locally in Eclipse
1. Extract the ZIP to a new folder. Keep your existing project and database backup.
2. In Eclipse, use **File > Import > Maven > Existing Maven Projects**.
3. Select the extracted `ims-module7/ims-backend` folder containing `pom.xml`, tick the Maven project and click Finish. If an existing project with the same name prevents import, use a separate workspace or remove the old project from Eclipse without deleting its files.
4. Select Java/JDK 21. Install dependencies via Maven > Update Project.
5. Start MySQL and use the existing local database `ims_db`. If it does not exist, run `CREATE DATABASE IF NOT EXISTS ims_db;`. For an existing database, run the read-only checks from `ims-backend/database/module2-preflight.sql` before first startup, resolve duplicate names, and back up data. The project keeps existing tables and IDs.
6. In Eclipse Run Configurations > Java Application > ImsBackendApplication > Environment, add local database settings:
   - DB_URL=jdbc:mysql://localhost:3306/ims_db
   - DB_USER=root (or your local MySQL username)
   - DB_PASSWORD=your local MySQL password
   - ADMIN_EMAIL=your chosen admin email
   - ADMIN_PASSWORD=your own unique strong password (8+ characters, maximum 72 UTF-8 bytes)
   - MAIL_MODE=console (local testing only)
   The bootstrap creates a verified administrator only if the email does not already exist. If you reuse your local database, use the existing login. Never put credentials in Git.
7. Run ImsBackendApplication.java as Java Application or Spring Boot App. Local port 8080.
8. Verify Hibernate created the `is_active` column and name unique index in `client_groups`. If not, use the manual fallback comments in the preflight SQL for missing items only. Do not drop tables or data.

## 2. Start React in VS Code
Open the extracted `ims-module7/mis-frontend` folder with package.json.
```powershell
npm install
npm run dev -- --port 5173 --strictPort
```
Open http://localhost:5173. The frontend proxies /api to the Spring Boot server. Login as an administrator and select Sales & Billing > Estimate Management.

## 3. Module 1
Registration, verification, login, session/CSRF, forgot/reset password, Admin/Sales role control and logout are retained. Local console mail preview can be used with the Eclipse console only. It does not send real email. The SMTP option remains from Module 1; Render's free web service needs an email provider REST API for real delivery. That adaptation has not been performed. Do not use local console mode for public production email flows because it logs secret links. The live deployment should not be represented as fully email-enabled until this is addressed and tested.

## 4. Module 2
- Unique automatically generated group ID (compatible with existing string IDs).
- Case-insensitive unique, required group name.
- Dashboard, search and active/inactive filter.
- Add and update name; return to the group dashboard on success.
- Guard soft deletion with direct chain link and chain-linked client checks.
- Preserve records, reactivate, prevent selecting inactive groups for new clients.
- Administrator writes; Sales read-only.
- Existing group, chain and client table structures remain compatible with the previous project.

See README-MODULE-2.md for API, migration and test details.

## 5. Module 3
See README-MODULE-3.md for chain/company features, schema compatibility, migration and testing. Back up the database and use module3-preflight.sql before first startup.

## 6. Existing GitHub and Render
This complete source snapshot is based on the previous project files provided in chat, not a new clone of your live repository. To keep your repository history, copy the contents into the original local Git project root, leaving its .git folder untouched. Review changes, retain any customizations and secrets stored outside Git, then commit and push:
```powershell
git status
git add .
git commit -m "Complete Module 7 - Invoice Management"
git push origin main
```
Do not run git init if you already have your project connected to GitHub.

Keep the existing Render Docker Web Service and Railway database. The supplied Dockerfile compiles the React project and places its build into Spring Boot's static resources. Same-origin /api routes continue working.
Keep the existing Render variables: DB_URL, DB_USER, DB_PASSWORD, SERVER_ADDRESS=0.0.0.0, COOKIE_SECURE=true, ADMIN_EMAIL, ADMIN_PASSWORD, FRONTEND_URL and CORS_ORIGINS (actual hosted URL). PORT is provided by Render; Docker defaults to 10000. Do not create a second server/database. Before production deployment back up the cloud MySQL database and run the preflight checks. Free hosting sleeps and does not guarantee 24/7 availability. Retest login, customer setup, estimates and billing on the hosted application after deploying.

## 7. Verification and limitations
React production build verified. New integration tests are provided in the backend; Maven was not installed in the workspace so these tests and the Docker build were not executed. Real MySQL, browser interactions and deployment are not verified. Before deploying, run the chain, group, brand, zone and authentication/billing tests with Eclipse or Maven. Sample GST/payroll/invoice functionality is illustrative, not statutory compliance/payment integration.

## References
- CodeB supplied Login and Registration and Group Management instructions.
- https://docs.spring.io/spring-boot/
- https://react.dev/learn
- https://render.com/docs/docker
- https://render.com/docs/outbound-connections

## Module 4 - Brand Management
See [README-MODULE-4.md](README-MODULE-4.md) for the Brand Management workflow, database compatibility notes, test steps and deployment guidance.

## Module 5 - Zone Management
See [README-MODULE-5.md](README-MODULE-5.md) for setup, database compatibility, testing and deployment. The earlier basic Subzones screen is now replaced by Zone Management.

## Module 6 - Estimate Management
See [README-MODULE-6.md](README-MODULE-6.md) for requirements, database verification, test steps and deployment.

## Module 7 - Invoice Management
See [README-MODULE-7.md](README-MODULE-7.md). Partial and full payments now create/update a cumulative invoice; real PDF download and recipient email workflow replace the earlier invoice preview. Earlier module README files are retained as historical descriptions, and Module 7 supersedes their billing behavior.
