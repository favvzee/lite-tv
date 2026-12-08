package com.litetv.launcher.core.system

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri
import com.litetv.launcher.R
import com.litetv.launcher.core.model.TvAppItem

class AppLaunchHelper(private val context: Context) {

    private val packageManager = context.packageManager

    fun launchApp(item: TvAppItem): Boolean {
        val intent = packageManager.getLeanbackLaunchIntentForPackage(item.packageName)
            ?: packageManager.getLaunchIntentForPackage(item.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(if (item.isLeanback) Intent.CATEGORY_LEANBACK_LAUNCHER else Intent.CATEGORY_LAUNCHER)
                component = item.componentName
            }

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return startSafely(
            intent,
            context.getString(R.string.error_launch, item.label)
        )
    }

    fun uninstallApp(item: TvAppItem): Boolean {
        if (item.isSystemApp) return false
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = "package:${item.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(
            intent,
            context.getString(R.string.error_uninstall, item.label)
        )
    }

    fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(intent, context.getString(R.string.error_settings_unavailable))
    }

    fun openWifiSettings() {
        val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(wifiIntent, null)) {
            openSystemSettings()
        }
    }

    fun openHomeSettings() {
        val homeIntent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(homeIntent, null)) {
            openSystemSettings()
        }
    }

    fun openScreensaverSettings() {
        val dreamIntent = Intent(Settings.ACTION_DREAM_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(dreamIntent, null)) {
            openSystemSettings()
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = "package:$packageName".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(intent, context.getString(R.string.error_app_info))
    }

    fun openAppLanguageSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            openSystemSettings()
            return
        }
        val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(intent, null)) {
            openSystemSettings()
        }
    }

    private fun startSafely(intent: Intent, errorMessage: String?): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            if (errorMessage != null) {
                Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
            }
            false
        }
    }
}
