[CmdletBinding()]
param(
    [ValidateSet('Offline', 'Live')] [string] $Mode = 'Offline',
    [switch] $NewRun,
    [switch] $NoBrowser
)

$ErrorActionPreference = 'Stop'

function Get-LocalBundlePath([string] $Folder) {
    if ($Folder -match '^[\x20-\x7E]+$') { return $Folder }

    # PostgreSQL's Windows bootstrap can misread non-ASCII paths with UTF-8 databases.
    $mutex = [Threading.Mutex]::new($false, 'Local\XunwuPortableDemoPath')
    $locked = $false
    try {
        try { $locked = $mutex.WaitOne([TimeSpan]::FromSeconds(10)) }
        catch [Threading.AbandonedMutexException] { $locked = $true }
        if (-not $locked) { throw 'Another demo launcher is assigning a local drive. Retry in a moment.' }

        $identityPath = Join-Path $Folder 'sessions/bundle-identity.txt'
        if (-not [IO.File]::Exists($identityPath)) {
            New-Item -ItemType Directory -Force -Path (Split-Path $identityPath) | Out-Null
            [IO.File]::WriteAllText($identityPath, [Guid]::NewGuid().ToString())
        }
        $identity = [IO.File]::ReadAllText($identityPath)
        $subst = Join-Path $env:WINDIR 'System32/subst.exe'
        $availableDrive = $null
        foreach ($letter in 'Z','Y','X','W','V','U','T','S','R') {
            $drive = "${letter}:"
            $candidate = "$drive\sessions\bundle-identity.txt"
            if ([IO.File]::Exists($candidate) -and [IO.File]::ReadAllText($candidate) -eq $identity) {
                return "$drive\"
            }
            if (-not $availableDrive -and -not [IO.Directory]::Exists("$drive\")) { $availableDrive = $drive }
        }
        if ($availableDrive) {
            & $subst $availableDrive $Folder | Out-Null
            if ($LASTEXITCODE -eq 0) { return "$availableDrive\" }
        }
        throw 'Move or extract the demo to an ASCII path, such as C:\XunwuDemo, then retry.'
    } finally {
        if ($locked) { $mutex.ReleaseMutex() }
        $mutex.Dispose()
    }
}

$bundle = Get-LocalBundlePath $PSScriptRoot
$appDir = Join-Path $bundle 'app'
$pgBin = Join-Path $bundle 'runtime\postgres\bin'
$jreBin = Join-Path $bundle 'runtime\java\bin'
$java = Join-Path $jreBin 'java.exe'
$jar = Join-Path $appDir 'leida-backend.jar'
$webDir = Join-Path $appDir 'web'
$gatewayDir = Join-Path $appDir 'gateway'
$schema = Join-Path $appDir 'schema.sql'
$seed = Join-Path $appDir 'seed.sql'
$fixture = Join-Path $appDir 'demo-data.sql'
$photoDir = Join-Path $bundle 'photos'
$profileDir = Join-Path $bundle "sessions\$Mode"
$latest = Join-Path $profileDir 'latest.json'
$storedPhotos = [ordered]@{
    'demo-lost.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f1.jpg'
    'demo-found.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f2.jpg'
    'demo-other.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f3.jpg'
    'demo-earbuds.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f4.jpg'
    'demo-keys.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f5.jpg'
    'demo-student-card.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f6.jpg'
    'demo-bottle-lost.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f7.jpg'
    'demo-bottle-found.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f8.jpg'
    'demo-drive-lost.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981f9.jpg'
    'demo-drive-found.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981fa.jpg'
    'demo-notebook-lost.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981fb.jpg'
    'demo-notebook-found.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981fc.jpg'
    'demo-pouch-lost.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981fd.jpg'
    'demo-pouch-found.jpg' = 'aed9e200-a323-47ef-a8a1-e3a79e6981fe.jpg'
}

function Invoke-NativeChecked([string] $Executable, [string[]] $Arguments) {
    & $Executable @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Failed to run $Executable (exit $LASTEXITCODE)." }
}

function Get-FreePort([int] $Preferred) {
    $listener = $null
    try {
        $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, $Preferred)
        $listener.Start()
        return ([Net.IPEndPoint]$listener.LocalEndpoint).Port
    } catch {
        if ($Preferred -ne 0) { return Get-FreePort 0 }
        throw
    } finally {
        if ($listener) { $listener.Stop() }
    }
}

function Wait-ForHttp([string] $Url, [Diagnostics.Process] $Process, [string] $Log) {
    for ($attempt = 0; $attempt -lt 45; $attempt++) {
        if ($Process.HasExited) { throw "Process exited. Read $Log" }
        try { return Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 -Uri $Url }
        catch { Start-Sleep -Milliseconds 650 }
    }
    throw "Timed out waiting for $Url. Read $Log"
}

function Show-Site([string] $Site) {
    Write-Host "READY  $Site  [$Mode]" -ForegroundColor Green
    if (-not $NoBrowser) { Start-Process "$Site/" }
}

if (-not [Environment]::Is64BitOperatingSystem) { throw 'This bundle requires Windows x64.' }
if (-not $NewRun -and (Test-Path -LiteralPath $latest -PathType Leaf)) {
    try {
        $previous = Get-Content -Raw -Encoding UTF8 -LiteralPath $latest | ConvertFrom-Json
        $siteUri = [Uri]$previous.Site
        if ($siteUri.Scheme -eq 'http' -and $siteUri.Host -eq '127.0.0.1' -and $siteUri.Port -gt 1023) {
            $gatewayProcess = Get-Process -Id $previous.GatewayPid -ErrorAction SilentlyContinue
            if ($gatewayProcess -and $gatewayProcess.Path -eq $java) {
                $health = Invoke-RestMethod -Uri "$($previous.Site)/api/health" -TimeoutSec 2
                if ($health.code -eq 0) { Show-Site $previous.Site; return }
            }
        }
    } catch {
        Write-Verbose 'The previous demo is unavailable. A new session will be initialized.'
    }
}

$demoSql = @($schema, $seed, $fixture, (Join-Path $appDir 'demo-posts-extra.sql'), (Join-Path $appDir 'demo-posts-images.sql'))
foreach ($required in (@($java, $jar, (Join-Path $webDir 'index.html'), (Join-Path $gatewayDir 'ShowcaseGateway.class')) + $demoSql)) {
    if (-not (Test-Path -LiteralPath $required -PathType Leaf)) { throw "Missing $required. Extract the whole ZIP before starting." }
}

$liveCredential = $null
if ($Mode -eq 'Live') {
    $keyFile = Join-Path $bundle 'config/siliconflow-key.txt'
    if (Test-Path -LiteralPath $keyFile -PathType Leaf) {
        $configuredKey = (Get-Content -Raw -Encoding UTF8 -LiteralPath $keyFile).Trim()
        if ($configuredKey -notmatch '^sk-[A-Za-z0-9_-]{16,}$') { throw 'The bundled SiliconFlow key is invalid.' }
        $liveCredential = [Security.SecureString]::new()
        foreach ($character in $configuredKey.ToCharArray()) { $liveCredential.AppendChar($character) }
        $liveCredential.MakeReadOnly()
        $configuredKey = $null
    } elseif ([string]::IsNullOrWhiteSpace($env:AI_API_KEY)) {
        $liveCredential = Read-Host 'Paste the SiliconFlow API key (input is hidden)' -AsSecureString
        if ($liveCredential.Length -eq 0) { throw 'Provide a SiliconFlow key or start the offline demo.' }
    }
}

$stamp = Get-Date -Format 'yyyyMMdd_HHmmss_fff'
$run = New-Item -Path (Join-Path $profileDir $stamp) -ItemType Directory -Force
$uploads = (New-Item -Path (Join-Path $run.FullName 'uploads') -ItemType Directory).FullName
foreach ($photo in $storedPhotos.Keys) {
    Copy-Item -LiteralPath (Join-Path $photoDir $photo) -Destination (Join-Path $uploads $storedPhotos[$photo])
}

$preferredWebPort = if ($Mode -eq 'Live') { 15173 } else { 15174 }
$webPort = Get-FreePort $preferredWebPort
$apiPort = Get-FreePort 0
while ($apiPort -eq $webPort) { $apiPort = Get-FreePort 0 }
$dbPort = Get-FreePort 0
while ($dbPort -in @($webPort, $apiPort)) { $dbPort = Get-FreePort 0 }
$database = "xunwu_showcase_$stamp"
$pgData = Join-Path $run.FullName 'pgdata'
$pgCtl = Join-Path $pgBin 'pg_ctl.exe'
$pgLog = Join-Path $run.FullName 'postgres.log'
$env:PATH = "$jreBin;$pgBin;$env:PATH"
$env:PGCLIENTENCODING = 'UTF8'
$backend = $null
$gateway = $null
$dbStarted = $false
$site = "http://127.0.0.1:$webPort"

try {
    Write-Host 'Creating the local demo database...'
    Invoke-NativeChecked (Join-Path $pgBin 'initdb.exe') @('-D', $pgData, '-U', 'showcase', '-A', 'trust', '-E', 'UTF8', '--no-locale')
    Invoke-NativeChecked $pgCtl @('start', '-D', $pgData, '-l', $pgLog, '-o', "-h 127.0.0.1 -p $dbPort -c shared_buffers=32MB -c max_connections=25", '-w', '-t', '30')
    $dbStarted = $true
    $connection = @('-h', '127.0.0.1', '-p', "$dbPort", '-U', 'showcase')
    Invoke-NativeChecked (Join-Path $pgBin 'createdb.exe') ($connection + @($database))
    $liveValue = [int]($Mode -eq 'Live')
    Invoke-NativeChecked (Join-Path $pgBin 'psql.exe') ($connection + @('-v', 'ON_ERROR_STOP=1', '-v', "live=$liveValue", '-d', $database, '-f', $schema, '-f', $seed, '-f', $fixture))

    Write-Host 'Starting the application...'
    $env:DB_URL = "jdbc:postgresql://127.0.0.1:$dbPort/$database"
    $env:DB_USER = 'showcase'
    $env:DB_PASSWORD = ''
    $env:UPLOAD_DIR = $uploads
    $env:UPLOAD_PUBLIC_BASE_URL = ''
    $jwtKey = New-Object byte[] 48
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($jwtKey) } finally { $random.Dispose() }
    $env:JWT_SECRET = [Convert]::ToBase64String($jwtKey)
    $env:AI_BASE_URL = 'https://api.siliconflow.cn/v1'
    $env:AI_MODEL = 'Qwen/Qwen3-VL-30B-A3B-Instruct'

    $backendLog = Join-Path $run.FullName 'backend.log'
    $backendArgs = @('-jar', ('"' + $jar + '"'), "--server.port=$apiPort", '--server.address=127.0.0.1')
    if ($Mode -eq 'Offline') { Remove-Item Env:AI_API_KEY -ErrorAction SilentlyContinue }
    if ($liveCredential) {
        $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($liveCredential)
        try { $env:AI_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) }
        finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr); $liveCredential.Dispose() }
    }
    try {
        $backend = Start-Process -FilePath $java -ArgumentList $backendArgs -WorkingDirectory $run.FullName -WindowStyle Hidden -RedirectStandardOutput $backendLog -RedirectStandardError (Join-Path $run.FullName 'backend-error.log') -PassThru
    } finally {
        Remove-Item Env:AI_API_KEY -ErrorAction SilentlyContinue
    }
    $null = Wait-ForHttp "http://127.0.0.1:$apiPort/api/health" $backend $backendLog
    $gatewayLog = Join-Path $run.FullName 'gateway-error.log'
    $gatewayArgs = @('-Djdk.httpclient.allowRestrictedHeaders=host', '-cp', ('"' + $gatewayDir + '"'), 'ShowcaseGateway', ('"' + $webDir + '"'), "$apiPort", "$webPort")
    $gateway = Start-Process -FilePath $java -ArgumentList $gatewayArgs -WorkingDirectory $run.FullName -WindowStyle Hidden -RedirectStandardOutput (Join-Path $run.FullName 'gateway.log') -RedirectStandardError $gatewayLog -PassThru
    $null = Wait-ForHttp "$site/api/health" $gateway $gatewayLog
    $null = Invoke-WebRequest -UseBasicParsing -TimeoutSec 4 -Uri "$site/uploads/$($storedPhotos['demo-found.jpg'])"
    $session = [pscustomobject]@{ Site = $site; Database = $database; Mode = $Mode; BackendPid = $backend.Id; GatewayPid = $gateway.Id; PgData = $pgData; Run = $run.FullName }
    $session | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $run.FullName 'session.json') -Encoding UTF8
    $session | ConvertTo-Json | Set-Content -LiteralPath $latest -Encoding UTF8
} catch {
    if ($gateway -and -not $gateway.HasExited) { Stop-Process -Id $gateway.Id }
    if ($backend -and -not $backend.HasExited) { Stop-Process -Id $backend.Id }
    if ($dbStarted) { & $pgCtl stop -D $pgData -m fast -w -t 20 | Out-Null }
    throw
}

Show-Site $site
