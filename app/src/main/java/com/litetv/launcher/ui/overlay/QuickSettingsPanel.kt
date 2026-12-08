package com.litetv.launcher.ui.overlay

import android.app.Dialog
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import com.litetv.launcher.BuildConfig
import com.litetv.launcher.R
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.databinding.DialogQuickSettingsBinding
import com.litetv.launcher.databinding.ItemDialogActionBinding
import com.litetv.launcher.ui.home.HomeUiState

class QuickSettingsPanel(
    context: Context,
    private val stateProvider: () -> HomeUiState,
    private val onToggleAdaptiveTint: () -> Unit,
    private val onToggleAllApps: () -> Unit,
    private val onToggleShowClock: () -> Unit,
    private val onToggleShowDate: () -> Unit,
    private val onToggleClock24: () -> Unit,
    private val onOpenArtwork: () -> Unit,
    private val onManageHidden: () -> Unit,
    private val onClearRecent: () -> Unit,
    private val onOpenSort: () -> Unit,
    private val onOpenAccent: () -> Unit,
    private val onOpenOverscan: () -> Unit,
    private val onOpenPrayerCity: () -> Unit,
    private val onOpenPrayerMethod: () -> Unit,
    private val onOpenPrayerOffset: () -> Unit,
    private val onOpenScreensaver: () -> Unit,
    private val onOpenLiveTv: () -> Unit,
    private val onOpenWifi: () -> Unit,
    private val onOpenHomeSettings: () -> Unit,
    private val onOpenLanguage: () -> Unit,
    private val onOpenAndroidSettings: () -> Unit,
    private val onOpenAbout: () -> Unit,
    private val onReset: () -> Unit
) : Dialog(context, R.style.Theme_LiteTv_OverlayDialog) {

    private lateinit var binding: DialogQuickSettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogQuickSettingsBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        rebuildRows()
    }

    override fun onStart() {
        super.onStart()
        val density = context.resources.displayMetrics.density
        window?.setLayout(
            (500 * density).toInt(),
            (context.resources.displayMetrics.heightPixels * 0.84f).toInt()
        )
    }

    private val rowBindings = linkedMapOf<String, ItemDialogActionBinding>()

    private fun rebuildRows(focusId: String? = null) {
        val state = stateProvider()

        if (rowBindings.isEmpty()) {
            ensureRow("artwork", context.getString(R.string.settings_artwork)) {
                dismiss()
                onOpenArtwork()
            }
            ensureRow("tint", context.getString(R.string.settings_adaptive_tint)) {
                onToggleAdaptiveTint()
                rebuildRows("tint")
            }
            ensureRow("show_mobile", context.getString(R.string.settings_show_mobile)) {
                onToggleAllApps()
                rebuildRows("show_mobile")
            }
            ensureRow("sort", context.getString(R.string.settings_sort)) {
                dismiss()
                onOpenSort()
            }
            ensureRow("accent", context.getString(R.string.settings_accent)) {
                dismiss()
                onOpenAccent()
            }
            ensureRow("clock_format", context.getString(R.string.settings_clock_format)) {
                onToggleClock24()
                rebuildRows("clock_format")
            }
            ensureRow("show_clock", context.getString(R.string.settings_show_clock)) {
                onToggleShowClock()
                rebuildRows("show_clock")
            }
            ensureRow("show_date", context.getString(R.string.settings_show_date)) {
                onToggleShowDate()
                rebuildRows("show_date")
            }
            ensureRow("overscan", context.getString(R.string.settings_overscan)) {
                dismiss()
                onOpenOverscan()
            }
            ensureRow("prayer_city", context.getString(R.string.settings_prayer_city)) {
                dismiss()
                onOpenPrayerCity()
            }
            ensureRow("prayer_method", context.getString(R.string.settings_prayer_method)) {
                dismiss()
                onOpenPrayerMethod()
            }
            ensureRow("prayer_offset", context.getString(R.string.settings_prayer_offset)) {
                dismiss()
                onOpenPrayerOffset()
            }
            ensureRow("screensaver", context.getString(R.string.settings_screensaver)) {
                dismiss()
                onOpenScreensaver()
            }
            ensureRow("live_tv", context.getString(R.string.settings_live_tv)) {
                dismiss()
                onOpenLiveTv()
            }
            ensureRow("manage_hidden", context.getString(R.string.settings_hidden_manage)) {
                dismiss()
                onManageHidden()
            }
            ensureRow("clear_recent", context.getString(R.string.settings_clear_recent)) {
                dismiss()
                onClearRecent()
            }
            ensureRow("wifi", context.getString(R.string.settings_wifi)) {
                dismiss()
                onOpenWifi()
            }
            ensureRow("home", context.getString(R.string.settings_home)) {
                dismiss()
                onOpenHomeSettings()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ensureRow("language", context.getString(R.string.settings_language)) {
                    dismiss()
                    onOpenLanguage()
                }
            }
            ensureRow("android_settings", context.getString(R.string.settings_android)) {
                dismiss()
                onOpenAndroidSettings()
            }
            ensureRow("about", context.getString(R.string.settings_about)) {
                dismiss()
                onOpenAbout()
            }
            ensureRow("reset", context.getString(R.string.settings_reset)) {
                dismiss()
                onReset()
            }
        }

        updateRow("artwork", context.getString(state.artworkPreset.labelRes))
        updateRow("tint", onOff(state.adaptiveTintEnabled))
        updateRow("show_mobile", onOff(state.filter == LauncherFilter.ALL_APPS))
        updateRow("sort", context.getString(state.sortMode.labelRes))
        updateRow("accent", context.getString(state.accentPreset.labelRes))
        updateRow(
            "clock_format",
            context.getString(if (state.use24HourClock) R.string.clock_24h else R.string.clock_12h)
        )
        updateRow("show_clock", onOff(state.showClock))
        updateRow("show_date", onOff(state.showDate))
        updateRow("overscan", context.getString(state.overscanPreset.labelRes))
        updateRow("prayer_city", state.prayerCity.displayName)
        updateRow("prayer_method", context.getString(state.prayerMethod.labelRes))
        updateRow("prayer_offset", formatOffset(state.prayerOffsetMinutes))
        updateRow("live_tv", liveTvValue(state))
        updateRow(
            "manage_hidden",
            if (state.hiddenCount > 0) {
                context.resources.getQuantityString(
                    R.plurals.settings_hidden_count,
                    state.hiddenCount,
                    state.hiddenCount
                )
            } else {
                ""
            },
            visible = state.hiddenCount > 0
        )
        updateRow("clear_recent", "", visible = state.recentApps.isNotEmpty())
        updateRow("about", BuildConfig.VERSION_NAME)

        val currentFocused = binding.settingsList.findFocus()
        val currentTag = currentFocused?.tag as? String
        val desiredId = focusId ?: currentTag
        val desiredView = desiredId?.let { rowBindings[it]?.root }
            ?.takeIf { it.visibility == View.VISIBLE }

        if (desiredView != null) {
            if (currentFocused !== desiredView) {
                binding.settingsList.post { desiredView.requestFocus() }
            }
            return
        }

        if (currentFocused == null || currentFocused.visibility != View.VISIBLE) {
            val firstVisible = rowBindings.values
                .firstOrNull { it.root.visibility == View.VISIBLE }
                ?.root
            if (firstVisible != null) {
                binding.settingsList.post { firstVisible.requestFocus() }
            }
        }
    }

    private fun ensureRow(id: String, title: String, onClick: () -> Unit) {
        val row = ItemDialogActionBinding.inflate(
            LayoutInflater.from(context),
            binding.settingsList,
            false
        )
        row.itemTitle.text = title
        row.itemValue.text = ""
        row.root.tag = id
        row.root.setOnClickListener { onClick() }
        binding.settingsList.addView(row.root)
        rowBindings[id] = row
    }

    private fun updateRow(id: String, value: String, visible: Boolean = true) {
        val row = rowBindings[id] ?: return
        row.itemValue.text = value
        row.root.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun liveTvValue(state: HomeUiState): String {
        val preferred = state.liveTvPackage
        return when {
            preferred != null -> state.liveTvApp?.label ?: preferred
            state.liveTvApp != null -> context.getString(
                R.string.live_tv_auto_named,
                state.liveTvApp.label
            )
            else -> context.getString(R.string.live_tv_auto)
        }
    }

    private fun formatOffset(minutes: Int): String {
        return when {
            minutes > 0 -> context.getString(R.string.prayer_offset_positive, minutes)
            minutes < 0 -> context.getString(R.string.prayer_offset_negative, -minutes)
            else -> context.getString(R.string.prayer_offset_zero)
        }
    }

    private fun onOff(enabled: Boolean): String {
        return context.getString(
            if (enabled) R.string.settings_on else R.string.settings_off
        )
    }
}
