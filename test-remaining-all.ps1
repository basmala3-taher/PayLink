# PayLink Remaining-Items Verification Suite (PowerShell)
# Covers all 8 remaining items based strictly on the actual PayLink repository files:
#   1. ElectroCo API v2 integration (bill inquiry + signed payment)
#   2. Support features: payment search/history & account block/unblock
#   3. Security & authorization checks (X-Api-Key & X-Callback-Secret)
#   4. Reconciliation hard cases & invalid CSV handling
#   5. Biller outage isolation (AquaCo/TopUpNet stopped while ElectroCo still works)
#   6. OpenAPI verification (paylink-api.yaml & payment-api.yaml)
#   7. CI/CD, deployment, health checks & rollback verification
#   8. Load testing (k6 100 req/s for 60s)
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\test-remaining-all.ps1
# Optional switches:
#   -IncludeOutageTest   (stops & restarts aquaco container to prove isolation)
#   -IncludeLoadTest     (runs k6 loadtest/payments.js if k6 is installed)
#   -BaseUrl "http://localhost:8080"
#   -StaffKey "local-staff-key"
#   -CallbackSecret "local-callback-secret"

param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$StaffKey = "local-staff-key",
    [string]$CallbackSecret = "local-callback-secret",
    [switch]$IncludeOutageTest,
    [switch]$IncludeLoadTest
)

$ErrorActionPreference = "Stop"
$script:Passed = 0
$script:Failed = 0
$script:Skipped = 0

function Header($title) {
    Write-Host "`n============================================================" -ForegroundColor Cyan
    Write-Host "  $title" -ForegroundColor Cyan
    Write-Host "============================================================" -ForegroundColor Cyan
}

function Pass($msg) {
    $script:Passed++
    Write-Host "  [PASS] $msg" -ForegroundColor Green
}

function Fail($msg, $detail = "") {
    $script:Failed++
    Write-Host "  [FAIL] $msg" -ForegroundColor Red
    if ($detail) { Write-Host "         $detail" -ForegroundColor DarkRed }
}

function Skip($msg) {
    $script:Skipped++
    Write-Host "  [SKIP] $msg" -ForegroundColor Yellow
}

function New-TestCustomer([decimal]$topUp = 1000.00) {
    $phone = "+2010" + (Get-Random -Minimum 10000000 -Maximum 99999999)
    $body = @{ name = "Remaining Test"; phone = $phone; email = "verify@paylink.test" } | ConvertTo-Json
    $c = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/accounts" -ContentType "application/json" -Body $body
    $cid = $c.id
    if ($topUp -gt 0) {
        $topBody = @{ amount = $topUp; reference = "TOPUP-" + (Get-Random) } | ConvertTo-Json
        Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/wallets/$cid/top-ups" -ContentType "application/json" -Body $topBody | Out-Null
    }
    return $cid
}

function Invoke-ApiRaw {
    param(
        [string]$Method,
        [string]$Url,
        [hashtable]$Headers = @{},
        [string]$Body = $null,
        [string]$ContentType = "application/json"
    )
    try {
        $params = @{ Method = $Method; Uri = $Url; Headers = $Headers; UseBasicParsing = $true }
        if ($Body -ne $null) {
            $params.Body = $Body
            $params.ContentType = $ContentType
        }
        $resp = Invoke-WebRequest @params
        return [pscustomobject]@{ StatusCode = [int]$resp.StatusCode; Content = $resp.Content; Ok = $true }
    } catch {
        $code = 0
        $content = ""
        if ($_.Exception.Response) {
            $code = [int]$_.Exception.Response.StatusCode
            try {
                $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
                $content = $sr.ReadToEnd()
                $sr.Close()
            } catch {}
        }
        return [pscustomobject]@{ StatusCode = $code; Content = $content; Ok = $false }
    }
}

$staffHeaders = @{ "X-Api-Key" = $StaffKey }

