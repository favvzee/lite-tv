# Interactive Wi-Fi ADB Installer for LITE TV
# Usage:
#   .\scripts\install-to-tv.ps1
#   .\scripts\install-to-tv.ps1 -TvIp 192.168.180.209
#   .\scripts\install-to-tv.ps1 -TvIp 192.168.180.209:5555 -ApkPath .\app-release.apk

param(
    [string]$TvIp,
    [string]$ApkPath
)

$ErrorActionPreference = "Stop"

if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
    Write-Host "adb not found in PATH. Install Android Platform-Tools and try again." -ForegroundColor Red
    exit 1
}

if ([string]::IsNullOrWhiteSpace($TvIp)) {
    $TvIp = Read-Host "Enter your Android TV IP address (e.g. 192.168.1.50)"
}
$TvIp = $TvIp.Trim()
if ([string]::IsNullOrWhiteSpace($TvIp)) {
    Write-Host "TV IP address is required." -ForegroundColor Red
    exit 1
}
if ($TvIp -notmatch ":\d+$") {
    $TvIp = "${TvIp}:5555"
}

if ([string]::IsNullOrWhiteSpace($ApkPath)) {
    $localRelease = Join-Path $PSScriptRoot "..\app\build\outputs\apk\release\app-release.apk"
    $localDebug = Join-Path $PSScriptRoot "..\app\build\outputs\apk\debug\app-debug.apk"
    if (Test-Path $localRelease) {
        $ApkPath = (Resolve-Path $localRelease).Path
    } elseif (Test-Path $localDebug) {
        $ApkPath = (Resolve-Path $localDebug).Path
    } else {
        $ApkPath = Join-Path $env:TEMP "lite-tv-release.apk"
        $releaseUrl = "https://github.com/favvzee/lite-tv/releases/latest/download/app-release.apk"
        Write-Host "Downloading latest LITE TV APK from GitHub Releases..." -ForegroundColor Cyan
        Invoke-WebRequest -Uri $releaseUrl -OutFile $ApkPath
    }
}

if (-not (Test-Path $ApkPath)) {
    Write-Host "APK file not found: $ApkPath" -ForegroundColor Red
    exit 1
}

Write-Host "Connecting to TV at $TvIp..." -ForegroundColor Cyan
adb connect $TvIp | Out-Null

$devices = adb devices
if ($devices -match [regex]::Escape($TvIp) + "\s+unauthorized") {
    Write-Host "Please accept the 'Allow USB debugging' prompt on your TV screen, then press Enter." -ForegroundColor Yellow
    Read-Host | Out-Null
    $devices = adb devices
}

if ($devices -notmatch [regex]::Escape($TvIp) + "\s+device") {
    Write-Host "Could not connect to $TvIp. Make sure Developer Options -> USB/Network Debugging is enabled on the same Wi-Fi." -ForegroundColor Red
    exit 1
}

Write-Host "Installing $(Split-Path $ApkPath -Leaf)..." -ForegroundColor Cyan
adb -s $TvIp install -r $ApkPath
if ($LASTEXITCODE -ne 0) {
    Write-Host "Install failed." -ForegroundColor Red
    exit 1
}

$setDefault = Read-Host "Set LITE TV as your default Home launcher? (y/N)"
if ($setDefault -match "^[yY]") {
    adb -s $TvIp shell cmd package set-home-activity com.litetv.launcher/.ui.home.HomeActivity
    adb -s $TvIp shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
} else {
    adb -s $TvIp shell am start -n com.litetv.launcher/.ui.home.HomeActivity
}

Write-Host "Done! LITE TV is now running on your TV." -ForegroundColor Green
