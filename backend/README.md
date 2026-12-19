# Bike Rental Marketplace — Spring Boot Microservices

A full-stack backend microservices project built with **Java 21**, **Spring Boot**, **Spring Security (JWT)**, **Spring Cloud OpenFeign**, and **MySQL 8**.

It connects two-wheeler owners (`OWNER`) who want to rent out bikes, scooters, and electric scooters with renters (`RENTER`) who want to discover available vehicles, while platform administrators (`ADMIN`) verify vehicles and documents.

---

## 1. Project Overview and Purpose

This repository contains the two core backend microservices:

1. **Identity Service (`identity-service`, Port `8081`)** — User registration, OTP verification, password/OTP login, JWT token generation, profile management, and role/account status management.
2. **Vehicle Service (`vehicle-service`, Port `8082`)** — Vehicle listings, pricing, rental rules, EV specifications, accessories, photos, documents, admin verification workflow, status history, availability blocks, maintenance, damage records, and public search.

---

## 2. Microservices Architecture

Each microservice is an independent Spring Boot application with its own MySQL database:

| Service | Port | Database | Responsibilities |
|---|---:|---|---|
| `identity-service` | `8081` | `rental_identity_db` | Authentication, JWT issuance, roles (`RENTER`, `OWNER`, `ADMIN`), account status |
| `vehicle-service` | `8082` | `rental_vehicle_db` | Vehicle CRUD, pricing, photos/docs, lifecycle, availability, maintenance, damage, public search |

---

## 3. How Identity Service Communicates with Vehicle Service (OpenFeign)

1. A user logs in through **Identity Service** (`POST /api/auth/login`) and receives a **JWT** signed with `JWT_SECRET`.
2. The client sends that JWT in the `Authorization: Bearer <token>` header to **Vehicle Service** (`8082`).
3. **Vehicle Service** validates the JWT signature and expiration locally using the **same `JWT_SECRET`**.
4. For state-changing owner and admin actions, `IdentityVerificationService` in Vehicle Service calls Identity Service using **Spring Cloud OpenFeign** (`IdentityClient`):
   - `GET http://localhost:8081/api/users/me` (forwarding the `Authorization: Bearer <token>` header)
5. Identity Service confirms the token is not revoked, the account status is `ACTIVE`, and returns the user's current `id`, `roles`, and `accountStatus`.
6. Vehicle Service fails closed with `401` if the session is invalid/suspended or `503` if Identity Service is unreachable.

> **Important:** `JWT_SECRET` **must be identical** in both Identity Service and Vehicle Service (a Base64-encoded string that decodes to at least 32 bytes).

---

## 4. Software Requirements

- **Java 21** (`java -version`)
- **MySQL 8.x** (running on `localhost:3306`)
- **Maven Wrapper** (`.\mvnw.cmd` on Windows, `./mvnw` on macOS/Linux — no separate Maven installation needed)
- Postman / `curl` / PowerShell `Invoke-RestMethod` for API testing

---

## 5. Database Creation Instructions

Open MySQL Workbench or MySQL CLI and create the two empty databases (Hibernate creates tables automatically on startup):

```sql
CREATE DATABASE IF NOT EXISTS rental_identity_db;
CREATE DATABASE IF NOT EXISTS rental_vehicle_db;
```

---

## 6. Environment Variable Configuration

Set these environment variables in your terminal (or IntelliJ Run Configuration) before starting the services. **Never commit real passwords or secrets.**

### PowerShell Example (Windows)

Use the **exact same `JWT_SECRET`** in both terminals!

```powershell
# Database credentials
$env:DB_USERNAME="your_mysql_username"
$env:DB_PASSWORD="your_mysql_password"

# Shared Base64 JWT secret (must decode to at least 32 bytes and match in BOTH services)
# Example generator in PowerShell:
# [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
$env:JWT_SECRET="ReplaceWithYourOwnGeneratedBase64SecretKey32Bytes=="
```

**Additional variables needed by Identity Service (for creating the first ADMIN on first startup):**

```powershell
$env:ADMIN_FULL_NAME="Platform Admin"
$env:ADMIN_EMAIL="admin@example.com"
$env:ADMIN_MOBILE="9876543210"
$env:ADMIN_PASSWORD="ChangeMe@1234"
```

