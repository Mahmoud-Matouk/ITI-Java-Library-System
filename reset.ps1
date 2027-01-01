$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

function Fail([string]$message) {
    Write-Host "ERROR: $message" -ForegroundColor Red
    exit 1
}

$envFile = @{}
if (Test-Path '.env') {
    foreach ($line in Get-Content '.env') {
        $trimmed = $line.Trim()
        if ($trimmed -eq '' -or $trimmed.StartsWith('#')) { continue }
        $eq = $trimmed.IndexOf('=')
        if ($eq -le 0) { continue }
        $key = $trimmed.Substring(0, $eq).Trim()
        $value = $trimmed.Substring($eq + 1).Trim()
        if ($value.Length -ge 2 -and
            (($value[0] -eq '"' -and $value[-1] -eq '"') -or ($value[0] -eq "'" -and $value[-1] -eq "'"))) {
            $value = $value.Substring(1, $value.Length - 2)
        }
        $envFile[$key] = $value
    }
}

function Get-Setting([string]$key) {
    $fromOs = [Environment]::GetEnvironmentVariable($key)
    if ($null -ne $fromOs) { return $fromOs }
    if ($envFile.ContainsKey($key)) { return $envFile[$key] }
    Fail "Missing configuration key '$key'. Set it in .env (see .env.example)."
}

$dbHost = Get-Setting 'DB_HOST'
$dbPort = Get-Setting 'DB_PORT'
$dbName = Get-Setting 'DB_NAME'
$dbUser = Get-Setting 'DB_USER'
$dbPassword = Get-Setting 'DB_PASSWORD'

if ($dbName -notmatch '^[A-Za-z0-9_]+$') {
    Fail "DB_NAME '$dbName' may contain only letters, digits and underscores."
}

$mysql = $null
$cmd = Get-Command 'mysql' -ErrorAction SilentlyContinue
if ($cmd) { $mysql = $cmd.Source }
if (-not $mysql) {
    $candidates = @()
    if ($env:MYSQL_HOME) { $candidates += (Join-Path $env:MYSQL_HOME 'bin\mysql.exe') }
    $candidates += (Get-ChildItem 'C:\Program Files\MySQL\MySQL Server *\bin\mysql.exe' -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | ForEach-Object { $_.FullName })
    $candidates += 'C:\xampp\mysql\bin\mysql.exe'
    $candidates += 'C:\wamp64\bin\mysql\mysql8.0.36\bin\mysql.exe'
    foreach ($candidate in $candidates) {
        if ($candidate -and (Test-Path $candidate)) { $mysql = $candidate; break }
    }
}
if (-not $mysql) {
    Fail 'mysql.exe was not found. Add the MySQL bin folder to PATH or set MYSQL_HOME.'
}

$tmpDir = Join-Path ([IO.Path]::GetTempPath()) ("library_reset_" + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force -Path $tmpDir | Out-Null
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[IO.File]::WriteAllText((Join-Path $tmpDir 'schema.sql'),
    ((Get-Content 'db\schema.sql' -Raw) -replace 'library_system', $dbName), $utf8NoBom)
[IO.File]::WriteAllText((Join-Path $tmpDir 'seed.sql'),
    ((Get-Content 'db\seed.sql' -Raw) -replace 'library_system', $dbName), $utf8NoBom)

$mysqlArgs = @('-h', $dbHost, '-P', $dbPort, '-u', $dbUser, '--default-character-set=utf8mb4')
$oldPassword = $env:MYSQL_PWD
$env:MYSQL_PWD = $dbPassword

try {
    Write-Host "Clearing database '$dbName' ..."
    & $mysql @mysqlArgs -e "DROP DATABASE IF EXISTS ``$dbName``;"
    if ($LASTEXITCODE -ne 0) { Fail "Could not connect to MySQL or drop database '$dbName'." }

    Push-Location $tmpDir
    try {
        & $mysql @mysqlArgs -e 'source schema.sql'
        if ($LASTEXITCODE -ne 0) { Fail 'Could not apply db/schema.sql.' }
        & $mysql @mysqlArgs -e 'source seed.sql'
        if ($LASTEXITCODE -ne 0) { Fail 'Could not apply db/seed.sql.' }
    } finally {
        Pop-Location
    }

    $users = & $mysql @mysqlArgs -N -B -e "SELECT CONCAT(name, ' | ', username, ' | ', role, ' | active=', active) FROM ``$dbName``.users ORDER BY id;"
    if ($LASTEXITCODE -ne 0) { Fail 'Database was reset but the result could not be read.' }

    Write-Host ''
    Write-Host "Database '$dbName' is ready." -ForegroundColor Green
} finally {
    Remove-Item -Recurse -Force $tmpDir -ErrorAction SilentlyContinue
    if ($null -eq $oldPassword) {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    } else {
        $env:MYSQL_PWD = $oldPassword
    }
}
