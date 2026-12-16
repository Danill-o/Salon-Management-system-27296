

?    # Salon Management System

A full-stack salon booking and operations application. Customers browse services and book appointments online, stylists manage their own schedule, and administrators run the salon from one dashboard. Prices are in Rwandan francs (RWF) and payments use MTN Mobile Money and Airtel Money.

| Layer | Technology |
| --- | --- |
| Frontend | React 18, react-scripts 5, Chart.js, axios, QR codes |
| Backend | Spring Boot 4.2, Java 21, Spring Security (JWT), Spring Data JPA |
| Database | PostgreSQL (`salon_db`); H2 in memory for tests |
| Payments | MTN MoMo and Airtel Money, with a demo mode for local testing |

## Screenshots

| Public homepage | Administrator sign-in | Stylist dashboard |
| --- | --- | --- |
| ![Homepage](./docs/screenshots/homepage.png) | ![Admin access](./docs/screenshots/admin-access.png) | ![Stylist dashboard](./docs/screenshots/stylist-dashboard.png) |

## Features

- **Online booking** with live availability, so a stylist cannot be double-booked.
- **Three workspaces:** public and customer area, stylist workspace, and administrator dashboard.
- **Mobile-money payments** started by the backend; an appointment is confirmed only after the provider confirms payment.
- **Staff-to-service assignment** so each stylist performs only the services assigned to them.
- **Admin tools** for services, staff, customers, bookings, payments, inventory, expenses, reviews, reports, analytics, notifications and settings.
- **Security:** stateless JWT authentication, BCrypt password hashes, role-based endpoint rules and validated requests.

## Project structure

```text
salon management react/          # React client
├── src/
│   ├── App.jsx                  # App shell and hash-based routing
│   ├── components/              # Booking form, checkout, reschedule dialog
│   ├── lib/                     # api.js (HTTP client), auth, salon helpers
│   └── pages/                   # Home, Account, Stylist, admin/*
├── docs/screenshots/            # Screenshots used in this README
└── PROJECT-STRUCTURE-AND-DATABASE.md

salon-management/                # Spring Boot API
├── database/                    # create-database.sql and migrations
├── src/main/java/.../
│   ├── Config/                  # Security, CORS, initial admin, sample data
│   ├── Controller/              # REST controllers and DTOs
│   ├── Model/                   # JPA entities
│   ├── Repository/              # Spring Data repositories
│   └── Service/                 # Business rules and payment gateway
└── src/test/                    # Integration tests (H2)
```

## Requirements

- Java 21
- PostgreSQL
- Node.js and npm

## Getting started

### 1. Database

Create the database once, using `database/create-database.sql` or:

```sql
CREATE DATABASE salon_db;
```

Hibernate creates the tables on first start. The `staff_services` table is also provided as a migration in `database/migrations/`.

### 2. Backend

From the `salon-management` folder:

```powershell
$env:DB_PASSWORD = "your-local-postgres-password"
$env:JWT_SECRET = "a-random-secret-of-at-least-32-characters"
$env:INITIAL_ADMIN_EMAIL = "admin@example.com"
$env:INITIAL_ADMIN_PASSWORD = "a-unique-password-of-12-to-72-characters"
$env:PAYMENT_MODE = "demo"
.\mvnw.cmd spring-boot:run
```

The API runs at `http://localhost:8081`. On an empty database it seeds a small catalogue of services and stylists.

### 3. Frontend

From the `salon management react` folder:

```powershell
npm install
npm start
```

The app opens at `http://localhost:3000` and uses `http://localhost:8081/api/v1` by default. Set `REACT_APP_API_URL` in a root `.env` file to change it.

## Configuration

| Variable | Purpose | Default |
| --- | --- | --- |
| `DB_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/salon_db` |
| `DB_USERNAME` | Database user | `postgres` |
| `DB_PASSWORD` | Database password | set it yourself |
| `JWT_SECRET` | Token signing secret (32+ characters) | set it yourself |
| `SERVER_PORT` | API port | `8081` |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins | localhost on ports 3000 and 3001 |
| `INITIAL_ADMIN_EMAIL`, `INITIAL_ADMIN_PASSWORD` | Creates the first administrator at start-up | none |
| `PAYMENT_MODE` | `demo` simulates payments; `live` uses real providers | `live` |
| `MTN_MOMO_SUBSCRIPTION_KEY`, `MTN_MOMO_API_USER`, `MTN_MOMO_API_KEY` | MTN collection credentials | none |
| `AIRTEL_CLIENT_ID`, `AIRTEL_CLIENT_SECRET` | Airtel credentials | none |

Keep all secrets in the backend environment. Never put them in the React app or in source control.

## Roles and access

| Role | Can do |
| --- | --- |
| Public | Register, log in, read services and stylists, check availability |
| `CUSTOMER` | Book appointments, pay, manage own profile |
| `STYLIST` | View and manage appointments, see assigned services |
| `ADMIN` | Everything, plus manage services, stylists, customers, staff assignments and the payment ledger |

Public registration creates customer accounts only. Administrator accounts come from the backend environment settings.

## REST API

Base URL: `http://localhost:8081/api/v1`. All requests and responses use JSON.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | `/auth/register`, `/auth/login` | Register or sign in and receive a bearer token |
| GET, PUT | `/auth/me` | Read or update the signed-in profile |
| GET, POST | `/services`, `/stylists`, `/customers` | List or create |
| PUT, DELETE | `/services/{id}`, `/stylists/{id}`, `/customers/{id}` | Update or delete |
| GET | `/appointments/availability?serviceId=&stylistId=&date=` | Open start times |
| GET, POST | `/appointments` | List or book |
| PATCH | `/appointments/{id}/status` | Change status |
| PUT | `/appointments/{id}/reschedule` | Reschedule |
| DELETE | `/appointments/{id}` | Delete |
| POST | `/payments` | Start an MTN MoMo or Airtel Money payment |
| GET | `/payments/{id}` | Poll a payment with the `X-Payment-Token` header |
| GET | `/payments`, `/payments/mode` | Payment ledger (admin) and payment mode |

Validation errors return HTTP 400 with field details. Conflicts, such as a taken time slot, return HTTP 409.

 Database

Seven tables: `salon_services`, `stylists`, `customers`, `user_accounts`, `appointments`, `payments` and `staff_services`. Appointments keep snapshots of the customer name, stylist name, service price and duration, so history stays accurate after changes. See `PROJECT-STRUCTURE-AND-DATABASE.md` for the full table details and ER diagram.

Testing

powershell
# Backend (uses an in-memory H2 database)
.\mvnw.cmd test

# Frontend production build
npm run build


## Known limitations

- Inventory, expenses, settings and reviews are still stored in the browser rather than the API.
- `ddl-auto=update` is used for local convenience; use reviewed migrations in production.
- Remove any fallback secrets from `application.properties` and require environment variables before deploying.
