# Order Service (port 8083)

## Run (PowerShell)
Start MySQL, then Identity (8081), Vehicle (8082), then this service.

    $env:DB_PASSWORD="your_mysql_password"
    $env:JWT_SECRET="same value as app.jwt.secret in Identity Service"
    .\mvnw.cmd test
    .\mvnw.cmd spring-boot:run

## Endpoints (Authorization: Bearer <token>)
| Method | Path | Who |
|---|---|---|
| POST | /api/bookings | any user |
| GET | /api/bookings?status= | own bookings |
| GET | /api/bookings/history | own completed and cancelled |
| GET, PUT | /api/bookings/{id} | owner of booking, ADMIN |
| POST | /api/bookings/{id}/cancel | owner of booking, ADMIN |
| POST | /api/bookings/{id}/confirm, /complete | ADMIN |
| GET | /api/admin/bookings?status= | ADMIN |

## Create request
    {"vehicleId":1,"rentalType":"DAILY","startTime":"2027-02-01T10:00:00Z","endTime":"2027-02-03T10:00:00Z"}

## Response (201)
    {"id":1,"userId":3,"vehicleId":1,"vehicleName":"Ather 450X","rentalType":"DAILY",
     "startTime":"2027-02-01T10:00:00Z","endTime":"2027-02-03T10:00:00Z","billedUnits":2,
     "unitPrice":500.00,"totalPrice":1000.00,"securityDeposit":0.00,"status":"PENDING"}

## Error
    {"timestamp":"...","status":409,"message":"Vehicle is already booked for this period","validationErrors":null}

## Test script
With a token and an approved, active vehicle:

    .\test-api.ps1 -Token "<jwt>" -VehicleId 1
