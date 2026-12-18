# PayLink smoke test - run from PowerShell:  .\smoke-test.ps1
$base = "http://localhost:8080"
$staff = @{ "X-Api-Key" = "local-staff-key" }
function Step($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }
function Json($o) { $o | ConvertTo-Json -Depth 6 }

Step "1) Create customer"
$phone = "+2010" + (Get-Random -Minimum 10000000 -Maximum 99999999)
$body = @{ name = "Test User"; phone = $phone; email = "test@example.com" } | ConvertTo-Json
$c = Invoke-RestMethod -Method Post -Uri "$base/api/accounts" -ContentType "application/json" -Body $body
Json $c
$cid = $c.customerId; if (-not $cid) { $cid = $c.id }; if (-not $cid) { $cid = $c.customerID }
Write-Host "customerId = $cid"

Step "2) Top up wallet 500.00"
$body = @{ amount = 500.00; reference = "TOPUP-" + (Get-Random) } | ConvertTo-Json
Json (Invoke-RestMethod -Method Post -Uri "$base/api/wallets/$cid/top-ups" -ContentType "application/json" -Body $body)
Json (Invoke-RestMethod -Uri "$base/api/wallets/$cid/balance")

Step "3) Find ELECTRICITY service"
$billers = Invoke-RestMethod -Uri "$base/api/billers"
$b = $billers | Where-Object { $_.Name -eq "ELECTROCO" } | Select-Object -First 1
$bid = $b.BillerID; if (-not $bid) { $bid = $b.billerId }
$svc = Invoke-RestMethod -Uri "$base/api/billers/$bid/services" | Where-Object { $_.Name -eq "ELECTRICITY" } | Select-Object -First 1
$sid = $svc.ServiceID; if (-not $sid) { $sid = $svc.serviceId }
Write-Host "billerId=$bid serviceId=$sid"

Step "4) Pay 100.00 electricity bill"
$body = @{ customerId = [long]$cid; serviceId = [long]$sid; channel = "APP"; billerCode = "ELECTROCO"; serviceCode = "ELECTRICITY"; amount = 100.00 } | ConvertTo-Json
$key = [guid]::NewGuid().ToString()
try {
  $p = Invoke-RestMethod -Method Post -Uri "$base/api/v1/payments" -ContentType "application/json" -Headers @{ "Idempotency-Key" = $key } -Body $body
  Json $p
  $ref = $p.reference
} catch { Write-Host "FAILED: $($_.ErrorDetails.Message)" -ForegroundColor Red }

Step "5) Same request again (idempotency - should return the same payment)"
try { Json (Invoke-RestMethod -Method Post -Uri "$base/api/v1/payments" -ContentType "application/json" -Headers @{ "Idempotency-Key" = $key } -Body $body) } catch { Write-Host "FAILED: $($_.ErrorDetails.Message)" -ForegroundColor Red }

Step "6) Payment status + history (history needs staff key)"
if ($ref) {
  Start-Sleep -Seconds 3
  Json (Invoke-RestMethod -Uri "$base/api/v1/payments/$ref")
  Json (Invoke-RestMethod -Uri "$base/api/v1/payments/$ref/history" -Headers $staff)
}
Step "7) Wallet balance after payment"
Json (Invoke-RestMethod -Uri "$base/api/wallets/$cid/balance")
Write-Host "`nDone. Now run:  docker compose logs app --tail 40" -ForegroundColor Green
