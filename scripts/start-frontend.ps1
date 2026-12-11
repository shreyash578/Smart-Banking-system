$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Push-Location (Join-Path $projectRoot 'frontend')
try {
    npm run dev -- --host 0.0.0.0
} finally {
    Pop-Location
}