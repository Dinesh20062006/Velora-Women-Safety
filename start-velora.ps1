$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

# Load .env into current process environment so child processes inherit all keys
$envFile = Join-Path $root ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $idx = $line.IndexOf("=")
            $k = $line.Substring(0, $idx).Trim()
            $v = $line.Substring($idx + 1).Trim()
            [Environment]::SetEnvironmentVariable($k, $v, "Process")
        }
    }
    Write-Host "Loaded environment variables from .env"
}

Write-Host "Starting Python ML Service (port 8001)..."
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\ml'; python -m uvicorn app:app --host 0.0.0.0 --port 8001"

$services = @(
    "auth-service",
    "user-service",
    "incident-service",
    "sos-service",
    "route-service",
    "chatbot-service",
    "notification-service",
    "admin-service",
    "api-gateway"
)

foreach ($s in $services) {
    $jar = Join-Path $root "services\$s\target\$s-1.0.0.jar"
    if (-not (Test-Path $jar)) {
        Write-Host "JAR missing for $s. Building..."
        Push-Location (Join-Path $root "services\$s")
        mvn -q -DskipTests package
        Pop-Location
    }
    Write-Host "Starting $s..."
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\services\$s'; java -jar target\$s-1.0.0.jar"
}

Write-Host "Starting React Frontend (port 5173)..."
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\frontend'; npm run dev"

Write-Host ""
Write-Host "Velora is starting up!"
Write-Host "  Frontend:    http://localhost:5173"
Write-Host "  API Gateway: http://localhost:8080/api/gateway/health"
Write-Host "  ML Docs:     http://localhost:8001/docs"
