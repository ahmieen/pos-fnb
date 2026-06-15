# build.ps1 — build the frontend, bake it into the backend, and package the executable JAR.
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\build.ps1
$ErrorActionPreference = "Stop"

$root    = Split-Path -Parent $PSScriptRoot
$frontend = Join-Path $root "frontend"
$backend  = Join-Path $root "backend"
$static   = Join-Path $backend "src\main\resources\static"
$mvn      = "C:\tools\apache-maven-3.9.9\bin\mvn.cmd"
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Java\jdk-17" }

Write-Host "==> Building frontend..." -ForegroundColor Cyan
npm --prefix $frontend run build

Write-Host "==> Baking frontend into backend static resources..." -ForegroundColor Cyan
if (Test-Path $static) { Get-ChildItem -Force $static | Remove-Item -Recurse -Force }
New-Item -ItemType Directory -Force $static | Out-Null
Copy-Item -Recurse -Force (Join-Path $frontend "dist\*") $static

Write-Host "==> Packaging backend JAR..." -ForegroundColor Cyan
& $mvn -f (Join-Path $backend "pom.xml") -B -DskipTests package

Write-Host "==> Done. Run with:" -ForegroundColor Green
Write-Host '   $env:DB_PASSWORD="..."; java -jar backend\target\pos-0.0.1-SNAPSHOT.jar'
