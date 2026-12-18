# Full manual test of items 1-7.  Run:  powershell -ExecutionPolicy Bypass -File .\test-all.ps1
# Service IDs (from your DB): ELECTRICITY=1 (ELECTROCO), WATER=2 (AQUACO), MOBILE_TOPUP=3 (TOPUPNET)
$base  = "http://localhost:8080"
$staff = @{ "X-Api-Key" = "local-staff-key" }
function Step($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }
function Ok($t)   { Write-Host "PASS: $t" -ForegroundColor Green }
function Bad($t)  { Write-Host "CHECK: $t" -ForegroundColor Yellow }

function New-Customer($amount) {
  $phone = "+2010" + (Get-Random -Minimum 10000000 -Maximum 99999999)
  $c = Invoke-RestMethod -Method Post -Uri "$base/api/accounts" -ContentType "application/json" -Body (@{ name = "Test"; phone = $phone; email = "t@example.com" } | ConvertTo-Json)
  Invoke-RestMethod -Method Post -Uri "$base/api/wallets/$($c.id)/top-ups" -ContentType "application/json" -Body (@{ amount = $amount; reference = "TOPUP-" + (Get-Random) } | ConvertTo-Json) | Out-Null
  return $c.id
}
function Pay($cid, $sid, $biller, $service, $amount) {
  $body = @{ customerId = [long]$cid; serviceId = [long]$sid; channel = "APP"; billerCode = $biller; serviceCode = $service; amount = $amount } | ConvertTo-Json
  try {
    return Invoke-RestMethod -Method Post -Uri "$base/api/v1/payments" -ContentType "application/json" -Headers @{ "Idempotency-Key" = [guid]::NewGuid().ToString() } -Body $body
  } catch {
    $msg = $_.ErrorDetails.Message; if (-not $msg) { $msg = $_.Exception.Message }
    return [pscustomobject]@{ status = "HTTP-ERROR"; message = $msg; paymentReference = $null }
  }
}
function Bal($cid) { Invoke-RestMethod -Uri "$base/api/wallets/$cid/balance" }

# ---------------------------------------------------------------- 1
Step "1) Failed payment + refund (AquaCo rejects > 350)"
$cid = New-Customer 1000
$p = Pay $cid 2 "AQUACO" "WATER" 400.00
$p | ConvertTo-Json
Start-Sleep -Seconds 2
if ($p.paymentReference) {
  (Invoke-RestMethod -Uri "$base/api/v1/payments/$($p.paymentReference)/history" -Headers $staff) | Select-Object previousStatus,newStatus,reason | Format-Table -AutoSize
}
$b = Bal $cid; "balance: available=$($b.available) held=$($b.held)"
if ($b.available -eq 1000 -and $b.held -eq 0) { Ok "money returned after failed payment" } else { Bad "balance not back to 1000 / held 0" }

# ---------------------------------------------------------------- 2
Step "2) TopUpNet (callback after ~60s)"
$cid2 = New-Customer 500
$p2 = Pay $cid2 3 "TOPUPNET" "MOBILE_TOPUP" 50.00
$p2 | ConvertTo-Json
if ($p2.paymentReference) {
  Write-Host "status right now: $((Invoke-RestMethod -Uri "$base/api/v1/payments/$($p2.paymentReference)").status)"
  Write-Host "waiting 75 seconds for the callback..."
  Start-Sleep -Seconds 75
  $s = (Invoke-RestMethod -Uri "$base/api/v1/payments/$($p2.paymentReference)").status
  Write-Host "status after callback: $s"
  if ($s -eq "Completed") { Ok "TopUpNet callback completed the payment" } else { Bad "expected Completed" }
}

# ---------------------------------------------------------------- 3
Step "3) ElectroCo API version in use (set ELECTROCO_API_VERSION=2 in .env, restart, run again)"
$cid3 = New-Customer 500
$p3 = Pay $cid3 1 "ELECTROCO" "ELECTRICITY" 60.00
$p3 | ConvertTo-Json
if ($p3.status -eq "Completed") { Ok "ElectroCo payment completed with the current version" } else { Bad "ElectroCo payment not completed" }

# ---------------------------------------------------------------- 4
Step "4a) Fraud: daily limit for a Basic account (5000)"
$cid4 = New-Customer 20000
$a = Pay $cid4 1 "ELECTROCO" "ELECTRICITY" 4000.00; "first 4000 -> $($a.status)"
$b2 = Pay $cid4 1 "ELECTROCO" "ELECTRICITY" 1500.00; "then 1500 (total 5500) -> $($b2.status) | $($b2.message)"
if ($b2.status -ne "Completed") { Ok "second payment was stopped by the daily limit" } else { Bad "daily limit did NOT stop the payment" }

Step "4b) Fraud: velocity (max 5 payments in 60s, 6th must be rejected)"
$cid5 = New-Customer 1000
1..7 | ForEach-Object { $r = Pay $cid5 1 "ELECTROCO" "ELECTRICITY" 5.00; "payment $_ -> $($r.status) | $($r.message)" }

# ---------------------------------------------------------------- 5
Step "5) Notifications saved in the database"
docker exec paylink-db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "YourStrong!Passw0rd" -C -d PayLinkDB -Q "SELECT TOP 6 NotificationID, PaymentID, Channel, Status FROM Notification ORDER BY NotificationID DESC; SELECT COUNT(*) AS AttemptRows FROM NotificationAttempt"

# ---------------------------------------------------------------- 6
Step "6) Staff endpoints without X-Api-Key must return 401"
foreach ($u in @("$base/api/v1/payments/$($p.paymentReference)/history", "$base/api/reconciliation/1/discrepancies")) {
  try { Invoke-RestMethod -Uri $u | Out-Null; Bad "no 401 for $u" }
  catch { $code = [int]$_.Exception.Response.StatusCode; if ($code -eq 401) { Ok "401 for $u" } else { Bad "got $code for $u" } }
}
try { Invoke-RestMethod -Method Post -Uri "$base/api/accounts/$cid/verify" | Out-Null; Bad "verify allowed without key" }
catch { $code = [int]$_.Exception.Response.StatusCode; if ($code -eq 401) { Ok "401 for account verify" } else { Bad "got $code for verify" } }
try { Invoke-RestMethod -Method Post -Uri "$base/api/accounts/$cid/verify" -Headers $staff | Out-Null; Ok "verify works with the key" } catch { Bad "verify with key failed: $($_.Exception.Message)" }

# ---------------------------------------------------------------- 7
Step "7) Bill inquiry"
$body = @{ customerId = [long]$cid3; serviceId = 1; billerCode = "ELECTROCO"; serviceCode = "ELECTRICITY"; customerInput = "METER-123" } | ConvertTo-Json
try { Invoke-RestMethod -Method Post -Uri "$base/api/bill-inquiries" -ContentType "application/json" -Body $body | ConvertTo-Json }
catch { Bad "inquiry failed: $($_.ErrorDetails.Message)" }

Write-Host "`nDone. Send me the whole output + the last 60 lines of: docker compose logs app --tail 60" -ForegroundColor Green