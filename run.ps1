$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

if (-not (Test-Path 'out\Main.class')) {
    Write-Host 'No build found. Run .\build.ps1 first.'
    exit 1
}

& java -cp 'out;lib/*' Main @args
exit $LASTEXITCODE