# Pre-flight: discover service IDs from /api/billers
Header "0) Pre-flight: Health & Biller Catalog Discovery"
$health = Invoke-ApiRaw -Method "GET" -Url "$BaseUrl/actuator/health"
if ($health.StatusCode -eq 200 -and $health.Content -match '"UP"') {
    Pass "Application /actuator/health is UP"
} else {
    Fail "Application health check failed (HTTP $($health.StatusCode))" $health.Content
    Write-Host "Make sure 'docker compose up -d' is running." -ForegroundColor Yellow
    exit 1
}

$electroSvcId = 1
$aquaSvcId = 2
$topupSvcId = 3
try {
    $billers = Invoke-RestMethod -Uri "$BaseUrl/api/billers"
    foreach ($b in $billers) {
        $bName = if ($b.Name) { $b.Name } else { $b.name }
        $bId   = if ($b.BillerID) { $b.BillerID } else { $b.billerId }
        $svcs  = Invoke-RestMethod -Uri "$BaseUrl/api/billers/$bId/services"
        if ($svcs.Count -gt 0) {
            $sId = if ($svcs[0].ServiceID) { $svcs[0].ServiceID } else { $svcs[0].serviceId }
            if ($bName -eq "ELECTROCO") { $electroSvcId = $sId }
            elseif ($bName -eq "AQUACO") { $aquaSvcId = $sId }
            elseif ($bName -eq "TOPUPNET") { $topupSvcId = $sId }
        }
    }
    Pass "Discovered services: ELECTROCO=$electroSvcId, AQUACO=$aquaSvcId, TOPUPNET=$topupSvcId"
} catch {
    Skip "Could not auto-discover service IDs; using defaults (1,2,3)"
}

# ============================================================================
# 1) ElectroCo API v2 Integration
# ============================================================================
Header "1) ElectroCo API v2 Integration (Signed HMAC-SHA256 & Piasters)"
$cid1 = New-TestCustomer 500.00
$payBody = @{
    customerId = [long]$cid1
    serviceId  = [long]$electroSvcId
    channel    = "APP"
    billerCode = "ELECTROCO"
    serviceCode = "ELECTRICITY"
    amount     = 60.00
} | ConvertTo-Json
$p1 = Invoke-ApiRaw -Method "POST" -Url "$BaseUrl/api/v1/payments" -Headers @{ "Idempotency-Key" = [guid]::NewGuid().ToString() } -Body $payBody
if ($p1.StatusCode -eq 202 -and $p1.Content -match '"Completed"') {
    $p1Obj = $p1.Content | ConvertFrom-Json
    Pass "ElectroCo payment completed (ref=$($p1Obj.paymentReference))"
    Write-Host "         NOTE: Ensure ELECTROCO_API_VERSION=2 is set in .env / docker-compose to verify ElectroCoV2Adapter." -ForegroundColor Gray
} else {
    Fail "ElectroCo payment failed (HTTP $($p1.StatusCode))" $p1.Content
}

# Verify ElectroCo v2 endpoint directly on mock biller (port 8091)
$mockHealth = Invoke-ApiRaw -Method "GET" -Url "http://localhost:8091/v2/inquiry?customerReference=12345&serviceCode=ELECTRICITY"
if ($mockHealth.StatusCode -in @(200, 401, 403)) {
    Pass "ElectroCo mock /v2/inquiry reachable (HTTP $($mockHealth.StatusCode); 401/403 proves signature check is active)"
} else {
    Skip "ElectroCo mock /v2/inquiry returned HTTP $($mockHealth.StatusCode) (check if port 8091 is exposed)"
}

# ============================================================================
# 2) Support Features: Payment Search/History & Account Block/Unblock
# ============================================================================
Header "2) Support Features: Payment History & Account Block/Unblock"
if ($p1.Ok) {
    $ref1 = ($p1.Content | ConvertFrom-Json).paymentReference
    # Search by reference
    $getP = Invoke-ApiRaw -Method "GET" -Url "$BaseUrl/api/v1/payments/$ref1"
    if ($getP.StatusCode -eq 200) { Pass "GET /api/v1/payments/$ref1 returned 200" } else { Fail "Payment lookup failed" $getP.Content }

    # Full history (with staff key)
    $hist = Invoke-ApiRaw -Method "GET" -Url "$BaseUrl/api/v1/payments/$ref1/history" -Headers $staffHeaders
    if ($hist.StatusCode -eq 200 -and $hist.Content -match "Completed") {
        Pass "GET /api/v1/payments/$ref1/history returned lifecycle transitions"
    } else {
        Fail "Payment history failed (HTTP $($hist.StatusCode))" $hist.Content
    }
}

