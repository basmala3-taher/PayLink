
# Failed payment + refund demo
# Run:
# powershell -ExecutionPolicy Bypass -File .\demo-failed-payment.ps1

# AquaCo should reject payments above 350 EGP.
# Expected: FundsHeld -> SentToBiller -> Failed -> Refunded.

$base = "http://localhost:8080"
$staff = @{ "X-Api-Key" = "local-staff-key" }

function Step($t) {
    Write-Host "`n=== $t ===" -ForegroundColor Cyan
}

function Show-HttpError($errorRecord) {
    Write-Host "HTTP / Request error:" -ForegroundColor Red
    Write-Host $errorRecord.Exception.Message -ForegroundColor Red

    if ($errorRecord.ErrorDetails -and $errorRecord.ErrorDetails.Message) {
        Write-Host "Response details:" -ForegroundColor Yellow
        Write-Host $errorRecord.ErrorDetails.Message
    }

    if ($errorRecord.Exception.Response) {
        try {
            Write-Host "HTTP Status: $([int]$errorRecord.Exception.Response.StatusCode)"
        }
        catch {}
    }
}

# 1) Create customer and top up wallet
Step "1) New customer with 1000.00"

try {
    $phone = "+2010" + (Get-Random -Minimum 10000000 -Maximum 99999999)

    $c = Invoke-RestMethod `
        -Method Post `
        -Uri "$base/api/accounts" `
        -ContentType "application/json" `
        -Body (@{
            name = "Refund Demo"
            phone = $phone
            email = "demo@example.com"
        } | ConvertTo-Json)

    $cid = $c.id

    if (-not $cid) {
        throw "Customer ID was not returned."
    }

    Invoke-RestMethod `
        -Method Post `
        -Uri "$base/api/wallets/$cid/top-ups" `
        -ContentType "application/json" `
        -Body (@{
            amount = 1000.00
            reference = "TOPUP-" + (Get-Random)
        } | ConvertTo-Json) | Out-Null

    Write-Host "Customer ID: $cid"
    Write-Host "Balance before:"
    Invoke-RestMethod -Uri "$base/api/wallets/$cid/balance" |
        ConvertTo-Json -Depth 10
}
catch {
    Show-HttpError $_
    exit
}

# 2) Inspect billers and find AquaCo
Step "2) Find WATER service (AquaCo)"

try {
    $billersResponse = Invoke-RestMethod -Uri "$base/api/billers"

    Write-Host "Billers response:"
    $billersResponse | ConvertTo-Json -Depth 10

    $billers = @($billersResponse)

    $b = $billers |
        Where-Object {
            $_.Name -eq "AQUACO" -or $_.name -eq "AQUACO"
        } |
        Select-Object -First 1

    if (-not $b) {
        Write-Host "AquaCo was not found. Check the billers response above." -ForegroundColor Red
        exit
    }

    $billerId = $b.BillerID
    if (-not $billerId) {
        $billerId = $b.billerId
    }

    if (-not $billerId) {
        Write-Host "Biller ID was not found. Check the billers response above." -ForegroundColor Red
        exit
    }

    $servicesResponse = Invoke-RestMethod -Uri "$base/api/billers/$billerId/services"

    Write-Host "AquaCo services response:"
    $servicesResponse | ConvertTo-Json -Depth 10

    $services = @($servicesResponse)

    $svc = $services |
        Where-Object {
            $_.Name -eq "WATER" -or $_.name -eq "WATER"
        } |
        Select-Object -First 1

    if (-not $svc) {
        Write-Host "WATER service was not found." -ForegroundColor Red
        exit
    }

    $sid = $svc.ServiceID
    if (-not $sid) {
        $sid = $svc.serviceId
    }

    if (-not $sid) {
        Write-Host "Service ID was not found. Check the response above." -ForegroundColor Red
        exit
    }

    Write-Host "Biller ID: $billerId"
    Write-Host "Service ID: $sid" -ForegroundColor Green
}
catch {
    Show-HttpError $_
    exit
}

# 3) Submit payment of 400 EGP
Step "3) Pay 400.00 water bill (AquaCo limit is 350.00)"

$ref = $null

try {
    $body = @{
        customerId = [long]$cid
        serviceId = [long]$sid
        channel = "APP"
        billerCode = "AQUACO"
        serviceCode = "WATER"
        amount = 400.00
    } | ConvertTo-Json

    $p = Invoke-RestMethod `
        -Method Post `
        -Uri "$base/api/v1/payments" `
        -ContentType "application/json" `
        -Headers @{
            "Idempotency-Key" = [guid]::NewGuid().ToString()
        } `
        -Body $body

    $p | ConvertTo-Json -Depth 10

    $ref = $p.paymentReference

    if (-not $ref) {
        Write-Host "Payment reference was not returned." -ForegroundColor Yellow
    }
}
catch {
    Show-HttpError $_
}

# 4) Check payment status and history
if ($ref) {
    Start-Sleep -Seconds 3

    Step "4) Payment status + history"

    try {
        Invoke-RestMethod -Uri "$base/api/v1/payments/$ref" |
            ConvertTo-Json -Depth 10

        Invoke-RestMethod `
            -Uri "$base/api/v1/payments/$ref/history" `
            -Headers $staff |
            ConvertTo-Json -Depth 10
    }
    catch {
        Show-HttpError $_
    }
}
else {
    Write-Host "Skipping payment history because no payment reference was returned." -ForegroundColor Yellow
}

# 5) Check balance after payment
Step "5) Balance after payment"

try {
    Invoke-RestMethod -Uri "$base/api/wallets/$cid/balance" |
        ConvertTo-Json -Depth 10
}
catch {
    Show-HttpError $_
}

# 6) Check wallet ledger
Step "6) Wallet ledger"

try {
    Invoke-RestMethod -Uri "$base/api/wallets/$cid/ledger" |
        ConvertTo-Json -Depth 10
}
catch {
    Show-HttpError $_
}

Step "Demo finished"
