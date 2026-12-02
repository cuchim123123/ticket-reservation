param(
    [int]$WebPort,
    [int]$ApiPort,
    [switch]$UseExistingDatabase,
    [switch]$FixedDemo
)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$localEnv = Join-Path $root ".env"
if (!(Test-Path -LiteralPath $localEnv)) { Copy-Item (Join-Path $root ".env.example") $localEnv }
foreach ($line in Get-Content -LiteralPath $localEnv) {
    if ($line -match "^\s*(ECMS_[A-Z_]+)=(.*)$" -and $null -eq [Environment]::GetEnvironmentVariable($Matches[1])) {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2].Trim().Trim([char]34, [char]39), "Process")
    }
}
if (!$WebPort) { $WebPort = if ($env:ECMS_WEB_PORT) { [int]$env:ECMS_WEB_PORT } else { 5173 } }
if (!$ApiPort) { $ApiPort = if ($env:ECMS_API_PORT) { [int]$env:ECMS_API_PORT } else { 8080 } }
$profiles = if ($FixedDemo) { "demo,fixed-demo" } else { "demo" }
function Assert-PortAvailable([int]$port) {
    $listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, $port)
    try { $listener.Start() }
    catch { throw "Port $port is already in use. Stop the previous app or choose a different port." }
    finally { $listener.Stop() }
}
if ($WebPort -eq $ApiPort) { throw "The frontend and backend need separate ports." }
Assert-PortAvailable $WebPort
Assert-PortAvailable $ApiPort

Push-Location $root
try {
    if (!$UseExistingDatabase) {
        docker compose up -d --wait db
        if ($LASTEXITCODE -ne 0) { throw 'Compose database startup failed.' }
        if (!$env:ECMS_DATABASE_URL -and $env:ECMS_DB_PORT) {
            $env:ECMS_DATABASE_URL = "jdbc:postgresql://127.0.0.1:$($env:ECMS_DB_PORT)/ecms"
        }
    }
    Push-Location backend
    try {
        & .\mvnw.cmd '-DskipTests' package
        if ($LASTEXITCODE -ne 0) { throw 'Backend build failed.' }
    } finally { Pop-Location }

    $java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { (Get-Command java.exe).Source }
    $env:ECMS_API_ORIGIN = "http://127.0.0.1:$ApiPort"
    [void][System.IO.Directory]::CreateDirectory((Join-Path $root '.local'))
    $launch = @{
        FilePath = $java
        ArgumentList = @('-jar','backend/target/backend-1.0.0.jar',"--server.port=$ApiPort","--spring.profiles.active=$profiles")
        WindowStyle = 'Hidden'
        PassThru = $true
        RedirectStandardOutput = '.local/dev-api.log'
        RedirectStandardError = '.local/dev-api-errors.log'
    }
    $backend = Start-Process @launch
    try {
        $ready = $false
        $expected = (Get-Content -Raw 'docs/06-implementation/openapi.json' | ConvertFrom-Json).info.version
        for ($attempt = 0; $attempt -lt 40 -and !$backend.HasExited; $attempt++) {
            try {
                $probe = Invoke-WebRequest "$env:ECMS_API_ORIGIN/api/v1/auth/csrf" -TimeoutSec 2
                $ready = ($probe.Headers['X-ECMS-Contract-Version'] -join '') -eq $expected
            } catch {}
            if ($ready) { break }
            Start-Sleep -Seconds 1
        }
        if (!$ready) { throw 'The matching backend did not start. See .local/dev-api.log and .local/dev-api-errors.log.' }

        Push-Location frontend
        try {
            if (!(Test-Path 'node_modules/.bin/vite.cmd')) {
                npm ci
                if ($LASTEXITCODE -ne 0) { throw 'Frontend dependencies could not be installed.' }
            }
            npm run dev -- --port $WebPort
        } finally { Pop-Location }
    } finally {
        if (!$backend.HasExited) { Stop-Process -Id $backend.Id }
    }
} finally { Pop-Location }
