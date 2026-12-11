$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Set-Location $projectRoot

$docker = Get-Command docker -ErrorAction SilentlyContinue
if ($docker) {
    # A Docker CLI can be installed while its daemon is stopped. Only choose
    # Compose mode when the engine is reachable; otherwise use the local path.
    & $docker.Source info *> $null
    $dockerEngineAvailable = $LASTEXITCODE -eq 0
} else {
    $dockerEngineAvailable = $false
}

if ($dockerEngineAvailable) {
    docker compose up --build -d
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }

    Start-Process 'http://localhost:5174'
    docker compose ps
    exit 0
}

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Error 'Java is required for local mode. Install JDK 17 or newer, then run npm start again.'
    exit 1
}

$maven = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
if (-not $maven) {
    $cachedMaven = Join-Path (Join-Path $env:TEMP 'apache-maven-3.9.9') 'bin\mvn.cmd'
    if (Test-Path $cachedMaven) {
        $maven = $cachedMaven
    }
}

if (-not $maven) {
    $mavenHome = Join-Path $env:LOCALAPPDATA 'Northstar\apache-maven-3.9.9'
    $maven = Join-Path $mavenHome 'bin\mvn.cmd'
    if (-not (Test-Path $maven)) {
        $downloadDirectory = Split-Path $mavenHome -Parent
        New-Item -ItemType Directory -Path $downloadDirectory -Force | Out-Null
        $archive = Join-Path $downloadDirectory 'apache-maven-3.9.9-bin.zip'
        Write-Output 'Downloading Maven for the local run...'
        $previousProgressPreference = $ProgressPreference
        $ProgressPreference = 'SilentlyContinue'
        try {
            Invoke-WebRequest -Uri 'https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip' -OutFile $archive
            Expand-Archive -Path $archive -DestinationPath $downloadDirectory -Force
            Move-Item -Path (Join-Path $downloadDirectory 'apache-maven-3.9.9') -Destination $mavenHome -Force
        } catch {
            Write-Error "Could not download Maven. Install Maven and try again. $($_.Exception.Message)"
            exit 1
        } finally {
            $ProgressPreference = $previousProgressPreference
        }
    }
}

if (Test-Path '.env') {
    foreach ($line in Get-Content '.env') {
        if ($line -match '^\s*([^#=\s]+)\s*=\s*(.*?)\s*$') {
            [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
        }
    }
}
$env:VITE_GOOGLE_CLIENT_ID = $env:GOOGLE_CLIENT_ID

$backendPortInUse = [bool](Get-NetTCPConnection -State Listen -LocalPort 8080 -ErrorAction SilentlyContinue)
if (-not $backendPortInUse) {
    New-Item -ItemType Directory -Path (Join-Path $projectRoot 'backend\data') -Force | Out-Null
    $backendScript = Join-Path $PSScriptRoot 'start-backend.ps1'
    $backendArguments = "-NoProfile -ExecutionPolicy Bypass -NoExit -File `"$backendScript`""
    Start-Process -FilePath 'powershell.exe' -ArgumentList $backendArguments -WorkingDirectory $projectRoot
}

$frontendPortInUse = [bool](Get-NetTCPConnection -State Listen -LocalPort 5173 -ErrorAction SilentlyContinue)
if (-not $frontendPortInUse) {
    $frontendScript = Join-Path $PSScriptRoot 'start-frontend.ps1'
    $frontendArguments = "-NoProfile -ExecutionPolicy Bypass -NoExit -File `"$frontendScript`""
    Start-Process -FilePath 'powershell.exe' -ArgumentList $frontendArguments -WorkingDirectory $projectRoot
}

Write-Output 'Starting the local app without Docker.'
Write-Output 'Backend: http://localhost:8080  Frontend: http://localhost:5173'
Write-Output 'The local database is stored in backend/data. First startup may take a few minutes while Maven downloads dependencies.'
Start-Process 'http://localhost:5173'
