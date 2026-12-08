# Restore Script for TCL BeyondTV (192.168.180.209)
# Mengembalikan semua aplikasi bloatware, kecepatan animasi, dan launcher bawaan Google/Android TV ke kondisi awal.

param(
    [string]$TvIp = "192.168.180.209:5555",
    [switch]$KeepLiteTv
)

Write-Host "Menghubungkan ke TV di $TvIp..." -ForegroundColor Cyan
adb connect $TvIp

$devices = adb devices
if ($devices -notmatch [regex]::Escape($TvIp) + "\s+device") {
    Write-Host "TV belum terhubung atau belum di-Allow di layar TV. Pastikan Wi-Fi sama dan Debugging aktif." -ForegroundColor Red
    exit 1
}

Write-Host "1. Mengembalikan paket sistem & aplikasi bawaan..." -ForegroundColor Yellow
$packages = @(
    "com.tcl.xian.StartandroidService",
    "com.tcl.usercenter",
    "com.tcl.messagebox",
    "com.tcl.tv.tclhome_master",
    "com.tcl.copydatatotv",
    "com.tcl.assistant",
    "uk.co.freeview.bbc_sounds",
    "com.sfr.android.sfrsport",
    "com.android.printspooler",
    "com.android.providers.calendar",
    "com.google.android.syncadapters.calendar",
    "com.google.android.marvin.talkback",
    "com.android.dreams.basic",
    "com.google.android.tvlauncher"
)

foreach ($pkg in $packages) {
    adb -s $TvIp shell pm enable $pkg
}

Write-Host "2. Mengembalikan Launcher bawaan Google/Android TV..." -ForegroundColor Yellow
adb -s $TvIp shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity

if (-not $KeepLiteTv) {
    Write-Host "3. Menghapus LITE TV (jika terpasang)..." -ForegroundColor Yellow
    adb -s $TvIp uninstall com.litetv.launcher 2>$null
}

adb -s $TvIp uninstall com.spocky.projengmenu 2>$null

Write-Host "4. Mengembalikan kecepatan animasi ke awal (1.0x)..." -ForegroundColor Yellow
adb -s $TvIp shell settings put global window_animation_scale 1.0
adb -s $TvIp shell settings put global transition_animation_scale 1.0
adb -s $TvIp shell settings delete global animator_duration_scale

Write-Host "5. Membuka kembali Home bawaan TV..." -ForegroundColor Yellow
adb -s $TvIp shell am start -a android.intent.action.MAIN -c android.intent.category.HOME

Write-Host "Selesai! TV sudah dikembalikan ke kondisi awal." -ForegroundColor Green
