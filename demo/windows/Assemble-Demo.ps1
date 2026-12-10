[CmdletBinding()]
param(
    [Parameter(Mandatory)] [string] $OutputDirectory,
    [Parameter(Mandatory)] [string] $JavaRuntime,
    [Parameter(Mandatory)] [string] $PostgresRuntime,
    [string] $Javac = 'javac.exe',
    [string] $SiliconFlowKeyFile,
    [string] $GuideFile
)

$ErrorActionPreference = 'Stop'

$project = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$java = (Resolve-Path -LiteralPath $JavaRuntime).Path
$postgres = (Resolve-Path -LiteralPath $PostgresRuntime).Path
$jar = Join-Path $project 'backend/target/leida-backend-0.0.1-SNAPSHOT.jar'
$dist = Join-Path $project 'frontend/dist'
foreach ($file in @($jar, (Join-Path $dist 'index.html'), (Join-Path $java 'bin/java.exe'), (Join-Path $postgres 'bin/initdb.exe'))) {
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) {
        throw "Missing $file. Build both applications and provide Windows x64 runtimes."
    }
}

$keySource = $null
if ($SiliconFlowKeyFile) {
    $keySource = (Resolve-Path -LiteralPath $SiliconFlowKeyFile).Path
    if (([IO.File]::ReadAllText($keySource)).Trim() -notmatch '^sk-[A-Za-z0-9_-]{16,}$') {
        throw 'The SiliconFlow key file must contain a single API key.'
    }
}
$guideSource = if ($GuideFile) { (Resolve-Path -LiteralPath $GuideFile).Path }

$output = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputDirectory)
if (Test-Path -LiteralPath $output) { throw "Choose a new output directory: $output" }
$app = New-Item -Path (Join-Path $output 'app') -ItemType Directory -Force
$runtime = New-Item -Path (Join-Path $output 'runtime') -ItemType Directory
$gateway = New-Item -Path (Join-Path $app.FullName 'gateway') -ItemType Directory

foreach ($name in '01-OFFLINE.cmd','02-LIVE.cmd','Start-Demo.ps1') {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot $name) -Destination $output
}
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'START-HERE.txt') -Destination $output
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'photos') -Destination $output -Recurse
Copy-Item -LiteralPath $java -Destination (Join-Path $runtime.FullName 'java') -Recurse
Copy-Item -LiteralPath $postgres -Destination (Join-Path $runtime.FullName 'postgres') -Recurse
Copy-Item -LiteralPath $dist -Destination (Join-Path $app.FullName 'web') -Recurse
Copy-Item -LiteralPath $jar -Destination (Join-Path $app.FullName 'leida-backend.jar')
foreach ($name in 'schema.sql','seed.sql') {
    Copy-Item -LiteralPath (Join-Path $project "database/$name") -Destination $app.FullName
}
foreach ($name in 'demo-data.sql','demo-posts-extra.sql','demo-posts-images.sql') {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot "database/$name") -Destination $app.FullName
}
& $Javac --release 21 -d $gateway.FullName (Join-Path $PSScriptRoot 'ShowcaseGateway.java')
if ($LASTEXITCODE -ne 0) { throw 'Unable to compile the local HTTP gateway.' }

if ($keySource) {
    $config = New-Item -Path (Join-Path $output 'config') -ItemType Directory
    Copy-Item -LiteralPath $keySource -Destination (Join-Path $config.FullName 'siliconflow-key.txt')
}
if ($guideSource) { Copy-Item -LiteralPath $guideSource -Destination $output }
Write-Host "Packaged application: $output"
