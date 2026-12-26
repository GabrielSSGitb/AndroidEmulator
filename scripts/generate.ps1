#Requires -Version 5.1
<#
.SYNOPSIS
    Generates a complete Kotlin project (app + our emulator) from the template.

.DESCRIPTION
    This is the engine behind the graphical wizard (scripts/wizard.ps1), but it works on
    its own:

        .\scripts\generate.ps1 -Name "My App" -Package com.example.myapp `
                               -Destination C:\dev\my-app

    It copies template/, replaces the __LIKE_THIS__ markers and turns the __PKG__
    directory into the real package path.
#>
param(
    [Parameter(Mandatory = $true)][string]$Name,
    [Parameter(Mandatory = $true)][string]$Package,
    [Parameter(Mandatory = $true)][string]$Destination,
    [string]$Description = "A Kotlin app with an emulator of its own.",
    [string]$Version = "1.0.0",
    [string]$Org = "",
    [ValidateSet("17", "21", "25")][string]$Jdk = "21",
    [string]$Device = "pixel9",
    [string]$Label = "",
    [switch]$Force,
    [switch]$Quiet
)

$ErrorActionPreference = 'Stop'

function Say($text, $color = 'Gray') {
    if (-not $Quiet) { Write-Host $text -ForegroundColor $color }
}

# -------------------------------------------------------------------- helpers

function ToSlug([string]$text) {
    # Decomposes accents (a + ~) and drops the mark, leaving plain ASCII.
    $decomposed = $text.Normalize([Text.NormalizationForm]::FormD)
    $clean = New-Object Text.StringBuilder
    foreach ($char in $decomposed.ToCharArray()) {
        $category = [Globalization.CharUnicodeInfo]::GetUnicodeCategory($char)
        if ($category -ne [Globalization.UnicodeCategory]::NonSpacingMark) {
            [void]$clean.Append($char)
        }
    }
    $slug = ($clean.ToString() -replace '[^a-zA-Z0-9]+', '-').Trim('-').ToLower()
    if ([string]::IsNullOrWhiteSpace($slug)) { return 'kotlin-app' }
    return $slug
}

function ValidatePackage([string]$package) {
    if ($package -notmatch '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$') {
        throw "Invalid package: '$package'. Use something like com.example.myapp (lowercase, 2+ parts)."
    }
    $reserved = @('package', 'class', 'object', 'fun', 'val', 'var', 'in', 'is', 'as', 'when', 'if', 'do')
    foreach ($part in $package.Split('.')) {
        if ($reserved -contains $part) {
            throw "The package cannot contain the reserved word '$part'."
        }
    }
}

# ----------------------------------------------------------------- validation

$Root = Split-Path -Parent $PSScriptRoot
$Template = Join-Path $Root 'template'

if (-not (Test-Path $Template)) { throw "Template not found at $Template" }
if ([string]::IsNullOrWhiteSpace($Name)) { throw "The project name is required." }

$Package = $Package.Trim().ToLower()
ValidatePackage $Package

if ([string]::IsNullOrWhiteSpace($Label)) { $Label = $Name }
$Slug = ToSlug $Name
$PackagePath = $Package -replace '\.', '\'
$PackagePathSlash = $Package -replace '\.', '/'

$Destination = [IO.Path]::GetFullPath($Destination)
if (Test-Path $Destination) {
    $existing = @(Get-ChildItem -Path $Destination -Force)
    if ($existing.Count -gt 0 -and -not $Force) {
        throw "The directory $Destination already exists and is not empty. Use -Force to overwrite."
    }
} else {
    New-Item -ItemType Directory -Path $Destination -Force | Out-Null
}

# ---------------------------------------------------------------------- copy

$Markers = [ordered]@{
    '__PROJECT_NAME__' = $Name
    '__PROJECT_SLUG__' = $Slug
    '__PACKAGE_PATH__' = $PackagePathSlash
    '__PACKAGE__'      = $Package
    '__APP_LABEL__'    = $Label
    '__DESCRIPTION__'  = $Description
    '__VERSION__'      = $Version
    '__ORG__'          = $(if ($Org) { $Org } else { 'your team' })
    '__JDK__'          = $Jdk
    '__DEVICE__'       = $Device
    '__DATE__'         = (Get-Date -Format 'MM/dd/yyyy')
}

$Binary = @('.jar', '.zip', '.png', '.ico', '.jpg', '.gif', '.keystore', '.ttf')
$NoBom = New-Object Text.UTF8Encoding($false)
$copied = 0

Say ''
Say "  Generating $Name" 'White'
Say "  package    : $Package"
Say "  destination: $Destination"
Say ''

foreach ($file in Get-ChildItem -Path $Template -Recurse -File -Force) {
    $relative = $file.FullName.Substring($Template.Length).TrimStart('\', '/')
    # __PKG__ in the path becomes the real package directory: com\example\myapp
    $relativeFinal = $relative.Replace('__PKG__', $PackagePath)
    $targetFile = Join-Path $Destination $relativeFinal

    $folder = Split-Path -Parent $targetFile
    if (-not (Test-Path $folder)) { New-Item -ItemType Directory -Path $folder -Force | Out-Null }

    if ($Binary -contains $file.Extension.ToLower()) {
        Copy-Item -LiteralPath $file.FullName -Destination $targetFile -Force
    } else {
        $text = [IO.File]::ReadAllText($file.FullName)
        foreach ($marker in $Markers.Keys) {
            $text = $text.Replace($marker, [string]$Markers[$marker])
        }
        [IO.File]::WriteAllText($targetFile, $text, $NoBom)
    }
    $copied++
}

# Manifest: records the parameters the project was born with.
$manifest = [ordered]@{
    name         = $Name
    slug         = $Slug
    package      = $Package
    version      = $Version
    organization = $Org
    description  = $Description
    jdk          = $Jdk
    device       = $Device
    generatedAt  = (Get-Date -Format 'yyyy-MM-dd HH:mm')
    generator    = 'Kotlin Studio'
}
[IO.File]::WriteAllText(
    (Join-Path $Destination 'project.json'),
    ($manifest | ConvertTo-Json),
    $NoBom
)

Say "  $copied files written." 'Green'
Say ''
Say '  To run it:' 'White'
Say "    cd `"$Destination`""
Say '    .\run.bat dev'
Say ''

# Hands the result back to the caller (the wizard uses this).
[PSCustomObject]@{
    Path    = $Destination
    Name    = $Name
    Package = $Package
    Slug    = $Slug
    Files   = $copied
}
