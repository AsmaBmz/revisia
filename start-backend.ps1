# Démarre tous les microservices RévisIA dans le bon ordre.
# Usage :  .\start-backend.ps1            (compile puis démarre)
#          .\start-backend.ps1 -NoBuild   (démarre sans recompiler)
# Les logs sont écrits dans backend\logs\<service>.log
param([switch]$NoBuild)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$backend = Join-Path $root "backend"

# Java / Maven portables (installés dans C:\Users\<vous>\tools) si absents du PATH
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    $jdk = Get-ChildItem "$env:USERPROFILE\tools" -Directory -Filter "jdk-21*" | Select-Object -First 1
    if ($jdk) { $env:JAVA_HOME = $jdk.FullName; $env:Path = "$($jdk.FullName)\bin;$env:Path" }
}
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    $mvn = Get-ChildItem "$env:USERPROFILE\tools" -Directory -Filter "apache-maven*" | Select-Object -First 1
    if ($mvn) { $env:Path = "$($mvn.FullName)\bin;$env:Path" }
}

# Clé Gemini : lue depuis backend\.env (ligne GEMINI_API_KEY=...)
$envFile = Join-Path $backend ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | Where-Object { $_ -match "^\s*([A-Z_]+)\s*=\s*(.+)\s*$" } | ForEach-Object {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2].Trim('"'), "Process")
    }
}
if ($env:GEMINI_API_KEY) { Write-Host "Clé Gemini détectée" -ForegroundColor Green }
else { Write-Host "Pas de clé Gemini : l'IA fonctionnera en mode démo" -ForegroundColor Yellow }

if (-not $NoBuild) {
    Write-Host "Compilation (mvn package)..." -ForegroundColor Cyan
    Push-Location $backend
    mvn -q -B package -DskipTests
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Échec de la compilation" }
    Pop-Location
}

New-Item -ItemType Directory -Force (Join-Path $backend "logs") | Out-Null

function Start-RevisiaService($name) {
    $jar = Join-Path $backend "$name\target\$name-1.0.0.jar"
    $log = Join-Path $backend "logs\$name.log"
    $err = Join-Path $backend "logs\$name.err.log"
    Start-Process java -ArgumentList "-Xmx256m", "-jar", "`"$jar`"" -WorkingDirectory $backend `
        -RedirectStandardOutput $log -RedirectStandardError $err -WindowStyle Hidden | Out-Null
    Write-Host "  -> $name démarré (log : backend\logs\$name.log)"
}

function Wait-RevisiaPort($port, $name) {
    for ($i = 0; $i -lt 90; $i++) {
        try { (New-Object Net.Sockets.TcpClient("localhost", $port)).Close(); Write-Host "  $name prêt (port $port)" -ForegroundColor Green; return }
        catch { Start-Sleep -Seconds 1 }
    }
    throw "$name n'a pas démarré (voir backend\logs)"
}

Write-Host "Services techniques..." -ForegroundColor Cyan
Start-RevisiaService "config-service";    Wait-RevisiaPort 8888 "config-service"
Start-RevisiaService "discovery-service"; Wait-RevisiaPort 8761 "discovery-service"

Write-Host "Services métier..." -ForegroundColor Cyan
foreach ($s in "auth-service", "course-service", "quiz-service", "attempt-service", "ai-service") { Start-RevisiaService $s }
Start-RevisiaService "gateway-service"

Wait-RevisiaPort 8081 "auth-service"; Wait-RevisiaPort 8082 "course-service"; Wait-RevisiaPort 8083 "quiz-service"
Wait-RevisiaPort 8084 "attempt-service"; Wait-RevisiaPort 8085 "ai-service"; Wait-RevisiaPort 8080 "gateway-service"

Write-Host ""
Write-Host "Backend RévisIA démarré." -ForegroundColor Green
Write-Host "  Gateway  : http://localhost:8080"
Write-Host "  Eureka   : http://localhost:8761"
Write-Host "  GraphiQL : http://localhost:8084/graphiql"
Write-Host "Attendez ~30 s que les services s'enregistrent dans Eureka avant d'utiliser l'application."
