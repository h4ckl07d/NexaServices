# Phase 1 Build Script with Full Paths
# Handles PATH not being updated in current session

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Nexa Services - Phase 1 Build Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Define tool paths
$NodeExe = "C:\Program Files\nodejs\node.exe"
$NpmCmd = "C:\Program Files\nodejs\npm.cmd"
$JavaExe = "C:\Program Files\Java\jdk-25.0.5.1\bin\java.exe"

# Check for Maven in common locations
$MavenPaths = @(
    "C:\Program Files\Apache\maven\bin\mvn.cmd",
    "C:\ProgramData\chocolatey\bin\mvn.cmd",
    "C:\maven\bin\mvn.cmd",
    "$env:MAVEN_HOME\bin\mvn.cmd"
)

$MvnCmd = $null
foreach ($path in $MavenPaths) {
    if (Test-Path $path -ErrorAction SilentlyContinue) {
        $MvnCmd = $path
        break
    }
}

# Try PATH as fallback
if (-not $MvnCmd) {
    try {
        $mvnInPath = Get-Command mvn -ErrorAction Stop
        $MvnCmd = $mvnInPath.Source
    } catch {
        # Maven not found
    }
}

# Verify tools
Write-Host "Verifying tools..." -ForegroundColor Yellow
$allToolsReady = $true

if (Test-Path $NodeExe) {
    $nodeVersion = & $NodeExe --version
    Write-Host "[OK] Node.js: $nodeVersion" -ForegroundColor Green
} else {
    Write-Host "[X] Node.js not found at: $NodeExe" -ForegroundColor Red
    $allToolsReady = $false
}

if (Test-Path $NpmCmd) {
    $npmVersion = & $NpmCmd --version
    Write-Host "[OK] npm: $npmVersion" -ForegroundColor Green
} else {
    Write-Host "[X] npm not found at: $NpmCmd" -ForegroundColor Red
    $allToolsReady = $false
}

if (Test-Path $JavaExe) {
    & $JavaExe --version | Select-Object -First 1 | ForEach-Object { Write-Host "[OK] Java: $_" -ForegroundColor Green }
} else {
    Write-Host "[X] Java not found at: $JavaExe" -ForegroundColor Red
    $allToolsReady = $false
}

if ($MvnCmd -and (Test-Path $MvnCmd)) {
    Write-Host "[OK] Maven: $MvnCmd" -ForegroundColor Green
} else {
    Write-Host "[X] Maven not found. Install via: choco install maven" -ForegroundColor Red
    Write-Host "    Or download from: https://maven.apache.org/download.cgi" -ForegroundColor Red
    $allToolsReady = $false
}

Write-Host ""

if (-not $allToolsReady) {
    Write-Host "ERROR: Not all required tools are installed." -ForegroundColor Red
    Write-Host "Please install missing tools and try again." -ForegroundColor Red
    exit 1
}

# Frontend builds
Write-Host "[1/5] Installing frontend dependencies..." -ForegroundColor Yellow
Set-Location frontend

& $NpmCmd install
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: npm install failed" -ForegroundColor Red
    exit 1
}
Write-Host ""

Write-Host "[2/5] Running frontend build..." -ForegroundColor Yellow
& $NpmCmd run build
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Frontend build failed" -ForegroundColor Red
    exit 1
}
Write-Host ""

Write-Host "[3/5] Running frontend lint..." -ForegroundColor Yellow
& $NpmCmd run lint
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Frontend lint failed" -ForegroundColor Red
    exit 1
}
Write-Host ""

# Backend builds
Set-Location ..\backend

Write-Host "[4/5] Running backend compile..." -ForegroundColor Yellow
& $MvnCmd clean compile
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Backend compile failed" -ForegroundColor Red
    exit 1
}
Write-Host ""

Write-Host "[5/5] Running backend tests..." -ForegroundColor Yellow
& $MvnCmd test
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Backend tests failed" -ForegroundColor Red
    exit 1
}
Write-Host ""

Set-Location ..

Write-Host "========================================" -ForegroundColor Green
Write-Host "Phase 1 builds completed successfully!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
