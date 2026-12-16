# Salon Management backend

Spring Boot REST API for the React salon-management app. The API persists services, stylists, customers, appointments, and payment attempts with Spring Data JPA and PostgreSQL. On an empty database it seeds a small service and stylist catalogue so the frontend can be used immediately.

## Requirements

- Java 21
- PostgreSQL
- Node.js for the React frontend in `C:\Users\user\salon management react`

## Database setup

Create the PostgreSQL database used by the backend by running [`database/create-database.sql`](./database/create-database.sql) once, or execute:

```sql
CREATE DATABASE salon_db;
```

The backend defaults to `localhost:5432`, database `salon_db`, and username `postgres`. Set your local PostgreSQL password in the environment rather than storing it in the project:

- `DB_URL` (default `jdbc:postgresql://localhost:5432/salon_db`)
- `DB_USERNAME` (default `postgres`)
- `DB_PASSWORD` (default empty; set it to the password for your local PostgreSQL user)
- `SERVER_PORT` (default `8081`)
- `CORS_ALLOWED_ORIGINS` (comma-separated; defaults to localhost and 127.0.0.1 on frontend ports 3000 and 3001)

Hibernate creates or updates the tables on startup. The PostgreSQL user needs permission to create and update tables in this database.

## Run

From this directory:

```powershell
$env:DB_PASSWORD = "your-local-postgres-password"
$env:JWT_SECRET = "set-a-random-secret-with-at-least-32-characters"
$env:PAYMENT_MODE = "demo"
$env:INITIAL_ADMIN_EMAIL = "admin@example.com"
$env:INITIAL_ADMIN_PASSWORD = "set-a-unique-password-of-12-to-72-characters"
.\mvnw.cmd spring-boot:run
```

`JWT_SECRET` is required and must be at least 32 characters. Keep it and the initial administrator credentials in the backend environment, never in the React app or source control. The administrator is created only when the configured email does not already have an account. Public registration creates customer accounts only; administrator and stylist accounts are not publicly registerable.

`PAYMENT_MODE=demo` simulates payments locally without contacting MTN or Airtel. The checkout labels each simulation, does not confirm the appointment, and excludes it from real revenue records. For real collections, set `PAYMENT_MODE=live` (the default) and configure the provider credentials below.

The default initial administrator email is `admin15353@gmail.com`, and an initial administrator password must be configured before startup. The password must be 12-72 characters. To skip initial administrator creation, explicitly set both `INITIAL_ADMIN_EMAIL` and `INITIAL_ADMIN_PASSWORD` to empty values; existing accounts are left unchanged.

In a second terminal, start the React app from `C:\Users\user\salon management react`:

```powershell
npm start
```

The frontend reads services, stylists, customers, and appointments from the API at `http://localhost:8081/api/v1` by default. Set `REACT_APP_API_URL` in the frontend's root `.env` file to use a different API URL.

## REST API

All responses and request bodies use JSON.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | `/api/v1/auth/register` | Register a customer and issue a bearer token |
| POST | `/api/v1/auth/login` | Sign in and issue a bearer token |
| GET, PUT | `/api/v1/auth/me` | Read or update the authenticated customer profile |
| GET, POST | `/api/v1/services` | List or create services |
| PUT, DELETE | `/api/v1/services/{id}` | Update or delete a service |
| GET, POST | `/api/v1/stylists` | List or create stylists |
| PUT, DELETE | `/api/v1/stylists/{id}` | Update or delete a stylist |
| GET, POST | `/api/v1/customers` | List or create customers |
| PUT, DELETE | `/api/v1/customers/{id}` | Update or delete a customer |
| GET | `/api/v1/appointments` | List appointments |
| GET | `/api/v1/appointments/{id}` | Get an appointment |
| GET | `/api/v1/appointments/availability?serviceId={uuid}&stylistId={uuid}&date=YYYY-MM-DD` | Get available start times |
| POST | `/api/v1/appointments` | Book an appointment |
| PATCH | `/api/v1/appointments/{id}/status` | Change appointment status |
| PUT | `/api/v1/appointments/{id}/reschedule` | Reschedule an appointment |
| DELETE | `/api/v1/appointments/{id}` | Delete an appointment |
| GET | `/api/v1/payments` | List provider-confirmed payments |
| POST | `/api/v1/payments` | Request MTN MoMo or Airtel Money payment for an appointment |
| GET | `/api/v1/payments/{id}` | Check payment status using the `X-Payment-Token` header |
| GET | `/api/v1/payments/mode` | Check whether checkout is in demo mode |

Validation errors return HTTP 400 with a `message` and field-level `details`. Conflicts (such as a taken time slot or deleting a service with appointment history) return HTTP 409.

The API uses stateless JWT bearer authentication. Customer registration and login are public; catalog reads and appointment availability are public. Booking and payment initiation require a customer token, catalog/customer management and payment-ledger access require an admin token, and appointment management requires a staff/admin token. Payment status polling uses its one-time payment token. Passwords are stored as BCrypt hashes. A legacy customer/appointment phone cannot be claimed through public registration; an operator must verify identity before linking an existing record. Existing browser-only accounts need to register again.

Mobile-money collection is initiated by the backend. The frontend never receives provider credentials and never marks a payment paid by itself. The API polls the provider and automatically records a successful payment and confirms the appointment when the provider reports success.

The payment request body is `{ "appointmentId": "<uuid>", "method": "MTN Mobile Money", "phone": "+250 788 123 456" }`; use `"Airtel Money"` for Airtel. The payer phone must match the phone on the appointment. In live mode, only provider confirmation changes a payment to `SUCCESSFUL`. In demo mode, checkout returns `DEMO_SUCCESSFUL`; that status is visibly marked as simulated, does not contact a provider, and is excluded from appointment settlement and revenue.

Configure credentials in the backend process environment (do not commit them):

| Variable | Purpose |
| --- | --- |
| `MTN_MOMO_BASE_URL` | MTN API base URL; defaults to sandbox |
| `MTN_MOMO_TARGET_ENVIRONMENT` | MTN environment; defaults to `sandbox` |
| `MTN_MOMO_SUBSCRIPTION_KEY`, `MTN_MOMO_API_USER`, `MTN_MOMO_API_KEY` | MTN collection API credentials |
| `AIRTEL_MONEY_BASE_URL` | Airtel API base URL; defaults to UAT |
| `AIRTEL_CLIENT_ID`, `AIRTEL_CLIENT_SECRET` | Airtel API credentials |
| `PAYMENT_RECONCILE_INTERVAL_MS` | Provider status-check interval; defaults to 15000 ms |
| `PAYMENT_MODE` | `demo` simulates a payment without charging, confirming, or recording real revenue; `live` (default) uses configured providers |

Set provider credentials in the backend process environment before startup, then restart the backend after changing them. The backend does not send an MTN request unless the subscription key, API user, and API key are all configured. Keep these values out of source control and the frontend environment.

Use the provider's production URL and production credentials before accepting live money. Without valid merchant credentials, payment attempts are rejected and are not recorded as paid.

## Tests

```powershell
.\mvnw.cmd test
```

Tests use an in-memory H2 database; running the application uses PostgreSQL.
