# LedgerDesk MIS — Login and Registration update
This is the complete updated project, not a standalone login example. It contains the earlier IMS modules and the new secure authentication/authorization flows.

## Start the backend (Eclipse)
1. Back up your existing project and database. Extract this ZIP in a new folder. Import the inner **ims-backend** folder using File > Import > Maven > Existing Maven Projects; use JDK 21. If the old project has the same Maven name, close/remove it from the Eclipse workspace (do **not** delete your files), or use a separate workspace.
2. MySQL Workbench: execute `CREATE DATABASE IF NOT EXISTS ims_db;` (existing IMS data is left intact; Hibernate will create the new users table).
3. Open `ims-backend/src/main/resources/application.properties`. Set the MySQL password locally or provide DB_PASSWORD as an environment variable.
4. Create the first administrator before starting: in Eclipse Run > Run Configurations > Java Application > ImsBackendApplication > Environment, add ADMIN_EMAIL (your chosen email) and ADMIN_PASSWORD (choose your own unique password of at least 8 characters, at most 72 UTF-8 bytes). The initial administrator is marked verified because it is created by the trusted local operator. If the email already exists, the bootstrap does not change its password or role. Do not commit credentials. No default administrator password is supplied.
5. Run ImsBackendApplication.java > Run As > Java Application. Keep backend running on localhost:8080.

## Start the frontend (VS Code)
Open the inner **mis-frontend** folder containing package.json:
```powershell
npm install
npm run dev -- --port 5173 --strictPort
```
Open http://localhost:5173. The Vite proxy forwards /api to the backend. Use this same localhost address for login and email links. The UI now uses the backend instead of localStorage; previous browser-only demo records are not migrated. Login, registration, verification, reset, logout and all IMS records use backend APIs.

## Email verification and password reset
Default local development mode is MAIL_MODE=console. The Eclipse console prints a **local email preview** containing the verification or password-reset link. This is NOT real email delivery. Do not use console mode in production: these links are secret and must not be exposed in logs. For testing, copy the link into a browser while the React app is running. Verification links expire in 24 hours; reset links in 30 minutes. Both are one-time, randomly generated and stored as hashes.
- Register a sales account, copy verification link, confirm email, then login.
- Forgot password: enter registered email; open reset link, enter new password twice, then sign in.
- Resend verification is available.
- For SMTP email delivery configure Eclipse environment: MAIL_MODE=smtp, MAIL_FROM (authorized sender address), SMTP_HOST, SMTP_PORT, SMTP_USER, SMTP_PASSWORD, SMTP_AUTH=true, SMTP_STARTTLS=true. Use credentials supplied by your mail provider, not a hardcoded password. The app depends on a working SMTP account/network. It does not include one. FRONTEND_URL must be the correct public frontend URL for email links.

## Roles (selected because the PDF does not define each restricted feature)
| Feature | ADMIN | SALES |
|---|---|---|
| Dashboard, customers, sales, estimates, payments, invoices | Yes | Yes (no deletes) |
| Group, chain, brand, subzone | Read/write/delete | Read only |
| HR modules, detailed reports | Yes | No |
| User management (list, add, enable/disable) | Yes | No |
Public registration selects SALES only. Admins can add admin/sales users; they cannot disable their current account. Registered accounts must verify email.
Role checks are enforced server-side and the navigation hides prohibited modules.

## API details
GET /api/auth/csrf obtains a CSRF header name/token and session cookie. Send that token in X-CSRF-TOKEN with every unsafe request. Session ID is changed and CSRF rotated upon login; fetch a fresh CSRF token after login. Use cookies (credentials: include). Do not put session IDs or tokens in localStorage.
POST /api/auth/register (name,email,password,role)
POST /api/auth/login (email,password)
POST /api/auth/verify (token)
POST /api/auth/resend (email)
POST /api/auth/forgot (email)
POST /api/auth/reset (token,password)
GET /api/auth/me
POST /api/auth/logout
GET/POST /api/admin/users
PATCH /api/admin/users/{id}/active (active)
Existing billing/customer/HR APIs remain available according to role.

## Postman
Import the included IMS-Backend.postman_collection.json. Set adminEmail and adminPassword collection variables locally. Run CSRF, admin login, then new CSRF, followed by billing workflow. For registration, verification and reset, use the additional authentication requests. Copy the actual token from the console or email link into the collection variable; never share or commit it.

## Security and testing notes
BCrypt password hashing, server-side sessions (15-minute API inactivity timeout), browser idle logout, CSRF protection, one-time expiring email tokens, session invalidation on password reset/account disable, JSON validation and a single-instance rate limiter. Real email delivery requires SMTP configuration. This is a local-development project, not production-hardened; use HTTPS, Secure session cookies, private secrets, a shared limiter/session store as needed, proper logging, and security review before deployment. Cross-site frontend/backend deployments require a same-site reverse proxy or a reviewed cookie/CSRF strategy; default localhost setup uses a same-origin Vite proxy.
GST/payroll calculations and invoice PDF remain demonstration features, not statutory compliance or real payment gateway integration.
The backend includes H2-based MockMvc tests; the React production build can be run with npm run build. For Eclipse, choose JDK 21 and run Maven test. Real MySQL/SMTP on your computer need separate verification.

## Sources
- Provided Introduction and Functionalities in Login and Registration PDFs, earlier frontend/backend PDFs.
- https://docs.spring.io/spring-security/reference/
- https://docs.spring.io/spring-boot/reference/io/email.html
- https://react.dev/learn
