# Safe Launcher Switcher for TCL BeyondTV
# Usage:
#   .\switch-launcher.ps1 -Target lite-tv  # Set LITE TV as default HOME
#   .\switch-launcher.ps1 -Target stock    # Revert default HOME to stock Android TV launcher (keeps LITE TV installed)
#   .\switch-launcher.ps1 -Target launch   # Launch LITE TV without changing default HOME

param(
    [ValidateSet("lite-tv", "stock", "launch")]
    [string]$Target = "launch",
    [string]$TvIp = "192.168.180.209:5555"
)

adb connect $TvIp

switch ($Target) {
    "lite-tv" {
        adb -s $TvIp shell pm enable com.litetv.launcher
        adb -s $TvIp shell cmd package set-home-activity com.litetv.launcher/.ui.home.HomeActivity
        adb -s $TvIp shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
    }
    "stock" {
        adb -s $TvIp shell pm enable com.google.android.tvlauncher
        adb -s $TvIp shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
        adb -s $TvIp shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
    }
    "launch" {
        adb -s $TvIp shell am start -n com.litetv.launcher/.ui.home.HomeActivity
    }
}
