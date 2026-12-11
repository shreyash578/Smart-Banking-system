# Northstar Banking

A local full-stack banking demo with a Spring Boot REST API, React dashboard, JWT authentication, role-based authorization, MySQL persistence, and Docker Compose.

## Run with Docker

1. Copy `.env.example` to `.env` and replace the example database/JWT secrets.
2. Set `GOOGLE_CLIENT_ID` as described below if you want Google sign-in.
3. Run `npm start` from the project root, or double-click `start.bat`.

When Docker is installed, the launcher builds and starts MySQL, Mailpit, the API, and the frontend, then opens `http://localhost:5174`. The local Compose setup seeds demo identities. If Docker is unavailable, it starts the API with a persistent local H2 database and the Vite frontend at `http://localhost:5173`; Maven is downloaded automatically if needed. The API health endpoint is `http://localhost:8080/api/health`.

### Google Sign-In Setup

Google sign-in requires an OAuth 2.0 **Web application** client ID from Google Cloud Console. Add `http://localhost:5174` as an authorized JavaScript origin, then put the client ID (ending in `.apps.googleusercontent.com`) in `GOOGLE_CLIENT_ID` in the root `.env` file. No Google client secret is used by this app. Restart with `npm start` so Docker rebuilds the frontend with the client ID.

When configured, tapping **Continue with Google** opens Google's account chooser. The frontend posts Google's ID token to the API; the API verifies its signature, issuer, audience, expiration, and verified-email claim before issuing the app's JWT. A first-time Google user is created as a customer. For Vite development on port 5173, authorize `http://localhost:5173` too and set `VITE_GOOGLE_CLIENT_ID` in the frontend environment.

Without a client ID, the Google button remains visible and explains the missing setup when tapped; Google cannot authenticate against a placeholder ID.

The local Docker Compose database is initialized with demo identities on its first empty start:

| Role | Email | Password |
| --- | --- | --- |
| Customer | `alex@northstar.bank` | `Customer123!` |
| Customer | `taylor@northstar.bank` | `Customer123!` |
| Admin | `admin@northstar.bank` | `Admin123!` |

Demo passwords are for local development only. Docker Compose requires a `.env` file with unique `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, and `JWT_SECRET` values before it starts. Do not reuse these demo identities or secrets in a hosted environment.

## Deploy on Render

The repo includes `render.yaml` so you can push to GitHub and create a Render Blueprint from the repository. It creates:

- `smart-banking-api` from `backend/Dockerfile`
- `smart-banking-web` from `frontend/Dockerfile`
- `smart-banking-db` as a managed Render PostgreSQL database

Render injects the web service `PORT`, the database connection string, and generated `JWT_SECRET`. The frontend build receives `VITE_API_URL=https://smart-banking-api.onrender.com/api`, and the API allows `https://smart-banking-web.onrender.com` through CORS. If you rename the Render services or use custom domains, update `render.yaml` values for `VITE_API_URL`, `CORS_ALLOWED_ORIGINS`, and `FRONTEND_URL` before syncing the Blueprint.

The Render deployment does not seed the public demo accounts. On an empty database it creates only `INITIAL_ADMIN_EMAIL`; Render generates the initial admin password. Retrieve that secret from the API service's environment settings, sign in, and create customer accounts. The bootstrap account is created only when the database has no users. Keep the generated password private.
If you previously deployed a version that seeded demo users, remove those accounts or change their passwords before exposing the updated service.

For Google sign-in on Render, fill both `GOOGLE_CLIENT_ID` and `VITE_GOOGLE_CLIENT_ID` in the Render dashboard with the same OAuth Web client ID, and add the deployed web URL as an authorized JavaScript origin in Google Cloud Console.

The Blueprint uses Render's free plans for demonstration. Free services may sleep, and free Postgres is not appropriate for durable financial data. Upgrade to a persistent paid database and suitable service plans before storing real user or financial data. Password-reset email also requires configuring a production SMTP provider; the default Mailpit/localhost setup is for local development only.

## Run services separately

Start MySQL 8 and create a database named `smart_banking`. Configure `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, and `JWT_SECRET` for the API, then run:

```powershell
cd backend
mvn spring-boot:run
```

In another terminal:

```powershell
cd frontend
npm install
npm run dev
```

The API also supports PostgreSQL by setting `DATABASE_URL` to a `postgres://` or `postgresql://` URL, or by setting `DB_JDBC_URL` directly. The Vite client uses `http://localhost:8080/api` by default. Override it with `VITE_API_URL` if the API is hosted elsewhere. For Google sign-in in this separate-process setup, set `VITE_GOOGLE_CLIENT_ID` in the frontend environment and `GOOGLE_CLIENT_ID` in the backend process environment to the same Web client ID. Run `npm run build` for a production client build and `mvn test` for API tests. Mailpit's local inbox is at `http://localhost:8025`; password-reset emails are delivered there in the Compose setup.

## API overview

- `POST /api/auth/login` authenticates a user and returns a signed bearer token.
- `POST /api/auth/google` verifies a Google ID token and returns a signed bearer token.
- `POST /api/auth/password/forgot` sends a one-time password-reset link without disclosing whether an email exists.
- `POST /api/auth/password/reset` validates and consumes a reset token and updates the password.
- `GET /api/auth/me` returns the authenticated profile.
- `GET /api/accounts` lists the caller's accounts; admins can view all accounts.
- `GET /api/accounts/{accountId}/transactions` lists account activity with an ownership check.
- `GET /api/transactions/recent` returns the caller's latest ten transactions.
- `POST /api/transactions/transfer` validates and atomically transfers money between accounts.
- `GET /api/admin/summary` and `GET /api/admin/customers` are admin-only.
- `POST /api/admin/customers` and `POST /api/admin/accounts` provision customers and accounts for admins.
- `GET /api/health` is an unauthenticated container health check.

Transfer amounts use decimal arithmetic. Both account rows are locked in consistent ID order within one database transaction; a rejected transfer leaves both balances unchanged. Customer account access is scoped to the authenticated user, while administrative provisioning endpoints require the `ADMIN` role.

## Notes

This is a learning/demo application, not production banking software. It does not connect to a regulated payment rail and must not hold real customer funds. Production use requires, at minimum, independently reviewed immutable double-entry ledgering, idempotent payment processing, step-up authentication and MFA, rate limiting and abuse monitoring, audited administrative actions, fraud and sanctions checks, reconciliation, tested backup and disaster recovery, managed secrets, security monitoring, a production mail provider, versioned database migrations, and regulatory/legal review. The demo initializes schema with Hibernate `update`; use versioned database migrations for shared or production environments. A code change alone cannot make this application safe or compliant for real banking.
