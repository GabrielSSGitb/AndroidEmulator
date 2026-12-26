#Requires -Version 5.1
<#
.SYNOPSIS
    Boots __PROJECT_NAME__ in the chosen environment and lets you pick the runnable.

.DESCRIPTION
    The runnables live in runnables.json, at the project root. Without -Runnable, the
    script lists what exists and asks.

.PARAMETER Environment
    "dev" (default) or "prod". Positional: ./run dev

.PARAMETER Real
    PRODUCTION environment (config/prod.properties). Same as ./run --real.

.PARAMETER Runnable
    Id of the runnable. Without it, the menu shows up.

.PARAMETER DebugJvm
    Starts the JVM waiting for the debugger on port 5005 (VS Code: "Attach to runnable").

.PARAMETER List
    Only prints the available runnables and exits.
#>
param(
    [Parameter(Position = 0)][string]$Environment = "dev",
    [switch]$Real,
    [Alias("r")][string]$Runnable,
    # No "debug" alias: in an advanced function, -Debug is already a PowerShell common parameter.
    [switch]$DebugJvm,
    [Alias("l")][switch]$List,
    [string]$Device,
    [string]$Theme,
    [switch]$UseDefault,
    [Parameter(ValueFromRemainingArguments = $true)][string[]]$Extra
)

$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot

function Title($text) {
    Write-Host ''
    Write-Host ('=' * 52) -ForegroundColor DarkGray
    Write-Host "  $text" -ForegroundColor White
    Write-Host ('=' * 52) -ForegroundColor DarkGray
}
function Ok($t) { Write-Host "  $t" -ForegroundColor Green }
function Warn($t) { Write-Host "  $t" -ForegroundColor Yellow }
function Fail($t) { Write-Host "  $t" -ForegroundColor Red }

function Usage {
    Write-Host ''
    Write-Host '  __PROJECT_NAME__' -ForegroundColor White
    Write-Host ''
    Write-Host '    ./run                   dev environment, asks which runnable'
    Write-Host '    ./run dev               test environment (sample data)'
    Write-Host '    ./run --real            production environment (data on disk)'
    Write-Host '    ./run dev -r emulator   pick the runnable up front'
    Write-Host '    ./run --list            show the runnables'
    Write-Host '    ./run dev --debug       wait for the debugger on port 5005'
    Write-Host ''
    Write-Host '    --device pixel9   change the emulator starting device'
    Write-Host '    --theme dark      start in dark theme'
    Write-Host ''
}

# --------------------------------------------------------------- environment
#
# Accepts both styles: -Real (PowerShell) and --real (bash), in the environment slot or
# after it. Whatever is left over becomes an argument for the app itself (e.g. --smoke 8).

$Tokens = @()
if ($Environment) { $Tokens += $Environment }
if ($Extra) { $Tokens += $Extra }

$Rest = @()
$Chosen = 'dev'

for ($i = 0; $i -lt $Tokens.Count; $i++) {
    $token = [string]$Tokens[$i]
    switch -Regex ($token) {
        '^-{0,2}(real|prod|production)$' { $Real = $true }
        '^-{0,2}(dev|development|test|tests)$' { $Chosen = 'dev' }
        '^-{1,2}(list|l)$' { $List = $true }
        '^-{1,2}(debug|debugger)$' { $DebugJvm = $true }
        '^-{1,2}(default|yes|y)$' { $UseDefault = $true }
        '^-{1,2}(runnable|r)$' { $i++; $Runnable = [string]$Tokens[$i] }
        '^-{1,2}(device|d)$' { $i++; $Device = [string]$Tokens[$i] }
        '^-{1,2}(theme|t)$' { $i++; $Theme = [string]$Tokens[$i] }
        '^-{1,2}(help|h)$' { Usage; exit 0 }
        default { $Rest += $token }
    }
}

if ($Real) { $Chosen = 'prod' }
$Environment = $Chosen
$Extra = $Rest

# ------------------------------------------------------------------ runnables

$RunnablesFile = Join-Path $Root 'runnables.json'
if (-not (Test-Path $RunnablesFile)) {
    Fail "runnables.json not found in $Root"
    exit 1
}
$Config = Get-Content $RunnablesFile -Raw -Encoding UTF8 | ConvertFrom-Json
$Items = @($Config.runnables)

