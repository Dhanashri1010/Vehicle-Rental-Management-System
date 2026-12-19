# Vehicle Service

Manages two-wheeler vehicle listings, rental pricing, rules, EV specifications, accessories, photos, documents, admin verification workflow, status history, availability blocks, maintenance records, damage records, and public vehicle discovery.

- **Port:** `8082`
- **Database:** `rental_vehicle_db`
- **Identity Integration:** Calls Identity Service (`GET /api/users/me`) via Spring Cloud OpenFeign (`IdentityClient`).

## Required Environment Variables

```powershell
$env:DB_USERNAME="your_mysql_username"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="ReplaceWithYourOwnGeneratedBase64SecretKey32Bytes=="
$env:IDENTITY_BASE_URL="http://localhost:8081"
$env:VEHICLE_UPLOAD_DIR="uploads"
```

> `JWT_SECRET` must match Identity Service's `JWT_SECRET`.

## Run & Test

```powershell
# Run unit & integration tests (uses in-memory H2)
.\mvnw.cmd test

# Start service against MySQL
.\mvnw.cmd spring-boot:run
```

## Main API Groups

- `/api/owner/vehicles/**` (`OWNER`) — CRUD, pricing, photos, documents, submit/activate/deactivate/archive, status history, availability blocks, maintenance, damage records
- `/api/admin/vehicles/**` (`ADMIN`) — Pending queue, review details, approve/reject/request-correction, suspend/reactivate, verify/reject documents
- `/api/vehicles/**` (Public) — Search & filter approved active vehicles, view public details, check availability, view non-damage photos
