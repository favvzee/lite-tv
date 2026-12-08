package com.litetv.launcher.core.data

import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PrayerTimeCalculatorTest {

    @Test
    fun yogyakartaScheduleIsChronologicalAndRealistic() {
        val date = LocalDate.of(2026, 12, 2)
        val schedule = PrayerTimeCalculator.calculate(date, PrayerCity.YOGYAKARTA)

        assertTrue(schedule.fajr.isAfter(LocalTime.of(3, 30)))
        assertTrue(schedule.fajr.isBefore(LocalTime.of(4, 30)))
        assertTrue(schedule.sunrise.isAfter(schedule.fajr))
        assertTrue(schedule.dhuhr.isAfter(LocalTime.of(11, 15)))
        assertTrue(schedule.dhuhr.isBefore(LocalTime.of(12, 0)))
        assertTrue(schedule.asr.isAfter(schedule.dhuhr))
        assertTrue(schedule.maghrib.isAfter(LocalTime.of(17, 25)))
        assertTrue(schedule.maghrib.isBefore(LocalTime.of(18, 15)))
        assertTrue(schedule.isha.isAfter(schedule.maghrib))
    }

    @Test
    fun nextPrayerWrapsToTomorrowFajrAfterIsha() {
        val date = LocalDate.of(2026, 12, 2)
        val today = PrayerTimeCalculator.calculate(date, PrayerCity.YOGYAKARTA)
        val tomorrow = PrayerTimeCalculator.calculate(date.plusDays(1), PrayerCity.YOGYAKARTA)

        val next = PrayerTimeCalculator.nextPrayer(LocalTime.of(22, 0), today, tomorrow)
        assertEquals(PrayerTimeCalculator.PrayerType.FAJR, next.type)
        assertTrue(next.isTomorrow)
        assertTrue(next.remainingMinutes in 300..450)
    }

    @Test
    fun progressAndHijriDateAreValid() {
        val date = LocalDate.of(2026, 12, 2)
        val yesterday = PrayerTimeCalculator.calculate(date.minusDays(1), PrayerCity.YOGYAKARTA)
        val today = PrayerTimeCalculator.calculate(date, PrayerCity.YOGYAKARTA)
        val tomorrow = PrayerTimeCalculator.calculate(date.plusDays(1), PrayerCity.YOGYAKARTA)

        val ratio = PrayerTimeCalculator.progressRatio(LocalTime.of(14, 0), today, yesterday, tomorrow)
        assertTrue(ratio in 0f..1f)

        val entered = PrayerTimeCalculator.justEnteredPrayer(today.maghrib.plusMinutes(2), today)
        assertEquals(PrayerTimeCalculator.PrayerType.MAGHRIB, entered)

        val hijri = PrayerTimeCalculator.formatHijriDate(date)
        assertTrue(hijri.endsWith(" H"))
    }

    @Test
    fun calculationMethodAndOffsetAdjustSchedule() {
        val date = LocalDate.of(2026, 12, 2)
        val kemenag = PrayerTimeCalculator.calculate(date, PrayerCity.JAKARTA, PrayerMethod.KEMENAG, 0)
        val muhammadiyah = PrayerTimeCalculator.calculate(date, PrayerCity.JAKARTA, PrayerMethod.MUHAMMADIYAH, 0)
        val shifted = PrayerTimeCalculator.calculate(date, PrayerCity.JAKARTA, PrayerMethod.KEMENAG, 3)

        assertTrue(muhammadiyah.fajr.isAfter(kemenag.fajr))
        assertEquals(kemenag.dhuhr.plusMinutes(3), shifted.dhuhr)
        assertEquals(kemenag.maghrib.plusMinutes(3), shifted.maghrib)
    }

    @Test
    fun expandedCitiesCoverAllIndonesianTimeZones() {
        val offsets = PrayerCity.entries.map { it.timeZoneOffsetHours }.toSet()
        assertTrue(offsets.containsAll(listOf(7.0, 8.0, 9.0)))
        assertTrue(PrayerCity.entries.size >= 35)
    }
}
