# Kindred Support Desk

Responsive React + TypeScript frontend for the Spring REST API. The app always uses the backend; there is no mock API or demo sign-in.

## Run locally

1. Configure and start the backend on port `8081` with context path `/api`.
2. Set `REQUIRE_HTTPS=false` and `COOKIE_SECURE=false` for local HTTP development only. Configure the mail settings described below if testing account creation, password reset, or verification.
3. In PowerShell:

   ```powershell
   cd frontend
   Copy-Item .env.example .env.local
   npm install
   npm run dev
   ```

Vite proxies `/api` to `http://localhost:8081`. The frontend API base defaults to `/api`; set `VITE_API_BASE_URL` only when using a different reverse-proxy/API URL. The production frontend and API should be served over HTTPS, preferably on the same origin.

### Backend security configuration

Set these in the backend process environment or deployment secret manager.

- `APP_SECURITY_JWT_SECRET`: Base64-encoded random key with at least 32 bytes.
- `APP_SECURITY_JWT_ISSUER`: expected token issuer.
- `JWT_AUDIENCE`: API audience; defaults to `kindred-support-api`.
- `APP_SECURITY_JWT_ACCESS_TOKEN_TTL_SECONDS`: short-lived access-token lifetime, 60–900 seconds.
- `JWT_KEY_ID`: active signing key id.
- `JWT_PREVIOUS_KEY_ID` and `JWT_PREVIOUS_SECRET`: optional old key accepted during rotation.
- `FRONTEND_ORIGIN`: one exact allowed browser origin; defaults to `http://localhost:5173`.
- `FRONTEND_URL`: public frontend URL used in verification and password-reset links.
- `REQUIRE_HTTPS` and `COOKIE_SECURE`: both default to `true`; disable only for local HTTP development.
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `MAIL_SMTP_AUTH`, `MAIL_STARTTLS`, `MAIL_STARTTLS_REQUIRED`: SMTP delivery configuration. Use authenticated TLS in production.

The backend uses `/api/auth/login` for sign-in and stores the rotating refresh token in an HttpOnly, SameSite=Strict cookie. The short-lived access token remains in frontend memory. On reload, the frontend exchanges the cookie for a new access token; sign-out revokes the server session. Refresh and logout requests use a separate CSRF cookie/header pair. Configure trusted reverse proxies to strip untrusted forwarded headers and set the correct HTTPS scheme.

During key rotation, deploy the new active key id/secret and configure the previous key id/secret for verification. After the maximum access-token lifetime has elapsed, remove the previous key. Refresh tokens are independent of signing keys and continue rotating.

## API behavior

- Every response uses the `{ status, message, data }` envelope; the client unwraps it and reports backend errors.
- Ticket and comment authorship comes from the authenticated JWT, not request-body user IDs. Employees see their own tickets and public comments; support users see tickets assigned to them; admins can see all tickets and internal comments.
- Comment retrieval uses `GET /api/tickets/{ticketId}/comments`.
- The existing API does not provide ticket title/priority/category editing, profile self-editing for non-admins, file uploads, or server-side list filters and pagination. Those UI controls remain unavailable rather than calling mock endpoints.
- Password reset and email verification use expiring, single-use tokens delivered by email. Password reset revokes active sessions.
- Users can register at `/register` with first name, last name, email, department, password, and a requested role. The API only accepts Employee or Support requests, always creates the account with Employee access, and requires email verification. Support requests remain Employee until an administrator approves them in **Manage → Users**. Administrator role is never self-selectable.
- Public registration uses `POST /api/auth/register`; administrators review a Support request with `PATCH /api/users/{id}/role-request` and `{ "approved": true|false }`.
- Support requests are stored in the nullable `users.requested_role` column. Apply a reviewed database migration for this column before deploying the registration change; the backend currently uses Hibernate schema auto-update only as its existing development setup.
- Auth audit events include `AUTH_LOGIN_FAILURE`, `AUTH_SESSION_CREATED`, `AUTH_SESSION_REVOKED`, `AUTH_REFRESH_REUSE_DETECTED`, permission denials, role/status changes, and sensitive ticket actions. Forward these structured events to the organization’s log/alert platform; alert on repeated login failures and any refresh-token reuse event. Secrets, passwords, and raw tokens are not included in application audit messages.

For production, terminate TLS at a trusted reverse proxy, set `REQUIRE_HTTPS=true`, keep secure cookies enabled, apply a request-body limit at the proxy, and restrict database/mail credentials to a secret manager. `application-security.properties` also limits request sizes and sets CORS/security-header defaults. The backend’s current JPA schema mode is `update`; use reviewed database migrations and backups when promoting schema changes.

## Validate

```powershell
npm run build
npm run lint
```

```powershell
cd ..\support-ticket-system
.\mvnw.cmd test
```

## Frontend structure

- `src/app/` — session restoration, route guards, error boundary and toast provider
- `src/components/` — application shell and shared UI
- `src/features/` — tickets, dashboard, profile, admin, login and account-recovery pages
- `src/lib/api/` — typed DTOs, cookie-aware API client, envelope unwrapping and refresh handling
- `src/index.css` — light theme tokens, responsive styles and focus treatment
