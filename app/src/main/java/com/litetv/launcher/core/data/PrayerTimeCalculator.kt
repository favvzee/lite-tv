package com.litetv.launcher.core.data

import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod
import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline astronomical prayer time calculator supporting Kemenag RI,
 * Muhammadiyah, and MWL conventions plus optional user minute offset.
 */
object PrayerTimeCalculator {

    enum class PrayerType {
        FAJR,
        SUNRISE,
        DHUHR,
        ASR,
        MAGHRIB,
        ISHA
    }

    data class DailySchedule(
        val fajr: LocalTime,
        val sunrise: LocalTime,
        val dhuhr: LocalTime,
        val asr: LocalTime,
        val maghrib: LocalTime,
        val isha: LocalTime
    )

    data class NextPrayer(
        val type: PrayerType,
        val time: LocalTime,
        val remainingMinutes: Int,
        val isTomorrow: Boolean
    )

    fun calculate(
        date: LocalDate,
        city: PrayerCity,
        method: PrayerMethod = PrayerMethod.KEMENAG,
        offsetMinutes: Int = 0
    ): DailySchedule {
        val jd = julianDay(date.year, date.monthValue, date.dayOfMonth) - city.longitude / 360.0
        val (declination, equationOfTime) = sunPosition(jd)

        val dhuhrHours = 12.0 + city.timeZoneOffsetHours - city.longitude / 15.0 - equationOfTime
        val fajrHours = dhuhrHours - hourAngle(method.fajrAngle, city.latitude, declination)
        val sunriseHours = dhuhrHours - hourAngle(0.833, city.latitude, declination)
        val asrHours = dhuhrHours + asrHourAngle(1.0, city.latitude, declination)
        val maghribHours = dhuhrHours + hourAngle(0.833, city.latitude, declination)
        val ishaHours = dhuhrHours + hourAngle(method.ishaAngle, city.latitude, declination)

        val prayerBuffer = method.defaultIhtiyatMinutes + offsetMinutes
        val sunriseBuffer = -method.defaultIhtiyatMinutes + offsetMinutes

        return DailySchedule(
            fajr = toLocalTime(fajrHours, ihtiyatMinutes = prayerBuffer),
            sunrise = toLocalTime(sunriseHours, ihtiyatMinutes = sunriseBuffer),
            dhuhr = toLocalTime(dhuhrHours, ihtiyatMinutes = prayerBuffer),
            asr = toLocalTime(asrHours, ihtiyatMinutes = prayerBuffer),
            maghrib = toLocalTime(maghribHours, ihtiyatMinutes = prayerBuffer),
            isha = toLocalTime(ishaHours, ihtiyatMinutes = prayerBuffer)
        )
    }

    fun nextPrayer(now: LocalTime, today: DailySchedule, tomorrow: DailySchedule): NextPrayer {
        val nowMinutes = now.hour * 60 + now.minute
        val ordered = listOf(
            PrayerType.FAJR to today.fajr,
            PrayerType.DHUHR to today.dhuhr,
            PrayerType.ASR to today.asr,
            PrayerType.MAGHRIB to today.maghrib,
            PrayerType.ISHA to today.isha
        )
        for ((type, time) in ordered) {
            val targetMinutes = time.hour * 60 + time.minute
            if (targetMinutes > nowMinutes) {
                return NextPrayer(
                    type = type,
                    time = time,
                    remainingMinutes = targetMinutes - nowMinutes,
                    isTomorrow = false
                )
            }
        }
        val fajrMinutes = tomorrow.fajr.hour * 60 + tomorrow.fajr.minute
        return NextPrayer(
            type = PrayerType.FAJR,
            time = tomorrow.fajr,
            remainingMinutes = (24 * 60 - nowMinutes) + fajrMinutes,
            isTomorrow = true
        )
    }

