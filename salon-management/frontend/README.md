# Salon Management System

Salon Management is a salon booking and operations system with a React web frontend and a separate Spring Boot REST API. Customers can explore services and book appointments; stylists have a staff portal; administrators manage salon operations.

## Applications and technologies

| Application | Technologies | Project location |
| --- | --- | --- |
| Frontend | React 18, Create React App (`react-scripts`), Axios, Chart.js, QR Code | This project |
| Backend | Java 21, Spring Boot, Spring Web MVC, Spring Security, JWT, Bean Validation, Spring Data JPA, Hibernate | `E:\virtualbox\salon-management\salon-management` |
| Database | PostgreSQL for the running API; H2 in-memory database for backend tests | Configured by the backend |

The frontend is a single-page app with public, customer, staff, and administrator views. The backend exposes JSON endpoints under `/api/v1`, persists salon data, and handles authorization and mobile-money payment workflows.

## Requirements

- Node.js and npm
- Java 21 or later
- PostgreSQL
- Maven, or use the backend project's `mvnw.cmd` wrapper

## Configuration

### Backend

Create the PostgreSQL database once:

```powershell
psql -U postgres -f .\database\create-database.sql
```

The backend defaults to port `8081` and database `salon_db`. Set environment variables in the backend process before starting it:

| Variable | Purpose |
| --- | --- |
| `DB_URL` | JDBC URL; default is `jdbc:postgresql://localhost:5432/salon_db` |
| `DB_USERNAME` | PostgreSQL user; default is `postgres` |
| `DB_PASSWORD` | Password for the PostgreSQL user |
| `SERVER_PORT` | API port; default is `8081` |
| `JWT_SECRET` | Signing secret; configure a random value of at least 32 characters |
| `CORS_ALLOWED_ORIGINS` | Comma-separated frontend origins; defaults include localhost ports 3000 and 3001 |
| `INITIAL_ADMIN_EMAIL` | Email for creating the initial administrator account |
| `INITIAL_ADMIN_PASSWORD` | Initial administrator password, 12–72 characters |
| `PAYMENT_MODE` | Use `demo` for simulated payments or `live` for configured provider payments |

For live MTN or Airtel Money collections, configure the provider credentials documented in the backend README. Keep database passwords, JWT secrets, administrator credentials, and provider credentials in the backend environment; do not commit them or expose them through frontend variables. Explicitly set `DB_PASSWORD` and `JWT_SECRET` rather than relying on any source-level defaults.

### Frontend

The API base URL defaults to `http://localhost:8081/api/v1`. To use another API URL, create a `.env` file in this project root:

```dotenv
REACT_APP_API_URL=http://localhost:8081/api/v1
```

Restart the frontend after changing `.env`. Values prefixed with `REACT_APP_` are included in the browser build; never put secrets in frontend configuration.

## Run both applications

Start PostgreSQL first. Then use two terminals.

### 1. Start the backend

In the backend project directory:

```powershell
Set-Location 'E:\virtualbox\salon-management\salon-management'
$env:DB_PASSWORD = '<your-local-postgres-password>'
$env:JWT_SECRET = '<random-secret-at-least-32-characters>'
$env:PAYMENT_MODE = 'demo'
$env:INITIAL_ADMIN_EMAIL = '<your-admin-email>'
$env:INITIAL_ADMIN_PASSWORD = '<unique-password-12-to-72-characters>'
mvn spring-boot:run
```

Replace every placeholder before running. If Maven is not installed or `mvn` is not recognized, use the included wrapper instead:

```powershell
.\mvnw.cmd spring-boot:run
```

The API should be available at `http://localhost:8081/api/v1`. `PAYMENT_MODE=demo` is suitable for local testing and does not make a real charge.

### 2. Start the frontend

In a second terminal:

```powershell
Set-Location 'C:\Users\user\salon management react'
npm install
npm start
```

Open `http://localhost:3000`. If the API is unavailable, the frontend shows a notice and uses browser-cached/sample data where available.

## Useful commands

Frontend:

```powershell
npm run build
```

Backend tests (use the wrapper if Maven is not installed):

```powershell
Set-Location 'E:\virtualbox\salon-management\salon-management'
.\mvnw.cmd test
```

Backend tests use H2; the running API uses PostgreSQL.

## Documentation and screenshots

See the [interface and workflow guide](docs/USER-GUIDE.md) for screenshots and step-by-step descriptions of key functions. The [PDF technical report](docs/salon-management-frontend-backend-report.pdf) summarizes the architecture, API integration, screenshots, and verification results.

## Backend API overview

The frontend uses these main resource groups:

- Authentication and customer profiles: `/auth`
- Services and stylists: `/services`, `/stylists`
- Appointment booking, availability, rescheduling, and status: `/appointments`
- Customer management and staff assignments: `/customers`, `/staff`
- Payment initiation, mode, and status: `/payments`

See the backend project's README for the full endpoint table, authorization rules, and payment-provider configuration.