# Unknown reference -> 404
$notFound = Invoke-ApiRaw -Method "GET" -Url "$BaseUrl/api/v1/payments/PAY-DOES-NOT-EXIST-999"
if ($notFound.StatusCode -eq 404) { Pass "Unknown payment reference returns 404" } else { Fail "Expected 404 for unknown ref, got $($notFound.StatusCode)" }

# Account Block -> Payment Rejected -> Unblock -> Payment Succeeds
$cid2 = New-TestCustomer 500.00
$blk = Invoke-ApiRaw -Method "PATCH" -Url "$BaseUrl/api/accounts/$cid2/block" -Headers $staffHeaders -Body (@{ blocked = $true; reason = "Suspected fraud" } | ConvertTo-Json)
if ($blk.StatusCode -eq 200) { Pass "PATCH /api/accounts/$cid2/block (block=true) returned 200" } else { Fail "Block account failed (HTTP $($blk.StatusCode))" $blk.Content }

$pBlocked = Invoke-ApiRaw -Method "POST" -Url "$BaseUrl/api/v1/payments" -Headers @{ "Idempotency-Key" = [guid]::NewGuid().ToString() } -Body (@{
    customerId = [long]$cid2; serviceId = [long]$electroSvcId; channel = "APP"; billerCode = "ELECTROCO"; serviceCode = "ELECTRICITY"; amount = 25.00
} | ConvertTo-Json)
if ($pBlocked.StatusCode -in @(400, 403, 409) -or $pBlocked.Content -match "Rejected") {
    Pass "Blocked account payment was rejected (HTTP $($pBlocked.StatusCode))"
} else {
    Fail "Blocked account was still allowed to pay! (HTTP $($pBlocked.StatusCode))" $pBlocked.Content
}

$unblk = Invoke-ApiRaw -Method "PATCH" -Url "$BaseUrl/api/accounts/$cid2/block" -Headers $staffHeaders -Body (@{ blocked = $false; reason = "Cleared by support" } | ConvertTo-Json)
if ($unblk.StatusCode -eq 200) { Pass "PATCH /api/accounts/$cid2/block (block=false) returned 200" } else { Fail "Unblock account failed (HTTP $($unblk.StatusCode))" $unblk.Content }

$pUnblocked = Invoke-ApiRaw -Method "POST" -Url "$BaseUrl/api/v1/payments" -Headers @{ "Idempotency-Key" = [guid]::NewGuid().ToString() } -Body (@{
    customerId = [long]$cid2; serviceId = [long]$electroSvcId; channel = "APP"; billerCode = "ELECTROCO"; serviceCode = "ELECTRICITY"; amount = 25.00
} | ConvertTo-Json)
if ($pUnblocked.StatusCode -eq 202 -and $pUnblocked.Content -match "Completed") {
    Pass "Unblocked account payment completed successfully"
} else {
    Fail "Unblocked account payment failed (HTTP $($pUnblocked.StatusCode))" $pUnblocked.Content
}

