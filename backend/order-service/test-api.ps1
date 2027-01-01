param([Parameter(Mandatory)][string]$Token, [long]$VehicleId = 1)
$base = "http://localhost:8083/api/bookings"
$headers = @{ Authorization = "Bearer $Token" }
$start = (Get-Date).ToUniversalTime().AddDays(30)
$body = @{ vehicleId = $VehicleId; rentalType = "DAILY"
           startTime = $start.ToString("yyyy-MM-ddTHH:mm:ssZ")
           endTime = $start.AddHours(25).ToString("yyyy-MM-ddTHH:mm:ssZ") } | ConvertTo-Json

Write-Host "1. Create (expect 2 billed units, PENDING)"
$b = Invoke-RestMethod $base -Method Post -Headers $headers -ContentType "application/json" -Body $body
$b | Format-List
Write-Host "2. Same period again (expect 409)"
try { Invoke-RestMethod $base -Method Post -Headers $headers -ContentType "application/json" -Body $body }
catch { Write-Host $_.Exception.Message }
Write-Host "3. Get by id"
Invoke-RestMethod "$base/$($b.id)" -Headers $headers | Format-List
Write-Host "4. Cancel (expect CANCELLED)"
Invoke-RestMethod "$base/$($b.id)/cancel" -Method Post -Headers $headers | Format-List
Write-Host "5. History"
Invoke-RestMethod "$base/history" -Headers $headers | Format-Table id, status, totalPrice
