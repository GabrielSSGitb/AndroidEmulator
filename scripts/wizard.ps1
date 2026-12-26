#Requires -Version 5.1
<#
.SYNOPSIS
    Kotlin Studio graphical wizard: fill in the fields and generate the project.

.DESCRIPTION
    A Windows Forms interface - it opens instantly, with nothing to compile first. The
    actual generation is done by scripts/generate.ps1; this only collects and validates
    the fields.
#>
param(
    [string]$BaseFolder = ""
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
[System.Windows.Forms.Application]::EnableVisualStyles()

$Root = Split-Path -Parent $PSScriptRoot
$Generator = Join-Path $PSScriptRoot 'generate.ps1'
if ([string]::IsNullOrWhiteSpace($BaseFolder)) { $BaseFolder = Split-Path -Parent $Root }

# --------------------------------------------------------------------- style

$ColorBack = [System.Drawing.Color]::FromArgb(21, 24, 31)
$ColorPanel = [System.Drawing.Color]::FromArgb(28, 32, 42)
$ColorText = [System.Drawing.Color]::FromArgb(230, 233, 242)
$ColorMuted = [System.Drawing.Color]::FromArgb(150, 158, 178)
$ColorAccent = [System.Drawing.Color]::FromArgb(91, 124, 255)
$ColorError = [System.Drawing.Color]::FromArgb(255, 107, 107)
$ColorOk = [System.Drawing.Color]::FromArgb(61, 214, 140)

$FontTitle = New-Object System.Drawing.Font('Segoe UI Semibold', 15)
$FontLabel = New-Object System.Drawing.Font('Segoe UI', 8.5)
$FontField = New-Object System.Drawing.Font('Segoe UI', 10)
$FontNote = New-Object System.Drawing.Font('Segoe UI', 8)

$Devices = [ordered]@{
    'pixel9'    = 'Pixel 9  (412 x 923)'
    'pixel9pro' = 'Pixel 9 Pro XL  (448 x 998)'
    'pixel7a'   = 'Pixel 7a  (412 x 892)'
    'galaxys24' = 'Galaxy S24  (384 x 832)'
    'compact'   = 'Compact 5in  (360 x 640)'
    'foldopen'  = 'Foldable, open  (674 x 841)'
    'tablet10'  = 'Tablet 10in  (800 x 1180)'
}

# ------------------------------------------------------------------- helpers

function NewLabel($text, $x, $y, $width = 300) {
    $l = New-Object System.Windows.Forms.Label
    $l.Text = $text
    $l.Location = New-Object System.Drawing.Point($x, $y)
    $l.Size = New-Object System.Drawing.Size($width, 16)
    $l.ForeColor = $ColorMuted
    $l.Font = $FontLabel
    return $l
}

function NewField($x, $y, $width, $value = '') {
    $f = New-Object System.Windows.Forms.TextBox
    $f.Location = New-Object System.Drawing.Point($x, $y)
    $f.Size = New-Object System.Drawing.Size($width, 26)
    $f.Text = $value
    $f.BackColor = $ColorPanel
    $f.ForeColor = $ColorText
    $f.Font = $FontField
    $f.BorderStyle = 'FixedSingle'
    return $f
}

function NewCheck($text, $x, $y, $width, $checked) {
    $c = New-Object System.Windows.Forms.CheckBox
    $c.Text = $text
    $c.Location = New-Object System.Drawing.Point($x, $y)
    $c.Size = New-Object System.Drawing.Size($width, 22)
    $c.ForeColor = $ColorText
    $c.Font = $FontLabel
    $c.Checked = $checked
    $c.FlatStyle = 'Flat'
    return $c
}

function NewButton($text, $x, $y, $width, $height, $primary) {
    $b = New-Object System.Windows.Forms.Button
    $b.Text = $text
    $b.Location = New-Object System.Drawing.Point($x, $y)
    $b.Size = New-Object System.Drawing.Size($width, $height)
    $b.FlatStyle = 'Flat'
    $b.Font = New-Object System.Drawing.Font('Segoe UI', 9.5)
    if ($primary) {
        $b.BackColor = $ColorAccent
        $b.ForeColor = [System.Drawing.Color]::White
        $b.FlatAppearance.BorderSize = 0
    } else {
        $b.BackColor = $ColorPanel
        $b.ForeColor = $ColorText
        $b.FlatAppearance.BorderColor = [System.Drawing.Color]::FromArgb(60, 66, 82)
    }
    return $b
}

function ToSlug([string]$text) {
    $decomposed = $text.Normalize([Text.NormalizationForm]::FormD)
    $clean = New-Object Text.StringBuilder
    foreach ($c in $decomposed.ToCharArray()) {
        if ([Globalization.CharUnicodeInfo]::GetUnicodeCategory($c) -ne [Globalization.UnicodeCategory]::NonSpacingMark) {
            [void]$clean.Append($c)
        }
    }
    $slug = ($clean.ToString() -replace '[^a-zA-Z0-9]+', '-').Trim('-').ToLower()
    if ([string]::IsNullOrWhiteSpace($slug)) { return 'kotlin-app' }
    return $slug
}

# -------------------------------------------------------------------- window

$form = New-Object System.Windows.Forms.Form
$form.Text = 'Kotlin Studio - new project'
$form.Size = New-Object System.Drawing.Size(720, 636)
$form.StartPosition = 'CenterScreen'
$form.BackColor = $ColorBack
$form.ForeColor = $ColorText
$form.FormBorderStyle = 'FixedSingle'
$form.MaximizeBox = $false
$form.Font = $FontField

$title = New-Object System.Windows.Forms.Label
$title.Text = 'New Kotlin project'
$title.Location = New-Object System.Drawing.Point(28, 20)
$title.Size = New-Object System.Drawing.Size(450, 30)
$title.Font = $FontTitle
$title.ForeColor = $ColorText

$subtitle = New-Object System.Windows.Forms.Label
$subtitle.Text = 'Fill in the fields and click Save. Out comes the whole project structure, emulator included.'
$subtitle.Location = New-Object System.Drawing.Point(28, 50)
$subtitle.Size = New-Object System.Drawing.Size(650, 34)
$subtitle.Font = $FontNote
$subtitle.ForeColor = $ColorMuted

$form.Controls.AddRange(@($title, $subtitle))

# -------------------------------------------------------------------- fields

$y = 96

$form.Controls.Add((NewLabel 'PROJECT NAME' 28 $y))
$txtName = NewField 28 ($y + 18) 400 'My App'
$form.Controls.Add($txtName)

$form.Controls.Add((NewLabel 'VERSION' 452 $y 100))
$txtVersion = NewField 452 ($y + 18) 100 '1.0.0'
$form.Controls.Add($txtVersion)

$form.Controls.Add((NewLabel 'JDK' 576 $y 100))
$cmbJdk = New-Object System.Windows.Forms.ComboBox
$cmbJdk.Location = New-Object System.Drawing.Point(576, ($y + 18))
$cmbJdk.Size = New-Object System.Drawing.Size(100, 26)
$cmbJdk.DropDownStyle = 'DropDownList'
$cmbJdk.BackColor = $ColorPanel
$cmbJdk.ForeColor = $ColorText
$cmbJdk.FlatStyle = 'Flat'
[void]$cmbJdk.Items.AddRange(@('17', '21', '25'))
$cmbJdk.SelectedItem = '21'
$form.Controls.Add($cmbJdk)

$y += 62
$form.Controls.Add((NewLabel 'PACKAGE  (com.example.myapp)' 28 $y))
$txtPackage = NewField 28 ($y + 18) 400 'com.example.myapp'
$form.Controls.Add($txtPackage)

$form.Controls.Add((NewLabel 'ORGANIZATION' 452 $y 224))
$txtOrg = NewField 452 ($y + 18) 224 ''
$form.Controls.Add($txtOrg)

$y += 62
$form.Controls.Add((NewLabel 'DESTINATION FOLDER' 28 $y))
$txtDestination = NewField 28 ($y + 18) 540 (Join-Path $BaseFolder 'my-app')
$form.Controls.Add($txtDestination)
$btnBrowse = NewButton 'Browse...' 580 ($y + 17) 96 28 $false
$form.Controls.Add($btnBrowse)

$y += 62
$form.Controls.Add((NewLabel 'DESCRIPTION' 28 $y))
$txtDescription = NewField 28 ($y + 18) 648 'A Kotlin app with an emulator of its own.'
$form.Controls.Add($txtDescription)

$y += 62
$form.Controls.Add((NewLabel 'APP DISPLAY NAME' 28 $y))
$txtLabel = NewField 28 ($y + 18) 320 'My App'
$form.Controls.Add($txtLabel)

$form.Controls.Add((NewLabel 'DEFAULT EMULATOR DEVICE' 372 $y 304))
$cmbDevice = New-Object System.Windows.Forms.ComboBox
$cmbDevice.Location = New-Object System.Drawing.Point(372, ($y + 18))
$cmbDevice.Size = New-Object System.Drawing.Size(304, 26)
$cmbDevice.DropDownStyle = 'DropDownList'
$cmbDevice.BackColor = $ColorPanel
$cmbDevice.ForeColor = $ColorText
$cmbDevice.FlatStyle = 'Flat'
foreach ($key in $Devices.Keys) { [void]$cmbDevice.Items.Add($Devices[$key]) }
$cmbDevice.SelectedIndex = 0
$form.Controls.Add($cmbDevice)

# ------------------------------------------------------------------- options

$y += 66
$line = New-Object System.Windows.Forms.Label
$line.Location = New-Object System.Drawing.Point(28, $y)
$line.Size = New-Object System.Drawing.Size(648, 1)
$line.BackColor = [System.Drawing.Color]::FromArgb(48, 54, 68)
$form.Controls.Add($line)

$y += 14
$form.Controls.Add((NewLabel 'WHEN DONE' 28 $y))

$hasVsCode = [bool](Get-Command code -ErrorAction SilentlyContinue)
$hasGit = [bool](Get-Command git -ErrorAction SilentlyContinue)

$y += 20
$chkVsCode = NewCheck 'Open the project in VS Code' 28 $y 300 $hasVsCode
$chkVsCode.Enabled = $hasVsCode
$form.Controls.Add($chkVsCode)

$chkGit = NewCheck 'Initialize a git repository' 372 $y 300 $hasGit
$chkGit.Enabled = $hasGit
$form.Controls.Add($chkGit)

$y += 26
$chkRun = NewCheck 'Launch the emulator (./run dev) - the first run downloads dependencies' 28 $y 640 $false
$form.Controls.Add($chkRun)

# -------------------------------------------------------------------- footer

$lblSummary = New-Object System.Windows.Forms.Label
$lblSummary.Location = New-Object System.Drawing.Point(28, 502)
$lblSummary.Size = New-Object System.Drawing.Size(648, 46)
$lblSummary.Font = $FontNote
$lblSummary.ForeColor = $ColorMuted
$lblSummary.Text = "What you get:  an :app module (Compose, domain, data, tests)  |  an :emulator module, our emulator" +
    "`r`n./run dev and ./run --real with a runnable menu  |  VS Code tasks and debugging already wired" +
    "`r`nconfig/dev.properties and config/prod.properties  |  a README explaining where to start"
$form.Controls.Add($lblSummary)

$lblStatus = New-Object System.Windows.Forms.Label
$lblStatus.Location = New-Object System.Drawing.Point(28, 558)
$lblStatus.Size = New-Object System.Drawing.Size(330, 30)
$lblStatus.Font = $FontNote
$lblStatus.ForeColor = $ColorMuted
$lblStatus.Text = ''
$form.Controls.Add($lblStatus)

$btnSave = NewButton 'Save and generate' 486 552 190 34 $true
$btnCancel = NewButton 'Cancel' 372 552 104 34 $false
$form.Controls.AddRange(@($btnSave, $btnCancel))

# ------------------------------------------------------------------ behavior

# Until the user edits package and destination, both follow the project name.
$script:packageTouched = $false
$script:destinationTouched = $false
$script:labelTouched = $false

$txtPackage.Add_TextChanged({ if ($txtPackage.Focused) { $script:packageTouched = $true } })
$txtDestination.Add_TextChanged({ if ($txtDestination.Focused) { $script:destinationTouched = $true } })
$txtLabel.Add_TextChanged({ if ($txtLabel.Focused) { $script:labelTouched = $true } })

$txtName.Add_TextChanged({
    $slug = ToSlug $txtName.Text
    if (-not $script:packageTouched) {
        $txtPackage.Text = 'com.example.' + ($slug -replace '-', '')
    }
    if (-not $script:destinationTouched) {
        $txtDestination.Text = Join-Path $BaseFolder $slug
    }
    if (-not $script:labelTouched) {
        $txtLabel.Text = $txtName.Text
    }
})

$btnBrowse.Add_Click({
    $dialog = New-Object System.Windows.Forms.FolderBrowserDialog
    $dialog.Description = 'Where to create the project'
    $dialog.SelectedPath = $BaseFolder
    if ($dialog.ShowDialog() -eq 'OK') {
        $slug = ToSlug $txtName.Text
        $txtDestination.Text = Join-Path $dialog.SelectedPath $slug
        $script:destinationTouched = $true
    }
})

$btnCancel.Add_Click({ $form.Close() })

function Validate {
    if ([string]::IsNullOrWhiteSpace($txtName.Text)) { return 'Enter the project name.' }
    if ($txtPackage.Text -notmatch '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$') {
        return 'Invalid package. Use lowercase and at least two parts: com.example.myapp'
    }
    if ([string]::IsNullOrWhiteSpace($txtDestination.Text)) { return 'Enter the destination folder.' }
    if ($txtVersion.Text -notmatch '^\d+(\.\d+){0,3}$') { return 'Invalid version. Use something like 1.0.0' }
    return $null
}

$btnSave.Add_Click({
    $problem = Validate
    if ($problem) {
        $lblStatus.ForeColor = $ColorError
        $lblStatus.Text = $problem
        return
    }

    $destination = $txtDestination.Text.Trim()
    $force = $false
    if ((Test-Path $destination) -and @(Get-ChildItem -Path $destination -Force).Count -gt 0) {
        $answer = [System.Windows.Forms.MessageBox]::Show(
            "This folder already exists and has files in it:`n$destination`n`nOverwrite?",
            'Folder is not empty',
            'YesNo',
            'Warning')
        if ($answer -ne 'Yes') { return }
        $force = $true
    }

    $btnSave.Enabled = $false
    $lblStatus.ForeColor = $ColorMuted
    $lblStatus.Text = 'Generating the files...'
    $form.Refresh()

    $deviceId = @($Devices.Keys)[$cmbDevice.SelectedIndex]
    $label = if ([string]::IsNullOrWhiteSpace($txtLabel.Text)) { $txtName.Text } else { $txtLabel.Text }

    try {
        $parameters = @{
            Name        = $txtName.Text.Trim()
            Package     = $txtPackage.Text.Trim()
            Destination = $destination
            Description = $txtDescription.Text.Trim()
            Version     = $txtVersion.Text.Trim()
            Org         = $txtOrg.Text.Trim()
            Jdk         = [string]$cmbJdk.SelectedItem
            Device      = $deviceId
            Label       = $label.Trim()
            Quiet       = $true
        }
        if ($force) { $parameters['Force'] = $true }

        $result = & $Generator @parameters
    } catch {
        $btnSave.Enabled = $true
        $lblStatus.ForeColor = $ColorError
        $lblStatus.Text = "Failed: $($_.Exception.Message)"
        return
    }

    $lblStatus.ForeColor = $ColorOk
    $lblStatus.Text = "Done: $($result.Files) files in $($result.Path)"
    $form.Refresh()

    if ($chkGit.Checked -and $chkGit.Enabled) {
        try {
            Push-Location $destination
            git init -q 2>$null | Out-Null
            git add -A 2>$null | Out-Null
            git -c user.email=kotlin@studio -c user.name="Kotlin Studio" commit -q -m "Initial project generated by Kotlin Studio" 2>$null | Out-Null
        } catch {
            # The repository is a convenience, not a requirement: failing here does not
            # invalidate the generated project.
        } finally {
            Pop-Location
        }
    }

    if ($chkVsCode.Checked -and $chkVsCode.Enabled) {
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/c', 'code', '.' -WorkingDirectory $destination -WindowStyle Hidden
    }

    if ($chkRun.Checked) {
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/k', 'run.bat dev -r emulator' -WorkingDirectory $destination
    }

    [void][System.Windows.Forms.MessageBox]::Show(
        "Project created at:`n$destination`n`nTo run it:`n    cd `"$destination`"`n    run dev`n`nThe menu asks which runnable; the default one opens the emulator.",
        'Project created',
        'OK',
        'Information')

    $form.Close()
})

$txtName.Select()
[void]$form.ShowDialog()
$form.Dispose()
