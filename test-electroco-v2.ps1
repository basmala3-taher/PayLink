# Tests the ElectroCo v2 change request.  Run from D:\PayLink:
#   powershell -ExecutionPolicy Bypass -File .\test-electroco-v2.ps1
# It switches ELECTROCO_API_VERSION to 2 in .env, restarts only the app, pays, and then restores .env.
$base = "http://localhost:8080"
$envFile = Join-Path (Get-Location) ".env"
if (-not (Test-Path $envFile)) { Write-Host "No .env here. Run this from D:\PayLink" -ForegroundColor Red; exit 1 }
function Step($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }
function Ok($t)   { Write-Host "PASS: $t" -ForegroundColor Green }
function Bad($t)  { Write-Host "FAIL: $t" -ForegroundColor Red }
function Wait-Health {
  for ($i = 0; $i -lt 40; $i++) {
    try { $h = Invoke-RestMethod "$base/actuator/health" -TimeoutSec 3; if ($h.status -eq "UP") { return $true } } catch {}
    Start-Sleep -Seconds 3
  }
  return $false
}
function Set-Version($v) {
  $found = $false
  $new = foreach ($l in (Get-Content $envFile)) {
    if ($l -match '^\s*ELECTROCO_API_VERSION\s*=') { $found = $true; "ELECTROCO_API_VERSION=$v" } else { $l }
  }
  if (-not $found) { $new = @($new) + "ELECTROCO_API_VERSION=$v" }
  Set-Content -Path $envFile -Value $new -Encoding ascii
}
function New-Customer {
  $phone = "+2010" + (Get-Random -Minimum 10000000 -Maximum 99999999)
  $c = Invoke-RestMethod -Method Post -Uri "$base/api/accounts" -ContentType "application/json" -Body (@{ name = "V2 Test"; phone = $phone; email = "v2@example.com" } | ConvertTo-Json)
  Invoke-RestMethod -Method Post -Uri "$base/api/wallets/$($c.id)/top-ups" -ContentType "application/json" -Body (@{ amount = 500; reference = "TOPUP-" + (Get-Random) } | ConvertTo-Json) | Out-Null
  return $c.id
}
function Pay-Electro($cid) {
  $body = @{ customerId = [long]$cid; serviceId = 1; channel = "APP"; billerCode = "ELECTROCO"; serviceCode = "ELECTRICITY"; amount = 60.00 } | ConvertTo-Json
  try { return Invoke-RestMethod -Method Post -Uri "$base/api/v1/payments" -ContentType "application/json" -Headers @{ "Idempotency-Key" = [guid]::NewGuid().ToString() } -Body $body }
  catch { return [pscustomobject]@{ status = "HTTP-ERROR"; message = $_.Exception.Message } }
}
function Inquire($cid) {
  $body = @{ customerId = [long]$cid; serviceId = 1; billerCode = "ELECTROCO"; serviceCode = "ELECTRICITY"; customerInput = "METER-V2" } | ConvertTo-Json
  try { return Invoke-RestMethod -Method Post -Uri "$base/api/bill-inquiries" -ContentType "application/json" -Body $body }
  catch { return [pscustomobject]@{ error = $_.Exception.Message } }
}

Copy-Item $envFile "$envFile.bak-v2test" -Force
try {
  Step "A) Baseline with version 1"
  Set-Version 1; docker compose up -d app | Out-Null
  if (-not (Wait-Health)) { Bad "app did not become healthy on v1"; exit 1 }
  Write-Host ("app env ELECTROCO_API_VERSION = " + (docker compose exec -T app printenv ELECTROCO_API_VERSION))
  $cid = New-Customer
  $p1 = Pay-Electro $cid; "v1 payment -> $($p1.status) | $($p1.message)"
  $q1 = Inquire $cid;     "v1 inquiry -> amount $($q1.billAmount) fee $($q1.fee) ref $($q1.billReference) $($q1.error)"
  if ($p1.status -eq "Completed") { Ok "v1 payment completed" } else { Bad "v1 payment: $($p1.status)" }

  Step "B) Switch to version 2 (only .env changes, no code change)"
  Set-Version 2; docker compose up -d app | Out-Null
  if (-not (Wait-Health)) { Bad "app did not become healthy on v2"; exit 1 }
  $ver = (docker compose exec -T app printenv ELECTROCO_API_VERSION)
  Write-Host "app env ELECTROCO_API_VERSION = $ver"
  if ("$ver".Trim() -eq "2") { Ok "app is configured for v2" } else { Bad "app still not on v2" }
  $cid2 = New-Customer
  $p2 = Pay-Electro $cid2; "v2 payment -> $($p2.status) | $($p2.message)"
  $q2 = Inquire $cid2;     "v2 inquiry -> amount $($q2.billAmount) fee $($q2.fee) ref $($q2.billReference) $($q2.error)"
  if ($p2.status -eq "Completed") { Ok "v2 payment completed" } else { Bad "v2 payment: $($p2.status)" }
  if ($q2.inquiryId) { Ok "v2 bill inquiry works" } else { Bad "v2 inquiry failed" }

  Step "C) Proof that the mock's v2 endpoint exists and demands a signature"
  try { Invoke-WebRequest -Uri "http://localhost:8091/v2/payments" -Method Post -Body "{}" -ContentType "application/json" -UseBasicParsing | Out-Null; Bad "v2 endpoint accepted an unsigned call" }
  catch { $code = [int]$_.Exception.Response.StatusCode; if ($code -eq 401) { Ok "unsigned call to /v2/payments -> 401 (BAD_SIGNATURE)" } else { Bad "unexpected status $code" } }
}
finally {
  Step "D) Restore .env and go back to version 1"
  Copy-Item "$envFile.bak-v2test" $envFile -Force
  Remove-Item "$envFile.bak-v2test" -Force
  docker compose up -d app | Out-Null
  if (Wait-Health) { Ok ".env restored, app healthy again" } else { Bad "app not healthy after restore" }
}
