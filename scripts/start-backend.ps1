$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$MavenPath = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
if (-not $MavenPath) {
    $MavenPath = Join-Path (Join-Path $env:TEMP 'apache-maven-3.9.9') 'bin\mvn.cmd'
}
if (-not (Test-Path $MavenPath)) {
    $MavenPath = Join-Path $env:LOCALAPPDATA 'Northstar\apache-maven-3.9.9\bin\mvn.cmd'
}
if (-not (Test-Path $MavenPath)) {
    throw 'Maven could not be found. Run npm start from the project root to install it first.'
}

Push-Location (Join-Path $projectRoot 'backend')
try {
    & $MavenPath '-Dspring-boot.run.profiles=local' 'spring-boot:run'
} finally {
    Pop-Location
}