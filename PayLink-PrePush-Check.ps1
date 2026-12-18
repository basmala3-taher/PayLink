[CmdletBinding()]
param(
    [switch]$RunSqlServerIntegration,
    [switch]$RunLoadTest,
    [ValidateRange(30, 900)]
    [int]$HealthTimeoutSeconds = 180
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

function Write-Step {
    param([Parameter(Mandatory)][string]$Message)
    Write-Host "`n==================================================" -ForegroundColor Cyan
    Write-Host $Message -ForegroundColor Cyan
    Write-Host "==================================================" -ForegroundColor Cyan
}

function Invoke-Checked {
    param(
        [Parameter(Mandatory)][string]$Name,
        [Parameter(Mandatory)][scriptblock]$Command
    )
    Write-Step $Name
    & $Command
    $code = $LASTEXITCODE
    if ($null -ne $code -and $code -ne 0) {
        throw "$Name failed (exit code $code)."
    }
}

# This script must be saved in the repository root, beside docker-compose.yml.
$Root = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($Root)) {
    throw 'Cannot determine script folder. Save this file in the PayLink repository root and run it as .\PayLink-PrePush-Check.ps1.'
}
$Root = (Resolve-Path -LiteralPath $Root).Path
$AppDir = Join-Path $Root 'paylink'
$Pom = Join-Path $AppDir 'pom.xml'
$Compose = Join-Path $Root 'docker-compose.yml'
$Checkstyle = Join-Path $Root 'config\checkstyle.xml'
$LogDir = Join-Path $Root 'test-results'

foreach ($required in @($Pom, $Compose, $Checkstyle)) {
    if (-not (Test-Path -LiteralPath $required -PathType Leaf)) {
        throw "Required project file not found: $required"
    }
}

$mvnCommand = Get-Command mvn -ErrorAction Stop
$Maven = $mvnCommand.Source
if ([string]::IsNullOrWhiteSpace($Maven)) { $Maven = 'mvn' }

New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$LogFile = Join-Path $LogDir "pre-push-$stamp.log"
$transcriptStarted = $false
$failed = $false

try {
    Start-Transcript -Path $LogFile -Force | Out-Null
    $transcriptStarted = $true

    Write-Host 'PayLink pre-push verification'
    Write-Host "Repository: $Root"
    Write-Host "Maven: $Maven"
    Write-Host "Health timeout: $HealthTimeoutSeconds seconds"
    Write-Host "Started: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"

    Invoke-Checked 'Check Java, Maven, and Docker Compose' {
        java -version
        if ($LASTEXITCODE -ne 0) { throw 'Java command failed.' }
        & $Maven -version
        if ($LASTEXITCODE -ne 0) { throw 'Maven command failed.' }
        docker compose version
        if ($LASTEXITCODE -ne 0) { throw 'Docker Compose command failed.' }
    }

    Invoke-Checked 'Maven clean verify: automated tests and configured coverage checks' {
        Push-Location $Root
        try { & $Maven -B -f 'paylink/pom.xml' clean verify }
        finally { Pop-Location }
    }

    Invoke-Checked 'Checkstyle' {
        Push-Location $Root
        try {
            & $Maven -B -f 'paylink/pom.xml' org.apache.maven.plugins:maven-checkstyle-plugin:3.6.0:check `
                "-Dcheckstyle.config.location=$Checkstyle" `
                '-Dcheckstyle.failOnViolation=true'
        }
        finally { Pop-Location }
    }

    if ($RunSqlServerIntegration) {
        if ([string]::IsNullOrWhiteSpace($env:PAYLINK_IT_JDBC_URL) -or [string]::IsNullOrWhiteSpace($env:PAYLINK_IT_DB_PASSWORD)) {
            throw 'PAYLINK_IT_JDBC_URL and PAYLINK_IT_DB_PASSWORD environment variables must be set for SQL Server integration tests.'
        }
        Invoke-Checked 'SQL Server integration tests' {
            Push-Location $Root
            try { & $Maven -B -f 'paylink/pom.xml' verify       -DskipTests=false -DskipITs=false -DskipUnitTests=true `
                "-Djdbc.url=$env:PAYLINK_IT_JDBC_URL" `
                "-Djdbc.password=$env:PAYLINK_IT_DB_PASSWORD" `
                "-Dhealth.timeout.seconds=$HealthTimeoutSeconds"
            }
            finally { Pop-Location }
        }
    }   