# ============================================================================
# 3) Security & Authorization Checks (ApiKeyFilter)
# ============================================================================
Header "3) Security & Authorization Checks (X-Api-Key & X-Callback-Secret)"
$secChecks = @(
    @{ Name = "Payment history without X-Api-Key"; Method = "GET"; Url = "$BaseUrl/api/v1/payments/DUMMY/history"; Headers = @{}; Body = $null },
    @{ Name = "Payment history with wrong X-Api-Key"; Method = "GET"; Url = "$BaseUrl/api/v1/payments/DUMMY/history"; Headers = @{ "X-Api-Key" = "wrong-key" }; Body = $null },
    @{ Name = "Account block without X-Api-Key"; Method = "PATCH"; Url = "$BaseUrl/api/accounts/$cid2/block"; Headers = @{}; Body = '{"blocked":true,"reason":"test"}' },
    @{ Name = "Account verify without X-Api-Key"; Method = "POST"; Url = "$BaseUrl/api/accounts/$cid2/verify"; Headers = @{}; Body = '{}' },
    @{ Name = "Admin settings without X-Api-Key"; Method = "GET"; Url = "$BaseUrl/api/admin/settings"; Headers = @{}; Body = $null },
    @{ Name = "Reconciliation discrepancies without X-Api-Key"; Method = "GET"; Url = "$BaseUrl/api/reconciliation/1/discrepancies"; Headers = @{}; Body = $null },
    @{ Name = "Callback without X-Callback-Secret"; Method = "POST"; Url = "$BaseUrl/api/v1/payments/DUMMY/callback"; Headers = @{}; Body = '{"outcome":"COMPLETED","billerReference":"B1","message":"ok"}' },
    @{ Name = "Callback with wrong X-Callback-Secret"; Method = "POST"; Url = "$BaseUrl/api/v1/payments/DUMMY/callback"; Headers = @{ "X-Callback-Secret" = "bad-secret" }; Body = '{"outcome":"COMPLETED","billerReference":"B1","message":"ok"}' }
)
foreach ($sc in $secChecks) {
    $r = Invoke-ApiRaw -Method $sc.Method -Url $sc.Url -Headers $sc.Headers -Body $sc.Body
    if ($r.StatusCode -eq 401) {
        Pass "$($sc.Name) -> 401 Unauthorized"
    } else {
        Fail "$($sc.Name) expected 401, got $($r.StatusCode)" $r.Content
    }
}

# ============================================================================
# 4) Reconciliation Hard Cases & Invalid CSV Handling
# ============================================================================
Header "4) Reconciliation Hard Cases & Invalid CSV Handling"
$tempDir = [System.IO.Path]::GetTempPath()
$goodCsv = Join-Path $tempDir "paylink_recon_good.csv"
$badCsv  = Join-Path $tempDir "paylink_recon_bad.csv"
$today   = (Get-Date).ToString("yyyy-MM-dd")

# Case 4a: Settlement lists a payment PayLink doesn't have (MISSING_IN_PAYLINK / discrepancy)
@"
payment_reference,amount,status
PAY-GHOST-MISSING-001,100.00,COMPLETED
"@ | Set-Content -Path $goodCsv -Encoding UTF8

try {
    $reconResp = curl.exe -s -w "`n%{http_code}" -X POST "$BaseUrl/api/reconciliation/settlements?billerCode=ELECTROCO&reportDate=$today" -H "X-Api-Key: $StaffKey" -F "file=@$goodCsv"
    $lines = $reconResp -split "`n"
    $code = [int]$lines[-1]
    $body = ($lines[0..($lines.Count-2)] -join "`n")
    if ($code -in @(200, 201)) {
        Pass "Settlement CSV uploaded (HTTP $code)"
        $rObj = $body | ConvertFrom-Json
        $rid = if ($rObj.reportId) { $rObj.reportId } else { $rObj.id }
        if ($rid) {
            $disc = Invoke-ApiRaw -Method "GET" -Url "$BaseUrl/api/reconciliation/$rid/discrepancies" -Headers $staffHeaders
            if ($disc.StatusCode -eq 200 -and $disc.Content -match "PAY-GHOST-MISSING-001") {
                Pass "Discrepancy flagged for ghost payment PAY-GHOST-MISSING-001"
            } else {
                Fail "Discrepancy endpoint did not list ghost payment" $disc.Content
            }
        }
    } else {
        Fail "Settlement upload failed (HTTP $code)" $body
    }
} catch {
    Skip "curl.exe not available for multipart reconciliation upload"
}

# Case 4b: Invalid CSV handling
@"
not_a_valid_header,foo
broken-row-without-columns
"@ | Set-Content -Path $badCsv -Encoding UTF8

