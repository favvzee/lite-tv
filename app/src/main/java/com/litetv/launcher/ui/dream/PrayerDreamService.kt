package com.litetv.launcher.ui.dream

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.LayoutInflater
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.litetv.launcher.LiteTvApp
import com.litetv.launcher.R
import com.litetv.launcher.core.data.PrayerTimeCalculator
import com.litetv.launcher.core.data.PrayerTimeCalculator.PrayerType
import com.litetv.launcher.ui.home.AdaptiveBackdropView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class PrayerDreamService : DreamService() {

    private val handler = Handler(Looper.getMainLooper())
    private var dreamScope: CoroutineScope? = null
    private var backdropJob: Job? = null
    private var glowAnimator: ObjectAnimator? = null
    private var lastReminderIndex = -1

    private val updateRunnable = object : Runnable {
        override fun run() {
            renderNow()
            handler.postDelayed(this, REFRESH_INTERVAL_MS)
        }
    }

    private lateinit var dreamBackdrop: AdaptiveBackdropView
    private lateinit var dreamBreathingGlow: View
    private lateinit var dreamContent: LinearLayout
    private lateinit var dreamClock: TextView
    private lateinit var dreamDate: TextView
    private lateinit var dreamCity: TextView
    private lateinit var dreamNextPill: TextView
    private lateinit var dreamProgressFill: View
    private lateinit var prayerRow: LinearLayout
    private lateinit var dreamReminder: TextView

    private val slotViews = mutableMapOf<PrayerType, SlotViews>()

    private data class SlotViews(
        val root: View,
        val name: TextView,
        val time: TextView
    )

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = true

        setContentView(R.layout.dream_prayer_times)
        dreamBackdrop = findViewById(R.id.dreamBackdrop)
        dreamBreathingGlow = findViewById(R.id.dreamBreathingGlow)
        dreamContent = findViewById(R.id.dreamContent)
        dreamClock = findViewById(R.id.dreamClock)
        dreamDate = findViewById(R.id.dreamDate)
        dreamCity = findViewById(R.id.dreamCity)
        dreamNextPill = findViewById(R.id.dreamNextPill)
        dreamProgressFill = findViewById(R.id.dreamProgressFill)
        prayerRow = findViewById(R.id.prayerRow)
        dreamReminder = findViewById(R.id.dreamReminder)

        buildPrayerSlots()
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        dreamScope?.cancel()
        dreamScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        applyHomeStyleAndBackdrop()
        startBreathingGlow()
        handler.removeCallbacks(updateRunnable)
        handler.post(updateRunnable)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(updateRunnable)
        glowAnimator?.cancel()
        glowAnimator = null
        backdropJob?.cancel()
        dreamScope?.cancel()
        dreamScope = null
        super.onDreamingStopped()
    }

    private fun startBreathingGlow() {
        glowAnimator?.cancel()
        glowAnimator = ObjectAnimator.ofFloat(dreamBreathingGlow, View.ALPHA, 0.22f, 0.62f).apply {
            duration = 4800L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun applyHomeStyleAndBackdrop() {
        val liteApp = applicationContext as LiteTvApp
        val prefs = liteApp.preferencesStore
        val artworkCache = liteApp.artworkCacheManager

        val overscanScale = prefs.getOverscanPreset().scale
        val horizontal = dp(48f * overscanScale)
        val vertical = dp(28f * overscanScale)
        dreamContent.setPadding(horizontal, vertical, horizontal, vertical)

        val tintEnabled = prefs.isAdaptiveTintEnabled()
        dreamBackdrop.setAmbientTintEnabled(tintEnabled)
        dreamBackdrop.setVignetteAlpha(0.42f)

        dreamBackdrop.setBaseTint(DREAM_BASE_TINT)
        if (tintEnabled) {
            dreamBackdrop.animateAmbientColor(DREAM_BASE_TINT)
        }

        dreamClock.setTextColor(0xFFF7FAFF.toInt())
        dreamDate.setTextColor(WARM_YELLOW_SOFT)
        dreamCity.setTextColor(WARM_YELLOW_SOFT)
        dreamCity.compoundDrawableTintList = ColorStateList.valueOf(WARM_YELLOW)
        dreamNextPill.compoundDrawableTintList = ColorStateList.valueOf(WARM_YELLOW)
        dreamReminder.setTextColor(WARM_QUOTE)

        dreamBreathingGlow.backgroundTintList = ColorStateList.valueOf(
            ColorUtils.setAlphaComponent(WARM_YELLOW, 56)
        )
        dreamNextPill.backgroundTintList = ColorStateList.valueOf(
            ColorUtils.setAlphaComponent(WARM_YELLOW, 56)
        )
        dreamProgressFill.backgroundTintList = ColorStateList.valueOf(
            ColorUtils.setAlphaComponent(WARM_YELLOW, 225)
        )

        backdropJob?.cancel()
        backdropJob = dreamScope?.launch {
            val bitmap = artworkCache.loadDrawableBackdrop(
                DREAM_BACKDROP_KEY,
                R.drawable.bg_dream_prayer
            )
            if (bitmap != null) {
                dreamBackdrop.setStaticArtwork(R.drawable.bg_dream_prayer, bitmap)
            }
        }
    }

    private fun buildPrayerSlots() {
        prayerRow.removeAllViews()
        slotViews.clear()
        val inflater = LayoutInflater.from(this)
        val types = listOf(
            PrayerType.FAJR,
            PrayerType.SUNRISE,
            PrayerType.DHUHR,
            PrayerType.ASR,
            PrayerType.MAGHRIB,
            PrayerType.ISHA
        )
        types.forEach { type ->
            val slot = inflater.inflate(R.layout.item_dream_prayer, prayerRow, false)
            val name = slot.findViewById<TextView>(R.id.prayerName)
            val time = slot.findViewById<TextView>(R.id.prayerTime)
            name.text = getString(labelForType(type))
            prayerRow.addView(slot)
            slotViews[type] = SlotViews(slot, name, time)
        }
    }

    private fun renderNow() {
        val prefs = (applicationContext as LiteTvApp).preferencesStore
        val city = prefs.getPrayerCity()
        val method = prefs.getPrayerMethod()
        val offsetMinutes = prefs.getPrayerOffsetMinutes()
        val use24h = prefs.is24HourClock()
        val accentHighlight = ColorUtils.setAlphaComponent(WARM_YELLOW, 56)
        val accentLabel = WARM_YELLOW

        val today = LocalDate.now()
        val now = LocalTime.now()
        val yesterday = PrayerTimeCalculator.calculate(today.minusDays(1), city, method, offsetMinutes)
        val schedule = PrayerTimeCalculator.calculate(today, city, method, offsetMinutes)
        val tomorrow = PrayerTimeCalculator.calculate(today.plusDays(1), city, method, offsetMinutes)
        val next = PrayerTimeCalculator.nextPrayer(now, schedule, tomorrow)
        val entered = PrayerTimeCalculator.justEnteredPrayer(now, schedule)

        val timeFmt = DateTimeFormatter.ofPattern(
            if (use24h) "HH:mm" else "h:mm a",
            Locale.getDefault()
        )
        val dateFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
        val hijri = PrayerTimeCalculator.formatHijriDate(today)

        dreamClock.text = now.format(timeFmt)
        dreamDate.text = "${today.format(dateFmt)} · $hijri"
        dreamCity.text = city.displayName

        if (entered != null) {
            dreamNextPill.text = getString(R.string.prayer_time_now, getString(labelForType(entered)))
        } else {
            val nextLabel = getString(labelForType(next.type))
            val hours = next.remainingMinutes / 60
            val mins = next.remainingMinutes % 60
            dreamNextPill.text = if (hours > 0) {
                getString(R.string.prayer_next_hours_mins, nextLabel, hours, mins)
            } else {
                getString(R.string.prayer_next_mins, nextLabel, mins)
            }
        }

        val ratio = PrayerTimeCalculator.progressRatio(now, schedule, yesterday, tomorrow)
        dreamProgressFill.pivotX = 0f
        dreamProgressFill.scaleX = ratio.coerceAtLeast(0.03f)

        val slotTimes = mapOf(
            PrayerType.FAJR to schedule.fajr,
            PrayerType.SUNRISE to schedule.sunrise,
            PrayerType.DHUHR to schedule.dhuhr,
            PrayerType.ASR to schedule.asr,
            PrayerType.MAGHRIB to schedule.maghrib,
            PrayerType.ISHA to schedule.isha
        )

        val nowMinutes = now.hour * 60 + now.minute
        slotTimes.forEach { (type, localTime) ->
            val views = slotViews[type] ?: return@forEach
            val isHighlighted = if (entered != null) type == entered else type == next.type
            val slotMinutes = localTime.hour * 60 + localTime.minute
            val isPassed = !isHighlighted && slotMinutes < nowMinutes && !(next.isTomorrow && type == PrayerType.FAJR)
            views.time.text = localTime.format(timeFmt)
            views.root.setBackgroundResource(if (isHighlighted) R.drawable.bg_dream_pill else 0)
            views.root.backgroundTintList =
                if (isHighlighted) ColorStateList.valueOf(accentHighlight) else null
            views.name.setTextColor(
                when {
                    isHighlighted -> accentLabel
                    isPassed -> 0x59FFFFFF
                    else -> 0x99FFFFFF.toInt()
                }
            )
            views.time.setTextColor(
                when {
                    isHighlighted -> 0xFFFFFFFF.toInt()
                    isPassed -> 0x66FFFFFF
                    else -> 0xD9FFFFFF.toInt()
                }
            )
        }

        updateReminder(now)

        // Subtle anti burn-in pixel shift by minute
        val step = (now.hour * 60 + now.minute) % SHIFT_OFFSETS.size
        val (dxDp, dyDp) = SHIFT_OFFSETS[step]
        val density = resources.displayMetrics.density
        dreamContent.animate()
            .translationX(dxDp * density)
            .translationY(dyDp * density)
            .setDuration(600L)
            .start()
    }

    private fun updateReminder(now: LocalTime) {
        val reminders = resources.getStringArray(R.array.dream_reminders)
        if (reminders.isEmpty()) return
        val index = ((now.hour * 60 + now.minute) / 3) % reminders.size
        if (index == lastReminderIndex && dreamReminder.text.isNotEmpty()) return
        lastReminderIndex = index

        val nextText = reminders[index]
        if (dreamReminder.text.isEmpty()) {
            dreamReminder.text = nextText
        } else {
            dreamReminder.animate().cancel()
            dreamReminder.animate()
                .alpha(0f)
                .setDuration(250L)
                .withEndAction {
                    dreamReminder.text = nextText
                    dreamReminder.animate().alpha(1f).setDuration(350L).start()
                }
                .start()
        }
    }

    private fun labelForType(type: PrayerType): Int {
        return when (type) {
            PrayerType.FAJR -> R.string.prayer_fajr
            PrayerType.SUNRISE -> R.string.prayer_sunrise
            PrayerType.DHUHR -> R.string.prayer_dhuhr
            PrayerType.ASR -> R.string.prayer_asr
            PrayerType.MAGHRIB -> R.string.prayer_maghrib
            PrayerType.ISHA -> R.string.prayer_isha
        }
    }

    private fun dp(value: Float): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    companion object {
        private const val REFRESH_INTERVAL_MS = 15_000L
        private const val DREAM_BACKDROP_KEY = "dream_prayer_v2"
        private const val DREAM_BASE_TINT = 0xFF101F3F.toInt()
        private const val WARM_YELLOW = 0xFFD4A243.toInt()
        private const val WARM_YELLOW_SOFT = 0xFFC8A96A.toInt()
        private const val WARM_QUOTE = 0xFFB59E72.toInt()
        private val SHIFT_OFFSETS = listOf(
            0f to 0f,
            8f to 4f,
            10f to -4f,
            4f to -8f,
            -6f to -4f,
            -10f to 2f,
            -6f to 6f,
            2f to 8f
        )
    }
}
