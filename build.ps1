$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

if (Test-Path 'out') { Remove-Item -Recurse -Force 'out' }
New-Item -ItemType Directory -Force -Path 'out' | Out-Null

$sources = Get-ChildItem -Path 'src' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
if (-not $sources) {
    Write-Error 'No Java source files found under src.'
    exit 1
}

& javac -encoding UTF-8 -cp 'lib/*' -d 'out' $sources
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Build FAILED.'
    exit $LASTEXITCODE
}

Write-Host "Build OK -> out ($($sources.Count) source files)"