    fun justEnteredPrayer(
        now: LocalTime,
        today: DailySchedule,
        windowMinutes: Int = 5
    ): PrayerType? {
        val nowMinutes = now.hour * 60 + now.minute
        val ordered = listOf(
            PrayerType.FAJR to today.fajr,
            PrayerType.DHUHR to today.dhuhr,
            PrayerType.ASR to today.asr,
            PrayerType.MAGHRIB to today.maghrib,
            PrayerType.ISHA to today.isha
        )
        return ordered.firstOrNull { (_, time) ->
            val diff = nowMinutes - (time.hour * 60 + time.minute)
            diff in 0 until windowMinutes
        }?.first
    }

    fun progressRatio(
        now: LocalTime,
        today: DailySchedule,
        yesterday: DailySchedule,
        tomorrow: DailySchedule
    ): Float {
        val nowMinutes = now.hour * 60 + now.minute
        val ordered = listOf(
            today.fajr,
            today.dhuhr,
            today.asr,
            today.maghrib,
            today.isha
        ).map { it.hour * 60 + it.minute }

        val idx = ordered.indexOfFirst { it > nowMinutes }
        val (prevMinutes, nextMinutes) = when (idx) {
            0 -> {
                val yesterdayIsha = (yesterday.isha.hour * 60 + yesterday.isha.minute) - 1440
                yesterdayIsha to ordered[0]
            }
            -1 -> {
                val tomorrowFajr = (tomorrow.fajr.hour * 60 + tomorrow.fajr.minute) + 1440
                ordered.last() to tomorrowFajr
            }
            else -> ordered[idx - 1] to ordered[idx]
        }
        val span = (nextMinutes - prevMinutes).coerceAtLeast(1)
        return ((nowMinutes - prevMinutes).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun formatHijriDate(date: LocalDate): String {
        val hijri = HijrahDate.from(date)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val year = hijri.get(ChronoField.YEAR)
        val monthName = HIJRI_MONTHS.getOrElse(month - 1) { "" }
        return "$day $monthName $year H"
    }

    private val HIJRI_MONTHS = listOf(
        "Muharram",
        "Safar",
        "Rabiul Awal",
        "Rabiul Akhir",
        "Jumadil Awal",
        "Jumadil Akhir",
        "Rajab",
        "Sya'ban",
        "Ramadhan",
        "Syawal",
        "Dzulqa'dah",
        "Dzulhijjah"
    )

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2(cosDeg(e) * sinDeg(l), cosDeg(l)) * 180.0 / Math.PI / 15.0
        val decl = asin(sinDeg(e) * sinDeg(l)) * 180.0 / Math.PI
        val eqTime = q / 15.0 - fixHour(ra)
        return decl to eqTime
    }

    private fun hourAngle(angleDeg: Double, latDeg: Double, declDeg: Double): Double {
        val cosH = (-sinDeg(angleDeg) - sinDeg(latDeg) * sinDeg(declDeg)) /
            (cosDeg(latDeg) * cosDeg(declDeg))
        val clamped = cosH.coerceIn(-1.0, 1.0)
        return acos(clamped) * 180.0 / Math.PI / 15.0
    }

    private fun asrHourAngle(factor: Double, latDeg: Double, declDeg: Double): Double {
        val angle = -atan(1.0 / (factor + tan(Math.toRadians(kotlin.math.abs(latDeg - declDeg))))) *
            180.0 / Math.PI
        return hourAngle(angle, latDeg, declDeg)
    }

    private fun toLocalTime(hours: Double, ihtiyatMinutes: Int): LocalTime {
        val totalMinutes = (fixHour(hours) * 60.0).roundToInt() + ihtiyatMinutes
        val wrapped = ((totalMinutes % 1440) + 1440) % 1440
        return LocalTime.of(wrapped / 60, wrapped % 60)
    }

    private fun sinDeg(deg: Double): Double = sin(Math.toRadians(deg))
    private fun cosDeg(deg: Double): Double = cos(Math.toRadians(deg))

    private fun fixAngle(deg: Double): Double {
        val res = deg % 360.0
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(hour: Double): Double {
        val res = hour % 24.0
        return if (res < 0) res + 24.0 else res
    }
}
