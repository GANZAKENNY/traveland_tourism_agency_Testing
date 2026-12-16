# Traveland Tourism Agency

Full-stack system for the Travel and Tourism Agency SRS:

| Part | Tech | Folder |
|------|------|--------|
| REST API | Spring Boot 4, Spring Data JPA, Spring Security (JWT), Bean Validation | `backend/` |
| Database | PostgreSQL | — |
| Web client | React 19 + Vite + React Router | `frontend/` |

## Running it

### 1. Database
Create a PostgreSQL database called `traveland_tourism_agency`. Tables are created automatically
(`ddl-auto=update`). Connection settings live in `backend/src/main/resources/application.properties`
and can be overridden with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

### 2. Backend (port 8080)
```bash
cd backend
./mvnw spring-boot:run        # or: mvn spring-boot:run
./mvnw test                   # tests use an in-memory H2 database
```
Set `JWT_SECRET` (32+ characters) for anything other than local development.

### 3. Frontend (port 5173)
```bash
cd frontend
npm install
npm run dev
```
Open http://localhost:5173, sign up, then log in. Vite forwards `/api` to `http://localhost:8080`.

## Authentication (SRS section 9)
* `POST /api/auth/register` – `{fullName, email, password, confirmPassword}`; password ≥ 8 chars with a letter and a digit; email unique; stored as BCrypt hash.
* `POST /api/auth/login` – `{email, password}` → `{token, tokenType, expiresAt, user}`. Bad credentials always return `401 "Invalid email or password"`.
* After `app.security.max-failed-attempts` (5) consecutive failures the account is locked for `app.security.lock-duration-minutes` (15) → `429`.
* `GET /api/auth/me`, `POST /api/auth/logout`.
* Every other `/api/**` endpoint needs `Authorization: Bearer <token>`; a missing, invalid or expired token returns `401`.

In Postman: call login, then set the collection's auth to *Bearer Token* with the returned token.

## API overview (SRS sections 1–8)
| Resource | Endpoints |
|----------|-----------|
| Languages | `POST /api/languages/save`, `GET /all`, `GET /unused`, `GET /{id}`, `PUT /update/{id}`, `DELETE /delete/{id}` |
| Vehicles | `POST /api/vehicles/save`, `GET /all`, `GET /free`, `GET /{id}`, `PUT /update/{id}`, `DELETE /delete/{id}` |
| Tourists | `POST /api/tourists/save`, `GET /all`, `GET /by-nationality?nationality=`, `GET /of-tour-guide/{guideId}`, `GET /{id}`, `PUT /update/{id}`, `DELETE /delete/{id}` |
| Tour guides | `POST /api/tour-guides/save`, `GET /all`, `GET /by-language?name=`, `GET /{id}`, `PUT /{id}/languages/{languageId}`, `PATCH /{id}/vehicle?fleetNumber=`, `PUT /update/{id}`, `DELETE /delete/{id}` |
| Bookings | `POST /api/tour-bookings/save`, `GET /all`, `GET /by-status?status=`, `GET /between?start=&end=`, `GET /stats/by-status`, `PATCH /cancel-day?tourGuideId=&date=`, `GET /page?page=&size=&sort=field,asc\|desc`, `GET /{id}`, `PUT /update/{id}`, `PATCH /{id}/status?status=`, `DELETE /delete/{id}` |
| Expenses | `POST /api/tour-expenses/save?tourBookingId=`, `GET /all`, `GET /tourist/{passportNumber}`, `DELETE /delete/{id}` |
| Dashboard | `GET /api/dashboard/summary` |

Booking status flow: `BOOKED → PAID → CONDUCTED`, and `BOOKED`/`PAID → CANCELLED`. Expenses can only be recorded for `CONDUCTED` bookings.
Validation errors come back as `400 {status, message, errors: {field: message}}`.

## Frontend structure
```
frontend/src
├── api/            one module per resource + client.js (fetch wrapper, JWT, error handling)
├── context/        AuthContext (login, logout, token expiry, 401 handling)
├── hooks/          useAsync, useForm, useNotice
├── utils/          formatting and validation helpers
├── components/
│   ├── common/     Button, FormField, SelectField, Modal, ConfirmDialog, DataTable, Pagination, StatusBadge, ...
│   ├── layout/     AppLayout, Sidebar, Topbar
│   ├── routing/    ProtectedRoute, PublicOnlyRoute
│   ├── auth/       AuthLayout, LoginForm, SignupForm, PasswordInput
│   ├── dashboard/  StatCard, StatusChart
│   └── languages/ vehicles/ tourists/ guides/ bookings/ expenses/   feature forms and tables
└── pages/          one page per route, combines the feature components
```
