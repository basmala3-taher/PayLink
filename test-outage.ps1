# Biller outage isolation: AquaCo is down, ElectroCo must keep working, and AquaCo money must not be lost.
#   powershell -ExecutionPolicy Bypass -File .\test-outage.ps1
$base = "http://localhost:8080"
$staff = @{ "X-Api-Key" = "local-staff-key" }
function Step($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }
function Ok($t)   { Write-Host "PASS: $t" -ForegroundColor Green }
function Bad($t)  { Write-Host "CHECK: $t" -ForegroundColor Yellow }
function New-Customer {
  $phone = "+2010" + (Get-Random -Minimum 10000000 -Maximum 99999999)
  $c = Invoke-RestMethod -Method Post -Uri "$base/api/accounts" -ContentType "application/json" -Body (@{ name = "Outage Test"; phone = $phone; email = "o@example.com" } | ConvertTo-Json)
  Invoke-RestMethod -Method Post -Uri "$base/api/wallets/$($c.id)/top-ups" -ContentType "application/json" -Body (@{ amount = 1000; reference = "TOPUP-" + (Get-Random) } | ConvertTo-Json) | Out-Null
  return $c.id
}
function Pay($cid, $sid, $biller, $service, $amount) {
  $body = @{ customerId = [long]$cid; serviceId = [long]$sid; channel = "APP"; billerCode = $biller; serviceCode = $service; amount = $amount } | ConvertTo-Json
  try { return Invoke-RestMethod -Method Post -Uri "$base/api/v1/payments" -ContentType "application/json" -Headers @{ "Idempotency-Key" = [guid]::NewGuid().ToString() } -Body $body }
  catch { return [pscustomobject]@{ status = "HTTP-ERROR"; message = $_.Exception.Message; paymentReference = $null } }
}
function Bal($cid) { Invoke-RestMethod -Uri "$base/api/wallets/$cid/balance" }

$cidA = New-Customer   # pays AquaCo
$cidE = New-Customer   # pays ElectroCo
try {
  Step "1) Stop AquaCo (simulated outage)"
  docker compose stop aquaco | Out-Null
  docker compose ps aquaco

  Step "2) Pay a water bill (AquaCo is down)"
  $t = Measure-Command { $a = Pay $cidA 2 "AQUACO" "WATER" 100.00 }
  "AquaCo payment -> $($a.status) | $($a.message)   (took $([int]$t.TotalSeconds)s)"
  $b = Bal $cidA; "AquaCo customer balance: available=$($b.available) held=$($b.held)  (money must be held or returned, never lost)"
  if ($a.status -in @("Unknown", "Refunded", "Failed")) { Ok "outage handled without crashing ($($a.status))" } else { Bad "unexpected status $($a.status)" }
  if (([decimal]$b.available + [decimal]$b.held) -ge 1000) { Ok "no money lost (available + held = $([decimal]$b.available + [decimal]$b.held))" } else { Bad "balance total dropped" }

  Step "3) ElectroCo must keep working while AquaCo is down"
  $allOk = $true
  1..4 | ForEach-Object {
    $t = Measure-Command { $e = Pay $cidE 1 "ELECTROCO" "ELECTRICITY" 20.00 }
    "ElectroCo payment $_ -> $($e.status) in $([int]$t.TotalMilliseconds) ms"
    if ($e.status -ne "Completed") { $allOk = $false }
  }
  if ($allOk) { Ok "ElectroCo payments completed during the AquaCo outage" } else { Bad "ElectroCo was affected by the outage" }
  $h = Invoke-RestMethod "$base/actuator/health"; "app health: $($h.status)"
}
finally {
  Step "4) Start AquaCo again"
  docker compose start aquaco | Out-Null
  Start-Sleep -Seconds 5
}

if ($a.paymentReference -and $a.status -eq "Unknown") {
  Step "5) Wait for the automatic retry (first retry after about 1 minute)"
  for ($i = 1; $i -le 15; $i++) {
    Start-Sleep -Seconds 10
    $s = (Invoke-RestMethod -Uri "$base/api/v1/payments/$($a.paymentReference)").status
    "after $($i * 10)s: $s"
    if ($s -ne "Unknown") { break }
  }
  if ($s -ne "Unknown") { Ok "the Unknown payment was resolved automatically: $s" } else { Bad "still Unknown after 150s (retry delays are 1m, 5m, 15m)" }
  $b = Bal $cidA; "AquaCo customer balance now: available=$($b.available) held=$($b.held)"
}
Write-Host "`nDone. Send me the whole output." -ForegroundColor Green
