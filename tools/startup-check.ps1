<#
.SYNOPSIS
    Cold-start budget check for com.tool.decluttr on a connected device.

.DESCRIPTION
    Launches the app from a killed state several times and reports the spans the
    app logs under the DecluttrStartup tag, plus the launch time Android itself
    measures for the first frame.

        Application.onCreate   DecluttrStartup "Application onCreate start"
                               -> "Application onCreate complete"
        MainActivity.onCreate  DecluttrStartup "MainActivity onCreate start"
                               -> "Navigation graph ready ..."
        First frame            am start -W -> TotalTime
        Frame stalls           Choreographer "Skipped N frames" during the launch

    Exits 0 when every run is inside budget, 1 when a budget is missed, 2 when
    no device or emulator is attached.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File tools/startup-check.ps1
    powershell -ExecutionPolicy Bypass -File tools/startup-check.ps1 -Runs 5 -MaxAppOnCreateMs 80
#>
[CmdletBinding()]
param(
    [int]$Runs = 3,
    [int]$MaxAppOnCreateMs = 120,
    [int]$MaxActivityOnCreateMs = 160,
    [int]$MaxLaunchTotalMs = 900,
    [int]$MaxSkippedFrames = 10,
    [string]$Serial
)

$ErrorActionPreference = 'Stop'
$package = 'com.tool.decluttr'
$component = "$package/.MainActivity"

if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
    Write-Host "adb is not on PATH. Add %LOCALAPPDATA%\Android\Sdk\platform-tools to PATH." -ForegroundColor Red
    exit 2
}

if (-not $Serial) {
    $Serials = @(adb devices | Select-String -Pattern '^(\S+)\s+device$' | ForEach-Object { $_.Matches[0].Groups[1].Value })
    if ($Serials.Count -eq 0) {
        Write-Host "No device or emulator attached. Connect one and run 'adb devices' first." -ForegroundColor Yellow
        exit 2
    }
    $Serial = $Serials[0]
}

function Invoke-Adb {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Arguments)
    & adb -s $Serial @Arguments 2>&1
}

function Get-MarkerTime {
    param([string[]]$Lines, [string]$Pattern)
    $match = $Lines | Where-Object { $_ -match $Pattern } | Select-Object -First 1
    if (-not $match) { return $null }
    $tokens = ($match -split '\s+')
    if ($tokens.Count -lt 2) { return $null }
    try {
        return [datetime]::ParseExact("$($tokens[0]) $($tokens[1])", 'MM-dd HH:mm:ss.fff', $null)
    } catch {
        return $null
    }
}

function Get-Millis {
    param([datetime]$From, [datetime]$To)
    if (-not $From -or -not $To) { return $null }
    return [int][math]::Round(($To - $From).TotalMilliseconds)
}

Write-Host "Cold start timings for $package on $Serial ($Runs runs)" -ForegroundColor Cyan
Write-Host ""

$results = @()
for ($i = 1; $i -le $Runs; $i++) {
    Invoke-Adb shell am force-stop $package | Out-Null
    Start-Sleep -Milliseconds 1500
    Invoke-Adb logcat -c | Out-Null

    $launch = (Invoke-Adb shell am start -W -S -n $component) -join "`n"
    Start-Sleep -Milliseconds 800

    $log = (Invoke-Adb logcat -d -s DecluttrStartup:D Choreographer:I) -as [string[]]
    if (-not $log) { $log = @() }

    $total = $null
    if ($launch -match 'TotalTime:\s*(\d+)') { $total = [int]$Matches[1] }
    $wait = $null
    if ($launch -match 'WaitTime:\s*(\d+)') { $wait = [int]$Matches[1] }

    $appStart = Get-MarkerTime -Lines $log -Pattern 'DecluttrStartup: Application onCreate start'
    $appDone = Get-MarkerTime -Lines $log -Pattern 'DecluttrStartup: Application onCreate complete'
    $actStart = Get-MarkerTime -Lines $log -Pattern 'DecluttrStartup: MainActivity onCreate start'
    $navReady = Get-MarkerTime -Lines $log -Pattern 'DecluttrStartup: Navigation graph ready'

    $skipped = 0
    foreach ($line in $log) {
        if ($line -match 'Skipped (\d+) frames') { $skipped += [int]$Matches[1] }
    }

    $results += [pscustomobject]@{
        Run            = $i
        AppOnCreateMs  = (Get-Millis -From $appStart -To $appDone)
        ActivityMs     = (Get-Millis -From $actStart -To $navReady)
        LaunchTotalMs  = $total
        WaitTimeMs     = $wait
        SkippedFrames  = $skipped
    }
}

$results | Format-Table -AutoSize | Out-String -Width 200 | Write-Host

function Get-Median {
    param([int[]]$Values)
    $clean = @($Values | Where-Object { $_ -ne $null })
    if ($clean.Count -eq 0) { return $null }
    $sorted = $clean | Sort-Object
    $middle = [int][math]::Floor($sorted.Count / 2)
    if ($sorted.Count % 2 -eq 1) { return $sorted[$middle] }
    return [int][math]::Round(($sorted[$middle - 1] + $sorted[$middle]) / 2)
}

$appMedian = Get-Median $results.AppOnCreateMs
$actMedian = Get-Median $results.ActivityMs
$totalMedian = Get-Median $results.LaunchTotalMs
$skippedMax = ($results.SkippedFrames | Measure-Object -Maximum).Maximum

Write-Host "Median Application.onCreate : $appMedian ms (budget $MaxAppOnCreateMs)"
Write-Host "Median activity onCreate   : $actMedian ms (budget $MaxActivityOnCreateMs)"
Write-Host "Median launch to 1st frame : $totalMedian ms (budget $MaxLaunchTotalMs)"
Write-Host "Max skipped frames         : $skippedMax (budget $MaxSkippedFrames)"
Write-Host ""

$failures = @()
if ($appMedian -eq $null -or $appMedian -gt $MaxAppOnCreateMs) { $failures += "Application.onCreate $appMedian ms" }
if ($actMedian -eq $null -or $actMedian -gt $MaxActivityOnCreateMs) { $failures += "activity onCreate $actMedian ms" }
if ($totalMedian -ne $null -and $totalMedian -gt $MaxLaunchTotalMs) { $failures += "launch $totalMedian ms" }
if ($skippedMax -gt $MaxSkippedFrames) { $failures += "$skippedMax skipped frames" }

if ($appMedian -eq $null -or $actMedian -eq $null) {
    Write-Host "Startup markers missing: the build does not log DecluttrStartup spans." -ForegroundColor Yellow
    exit 1
}

if ($failures.Count -gt 0) {
    Write-Host "FAIL: $($failures -join ', ')" -ForegroundColor Red
    exit 1
}

Write-Host "PASS" -ForegroundColor Green
exit 0
