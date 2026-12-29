param(
    [string]$DbUsername = "root",
    [string]$DbPassword = $env:DB_PASSWORD,
    [int]$FrontendPort = 5500
)

$ErrorActionPreference = "Stop"

# Configure JDK 21 + Maven + MySQL for this session only (does not touch system defaults)
. "$PSScriptRoot\use-java21.ps1"

# Verify MySQL service is running
$mysqlService = Get-Service *mysql* -ErrorAction SilentlyContinue | Where-Object { $_.Status -eq "Running" } | Select-Object -First 1
if (-not $mysqlService) {
    Write-Host ""
    Write-Host "ERROR: No running MySQL Windows service found." -ForegroundColor Red
    Write-Host "Run MySQL Configurator first:" -ForegroundColor Yellow
    Write-Host '  Start-Process "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql_configurator.exe"'
    exit 1
}
Write-Host "MySQL service running: $($mysqlService.Name)" -ForegroundColor Green

# Ask for DB password if not provided
if ([string]::IsNullOrEmpty($DbPassword)) {
    $secure = Read-Host "Enter MySQL password for '$DbUsername'" -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        $DbPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

$env:DB_USERNAME = $DbUsername
$env:DB_PASSWORD = $DbPassword

# Test MySQL login and required databases before opening service windows
$mysqlExe = "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe"
if (Test-Path $mysqlExe) {
    $oldMysqlPwd = $env:MYSQL_PWD
    $env:MYSQL_PWD = $DbPassword
    try {
        $dbList = & $mysqlExe -u $DbUsername -N -e "SHOW DATABASES;" 2>&1
        if ($LASTEXITCODE -ne 0) {
            Write-Host ""
            Write-Host "ERROR: MySQL login failed for '$DbUsername'@'localhost'." -ForegroundColor Red
            Write-Host "$dbList" -ForegroundColor Red
            Write-Host "Re-run this script and double-check the password you set in MySQL Configurator." -ForegroundColor Yellow
            exit 1
        }
        $missing = @("productdb", "userdb", "orderdb", "paymentdb") | Where-Object { $dbList -notcontains $_ }
        if ($missing.Count -gt 0) {
            Write-Host "Creating missing databases: $($missing -join ', ')..." -ForegroundColor Cyan
            Get-Content (Join-Path $PSScriptRoot "database\init\01-create-databases.sql") -Raw | & $mysqlExe -u $DbUsername
        }
        Write-Host "MySQL login OK (productdb, userdb, orderdb, paymentdb verified)." -ForegroundColor Green
    } finally {
        $env:MYSQL_PWD = $oldMysqlPwd
    }
}

function Wait-ForHealth {
    param(
        [string]$Name,
        [string]$Url,
        [int]$TimeoutSeconds = 180
    )
    Write-Host "Waiting for $Name ($Url)..." -NoNewline
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $resp = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3 -ErrorAction Stop
            if ($resp.StatusCode -eq 200) {
                Write-Host " UP" -ForegroundColor Green
                return
            }
        } catch {
            # Keep polling until healthy or timeout
        }
        Write-Host "." -NoNewline
        Start-Sleep -Seconds 3
    }
    Write-Host " TIMEOUT" -ForegroundColor Yellow
    Write-Host "  (Check the '$Name' window for errors before continuing.)" -ForegroundColor Yellow
}

function Start-ServiceWindow {
    param(
        [string]$Name,
        [int]$Port,
        [string]$WorkingDir
    )
    Write-Host "Starting $Name on port $Port..." -ForegroundColor Cyan
    $cmd = "`$Host.UI.RawUI.WindowTitle = 'ShopSphere - $Name ($Port)'; mvn spring-boot:run"
    Start-Process -FilePath "powershell.exe" `
        -WorkingDirectory $WorkingDir `
        -ArgumentList @("-NoExit", "-Command", $cmd) | Out-Null
}

$backend = Join-Path $PSScriptRoot "backend"

# 1. Discovery Server (8761)
Start-ServiceWindow -Name "discovery-server" -Port 8761 -WorkingDir (Join-Path $backend "discovery-server")
Wait-ForHealth -Name "discovery-server" -Url "http://localhost:8761/actuator/health"

# 2. Core independent services: product (8081), user (8082), payment (8084)
Start-ServiceWindow -Name "product-service" -Port 8081 -WorkingDir (Join-Path $backend "product-service")
Start-ServiceWindow -Name "user-service"    -Port 8082 -WorkingDir (Join-Path $backend "user-service")
Start-ServiceWindow -Name "payment-service" -Port 8084 -WorkingDir (Join-Path $backend "payment-service")

Wait-ForHealth -Name "product-service" -Url "http://localhost:8081/actuator/health"
Wait-ForHealth -Name "user-service"    -Url "http://localhost:8082/actuator/health"
Wait-ForHealth -Name "payment-service" -Url "http://localhost:8084/actuator/health"

# 3. Order Service (8083) - depends on product-service & payment-service
Start-ServiceWindow -Name "order-service" -Port 8083 -WorkingDir (Join-Path $backend "order-service")
Wait-ForHealth -Name "order-service" -Url "http://localhost:8083/actuator/health"

# 4. API Gateway (8080)
Start-ServiceWindow -Name "api-gateway" -Port 8080 -WorkingDir (Join-Path $backend "api-gateway")
Wait-ForHealth -Name "api-gateway" -Url "http://localhost:8080/actuator/health"

# 5. Frontend on http://localhost:5500 (never file://)
$frontendDir = Join-Path $PSScriptRoot "frontend"
$pythonExe = if (Get-Command py -ErrorAction SilentlyContinue) { "py" } else { "python" }
Write-Host "Starting frontend on http://localhost:$FrontendPort..." -ForegroundColor Cyan
$feCmd = "`$Host.UI.RawUI.WindowTitle = 'ShopSphere - frontend ($FrontendPort)'; $pythonExe -m http.server $FrontendPort --bind 127.0.0.1"
Start-Process -FilePath "powershell.exe" `
    -WorkingDirectory $frontendDir `
    -ArgumentList @("-NoExit", "-Command", $feCmd) | Out-Null

Write-Host ""
Write-Host "All services launched!" -ForegroundColor Green
Write-Host "  Storefront:  http://localhost:$FrontendPort"
Write-Host "  API Gateway: http://localhost:8080/actuator/health"
Write-Host "  Eureka:      http://localhost:8761"
Write-Host "  Swagger UI:  http://localhost:8080/swagger-ui.html"
Write-Host ""
Write-Host "Default Admin Login: admin@shopsphere.com / Admin@123ChangeMe"
Write-Host "Note: Wait ~15-30s after launch for Eureka registry sync."