**Optional variables for Vehicle Service:**

```powershell
$env:IDENTITY_BASE_URL="http://localhost:8081"
$env:VEHICLE_UPLOAD_DIR="uploads"
```

---

## 7. How to Run Identity Service (Port 8081)

**Start Identity Service FIRST** so Vehicle Service can verify sessions against it.

```powershell
cd identity-service
.\mvnw.cmd spring-boot:run
```

On Linux/macOS: `./mvnw spring-boot:run`

Wait until you see: `Started IdentityServiceApplication` on port `8081`.

---

## 8. How to Run Vehicle Service (Port 8082)

Open a **second terminal**, set `DB_USERNAME`, `DB_PASSWORD`, and the **same `JWT_SECRET`**, then run:

```powershell
cd vehicle-service
.\mvnw.cmd spring-boot:run
```

Wait until you see: `Started VehicleServiceApplication` on port `8082`.

---

## 9. How to Test the APIs

### Step 1: Register an Owner (Identity Service — `8081`)
`POST http://localhost:8081/api/auth/register`
```json
{
  "fullName": "Rahul Sharma",
  "email": "rahul@example.com",
  "mobile": "9876543211",
  "password": "OwnerPass@123",
  "roles": ["OWNER"]
}
```
Check the **Identity Service console logs** — OTPs are printed there in development (`[DEV ONLY] EMAIL_VERIFICATION OTP...` and `MOBILE_VERIFICATION OTP...`).

### Step 2: Verify Email & Mobile OTPs (`8081`)
`POST http://localhost:8081/api/auth/otp/verify`
```json
{
  "identifier": "rahul@example.com",
  "otp": "123456"
}
```
Repeat with `"identifier": "9876543211"` and the mobile OTP.

### Step 3: Login to Get JWT (`8081`)
`POST http://localhost:8081/api/auth/login`
```json
{
  "identifier": "rahul@example.com",
  "password": "OwnerPass@123"
}
```
Copy the `token` from the JSON response.

### Step 4: Create a Vehicle (Vehicle Service — `8082`)
`POST http://localhost:8082/api/owner/vehicles`  
Header: `Authorization: Bearer <your-jwt-token>`
```json
{
  "name": "Ather 450X",
  "category": "ELECTRIC_SCOOTER",
  "brand": "Ather",
  "model": "450X",
  "manufacturingYear": 2024,
  "registrationNumber": "MH12AB1234",
  "fuelType": "ELECTRIC",
  "transmission": "AUTOMATIC",
  "seatingCapacity": 2,
  "colour": "White",
  "city": "Pune",
  "area": "Baner",
  "pickupAddress": "Baner Road, Pune",
  "pricing": {
    "dailyPrice": 500.00
  }
}
```

### Step 5: Browse Public Vehicles (`8082`)
`GET http://localhost:8082/api/vehicles?city=Pune`  
*(Only vehicles approved by an `ADMIN` and activated by the `OWNER` appear in public search.)*

---

## 10. Important Execution Order and Troubleshooting

1. **Always start MySQL first**, then **Identity Service (`8081`)**, then **Vehicle Service (`8082`)**.
2. **`503 Service Unavailable` from Vehicle Service:** Identity Service (`8081`) is not running or `IDENTITY_BASE_URL` points to the wrong port.
3. **`401 Unauthorized` across services:** Verify `JWT_SECRET` is **100% identical** in both services (including any trailing `=`) and is valid Base64 decoding to at least 32 bytes.
4. **`403 Forbidden` on `/api/owner/**`:** Make sure the user holds the `OWNER` role and logged in *after* adding the role so their JWT includes `OWNER`.
5. **Startup error on `ADMIN_*` variables:** `ADMIN_FULL_NAME` must be letters/spaces only, `ADMIN_MOBILE` a 10-digit Indian mobile starting with `6–9`, and `ADMIN_PASSWORD` 8+ characters with upper, lower, digit, and special character.
6. **Running automated tests:**
   - Vehicle Service tests use an in-memory H2 database (no MySQL required):
     ```powershell
     cd vehicle-service
     .\mvnw.cmd test
     ```
   - Identity Service tests connect to `rental_identity_db` and require `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, and `ADMIN_*` to be set.