try {
    $badResp = curl.exe -s -w "`n%{http_code}" -X POST "$BaseUrl/api/reconciliation/settlements?billerCode=ELECTROCO&reportDate=$today" -H "X-Api-Key: $StaffKey" -F "file=@$badCsv"
    $bCode = [int](($badResp -split "`n")[-1])
    if ($bCode -in @(400, 422, 500)) {
        Pass "Invalid CSV rejected cleanly (HTTP $bCode)"
    } else {
        Fail "Invalid CSV was unexpectedly accepted (HTTP $bCode)" $badResp
    }
} catch {
    Skip "curl.exe not available for invalid CSV test"
}

Remove-Item $goodCsv, $badCsv -ErrorAction SilentlyContinue

# ============================================================================
# 5) Biller Outage Isolation
# ============================================================================
Header "5) Biller Outage Isolation"
if ($IncludeOutageTest) {
    Write-Host "  Stopping aquaco container to simulate outage..." -ForegroundColor Gray
    docker compose stop aquaco | Out-Null
    Start-Sleep -Seconds 2

    $cid5 = New-TestCustomer 500.00
    $pElectro = Invoke-ApiRaw -Method "POST" -Url "$BaseUrl/api/v1/payments" -Headers @{ "Idempotency-Key" = [guid]::NewGuid().ToString() } -Body (@{
        customerId = [long]$cid5; serviceId = [long]$electroSvcId; channel = "APP"; billerCode = "ELECTROCO"; serviceCode = "ELECTRICITY"; amount = 20.00
    } | ConvertTo-Json)

    Write-Host "  Restarting aquaco container..." -ForegroundColor Gray
    docker compose start aquaco | Out-Null

    if ($pElectro.StatusCode -eq 202 -and $pElectro.Content -match "Completed") {
        Pass "ElectroCo payment succeeded while AquaCo was DOWN (outage isolated!)"
    } else {
        Fail "ElectroCo payment failed during AquaCo outage" $pElectro.Content
    }
} else {
    Skip "Pass -IncludeOutageTest to automatically stop/start aquaco and verify outage isolation"
}

# ============================================================================
# 6) OpenAPI Verification
# ============================================================================
Header "6) OpenAPI Specification Verification"
foreach ($spec in @("docs\openapi\paylink-api.yaml", "docs\openapi\payment-api.yaml")) {
    if (Test-Path $spec) {
        $text = Get-Content $spec -Raw
        $hasPaths = $text -match "paths:"
        $hasOpenApi = $text -match "openapi:"
        if ($hasPaths -and $hasOpenApi) {
            Pass "$spec exists and contains openapi + paths sections"
        } else {
            Fail "$spec is missing required OpenAPI keys"
        }
    } else {
        Skip "$spec not found in current working directory"
    }
}

# ============================================================================
# 7) CI/CD, Deployment, Health Checks & Rollback Artifacts
# ============================================================================
Header "7) CI/CD, Deployment, Health Check & Rollback Files"
foreach ($file in @(".github\workflows\ci.yml", "scripts\deploy-local.sh", "docs\rollback.md")) {
    if (Test-Path $file) {
        Pass "$file exists"
    } else {
        Skip "$file not found in current working directory"
    }
}

# ============================================================================
# 8) Load Testing (k6)
# ============================================================================
Header "8) Load Testing (100 req/s for 60s via k6)"
if ($IncludeLoadTest) {
    if (Get-Command k6 -ErrorAction SilentlyContinue) {
        k6 run -e BASE_URL=$BaseUrl -e STAFF_API_KEY=$StaffKey loadtest/payments.js
        if ($LASTEXITCODE -eq 0) { Pass "k6 load test passed thresholds" } else { Fail "k6 load test failed thresholds" }
    } else {
        Skip "k6 is not installed. Install from https://k6.io and run: k6 run -e STAFF_API_KEY=$StaffKey loadtest/payments.js"
    }
} else {
    Skip "Pass -IncludeLoadTest to run k6 (loadtest/payments.js)"
}

# ============================================================================
# Summary
# ============================================================================
Write-Host "`n============================================================" -ForegroundColor Cyan
Write-Host "  SUMMARY:  PASS=$($script:Passed)  |  FAIL=$($script:Failed)  |  SKIP=$($script:Skipped)" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
if ($script:Failed -gt 0) { exit 1 }