function ShowList {
    Write-Host ''
    Write-Host '  Available runnables:' -ForegroundColor White
    for ($i = 0; $i -lt $Items.Count; $i++) {
        $item = $Items[$i]
        $mark = if ($item.id -eq $Config.default) { '*' } else { ' ' }
        Write-Host ("   {0}{1}. {2,-22} {3}" -f $mark, ($i + 1), $item.name, $item.description)
    }
    Write-Host ''
    Write-Host '   (* = default)' -ForegroundColor DarkGray
}

if ($List) {
    ShowList
    exit 0
}

# ------------------------------------------------------------ which runnable

function FindRunnable($key) {
    if ([string]::IsNullOrWhiteSpace($key)) { return $null }
    $byId = $Items | Where-Object { $_.id -eq $key.Trim().ToLower() } | Select-Object -First 1
    if ($byId) { return $byId }
    $index = 0
    if ([int]::TryParse($key.Trim(), [ref]$index)) {
        if ($index -ge 1 -and $index -le $Items.Count) { return $Items[$index - 1] }
    }
    return $null
}

$Target = FindRunnable $Runnable

if (-not $Target -and -not $UseDefault) {
    # With no interactive terminal (CI, a VS Code task without input) fall back to the default.
    if ([Console]::IsInputRedirected) {
        $Target = FindRunnable $Config.default
    } else {
        Title "__PROJECT_NAME__  -  $($Environment.ToUpper()) environment"
        ShowList
        $answer = Read-Host "  Which runnable? [1-$($Items.Count)] (Enter = default)"
        $Target = if ([string]::IsNullOrWhiteSpace($answer)) {
            FindRunnable $Config.default
        } else {
            FindRunnable $answer
        }
    }
}

if (-not $Target) { $Target = FindRunnable $Config.default }

if (-not $Target) {
    Fail "Runnable '$Runnable' does not exist. Run ./run --list to see the ids."
    exit 1
}

# ------------------------------------------------------------------ arguments

$AppArgs = if ($Target.PSObject.Properties.Name -contains 'args' -and $Target.args) { [string]$Target.args } else { '' }
if ($Device) { $AppArgs = (($AppArgs -replace '--device\s+\S+', '').Trim() + " --device $Device").Trim() }
if ($Theme) { $AppArgs = ($AppArgs + " --theme $Theme").Trim() }
if ($Extra) { $AppArgs = ($AppArgs + ' ' + ($Extra -join ' ')).Trim() }

$CanDebug = $Target.PSObject.Properties.Name -contains 'debug' -and $Target.debug
if ($DebugJvm -and -not $CanDebug) {
    Warn "Runnable '$($Target.id)' does not support debugging; continuing without it."
}

# -------------------------------------------------------------------- summary

Title "__PROJECT_NAME__  -  $($Target.name)"
Write-Host ("  environment : {0}" -f $Environment.ToUpper()) -ForegroundColor $(if ($Environment -eq 'prod') { 'Red' } else { 'Green' })
Write-Host  "  runnable    : $($Target.id)  ($($Target.task))"
if ($AppArgs) { Write-Host "  args        : $AppArgs" }
if ($DebugJvm -and $CanDebug) { Write-Host "  debugger    : port 5005 (the JVM waits for the attach)" -ForegroundColor Cyan }

if ($Environment -eq 'prod') {
    Write-Host ''
    Warn 'REAL MODE: config/prod.properties, data written to data/prod/.'
    Warn 'No sample data - this is the app as the end user would see it.'
}

# ----------------------------------------------------------------------- run

$Gradlew = Join-Path $Root 'gradlew.bat'
if (-not (Test-Path $Gradlew)) {
    Fail "gradlew.bat not found in $Root"
    exit 1
}

$Arguments = @($Target.task, "-PappEnv=$Environment")
if ($AppArgs) { $Arguments += "-PappArgs=$AppArgs" }
if ($DebugJvm -and $CanDebug) { $Arguments += '--debug-jvm' }

Write-Host ''
Write-Host "  > gradlew $($Arguments -join ' ')" -ForegroundColor DarkGray
Write-Host ''

Push-Location $Root
try {
    & $Gradlew @Arguments
    $code = $LASTEXITCODE
} finally {
    Pop-Location
}

Write-Host ''
if ($code -eq 0) {
    Ok "Done: $($Target.name) ($Environment)"
} else {
    Fail "Failed with exit code $code"
}
exit $code
