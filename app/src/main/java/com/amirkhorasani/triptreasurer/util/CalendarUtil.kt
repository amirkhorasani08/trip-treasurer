package com.amirkhorasani.triptreasurer.util

import android.content.Context
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.TripRepository
import java.util.Calendar

/** Calendar systems supported by the app for displaying and picking expense dates. */
enum class CalendarType(val id: String) {
    AUTO("auto"),
    JALALI("jalali"),
    HIJRI("hijri"),
    GREGORIAN("gregorian");

    companion object {
        fun fromId(id: String?): CalendarType = values().firstOrNull { it.id == id } ?: AUTO
    }
}

/** A year / month (1..12) / day date in one of the supported calendars. */
data class CalDate(val year: Int, val month: Int, val day: Int)

/** Persisted calendar preference. "auto" follows the app language. */
object CalendarPrefs {
    private const val KEY_CALENDAR_MODE = "calendar_mode"

    fun selected(ctx: Context): CalendarType {
        val prefs = ctx.getSharedPreferences(TripRepository.PREFS_NAME, Context.MODE_PRIVATE)
        return CalendarType.fromId(prefs.getString(KEY_CALENDAR_MODE, CalendarType.AUTO.id))
    }

    fun set(ctx: Context, type: CalendarType) {
        ctx.getSharedPreferences(TripRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_CALENDAR_MODE, type.id).apply()
    }

    /** Default calendar for the app language: fa → Jalali, ar → Hijri, otherwise Gregorian. */
    fun defaultForLanguage(ctx: Context): CalendarType = when (Fmt.languageCode(ctx)) {
        "fa" -> CalendarType.JALALI
        "ar" -> CalendarType.HIJRI
        else -> CalendarType.GREGORIAN
    }

    /** The calendar actually used right now (resolves AUTO against the app language). */
    fun effective(ctx: Context): CalendarType {
        val sel = selected(ctx)
        return if (sel == CalendarType.AUTO) defaultForLanguage(ctx) else sel
    }
}

/**
 * Pure-Kotlin offline calendar maths (minSdk 24, no external dependencies).
 * All three calendars convert through the Julian Day Number (JDN):
 *  - Gregorian: standard JDN algorithm
 *  - Jalali (Solar Hijri): Borkowski / jalaali-js algorithm, verified leap years
 *  - Hijri (Lunar): tabular civil Islamic calendar (30-year leap cycle)
 */
object DateCalc {
    private const val HIJRI_EPOCH_JDN = 1948440 // 1 Muharram 1 AH (civil tabular epoch)
    private val JALALI_BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
        1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    private class JalCalInfo(val leap: Int, val gy: Int, val march: Int)

    // ------------------------------------------------------------------ Gregorian

    fun gregorianToJdn(y: Int, m: Int, d: Int): Int {
        val a = (14 - m) / 12
        val y2 = y + 4800 - a
        val m2 = m + 12 * a - 3
        return d + (153 * m2 + 2) / 5 + 365 * y2 + y2 / 4 - y2 / 100 + y2 / 400 - 32045
    }

    fun jdnToGregorian(jdn: Int): CalDate {
        val a = jdn + 32044
        val b = (4 * a + 3) / 146097
        val c = a - 146097 * b / 4
        val d = (4 * c + 3) / 1461
        val e = c - 1461 * d / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + m / 10
        return CalDate(year, month, day)
    }

    // ------------------------------------------------------------------ Jalali (Solar Hijri)

    private fun jalCal(jyIn: Int, withoutLeap: Boolean): JalCalInfo {
        val jy = jyIn.coerceIn(JALALI_BREAKS[0], JALALI_BREAKS[JALALI_BREAKS.size - 1] - 1)
        val gy = jy + 621
        var leapJ = -14
        var jp = JALALI_BREAKS[0]
        var jump = 0
        var i = 1
        while (i < JALALI_BREAKS.size) {
            val jm = JALALI_BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ = leapJ + (jump / 33) * 8 + ((jump % 33) / 4)
            jp = jm
            i++
        }
        var n = jy - jp
        leapJ = leapJ + (n / 33) * 8 + (((n % 33) + 3) / 4)
        if (jump % 33 == 4 && jump - n == 4) leapJ += 1
        val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG
        var leap = 0
        if (!withoutLeap) {
            if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
            leap = (((n + 1) % 33) - 1) % 4
            if (leap == -1) leap = 4
        }
        return JalCalInfo(leap, gy, march)
    }

    fun jalaliIsLeap(jy: Int): Boolean = jalCal(jy, false).leap == 0

    fun jalaliMonthLength(jy: Int, jm: Int): Int = when {
        jm <= 6 -> 31
        jm <= 11 -> 30
        jalaliIsLeap(jy) -> 30
        else -> 29
    }

    fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
        val r = jalCal(jy, true)
        return gregorianToJdn(r.gy, 3, r.march) + (jm - 1) * 31 - (jm / 7) * (jm - 7) + jd - 1
    }

    fun jdnToJalali(jdn: Int): CalDate {
        val gy = jdnToGregorian(jdn).year
        var jy = gy - 621
        val r = jalCal(jy, false)
        val jdn1f = gregorianToJdn(gy, 3, r.march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + k / 31
                val jd = (k % 31) + 1
                return CalDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        val jm = 7 + k / 30
        val jd = (k % 30) + 1
        return CalDate(jy, jm, jd)
    }

    // ------------------------------------------------------------------ Hijri (tabular Islamic)

    fun hijriIsLeap(y: Int): Boolean = ((11 * y + 14) % 30) < 11

    fun hijriMonthLength(y: Int, m: Int): Int = when {
        m % 2 == 1 -> 30
        m == 12 && hijriIsLeap(y) -> 30
        else -> 29
    }

    fun hijriToJdn(y: Int, m: Int, d: Int): Int =
        HIJRI_EPOCH_JDN + (y - 1) * 354 + (11 * y + 3) / 30 + 29 * (m - 1) + m / 2 + (d - 1)

    fun jdnToHijri(jdn: Int): CalDate {
        val n = jdn - HIJRI_EPOCH_JDN
        var y = (n.toDouble() * 30.0 / 10631.0).toInt() + 1
        if (y < 1) y = 1
        while (hijriToJdn(y, 1, 1) > jdn) y--
        while (hijriToJdn(y + 1, 1, 1) <= jdn) y++
        var rem = jdn - hijriToJdn(y, 1, 1)
        var m = 1
        while (m < 12 && rem >= hijriMonthLength(y, m)) {
            rem -= hijriMonthLength(y, m)
            m++
        }
        return CalDate(y, m, rem + 1)
    }

    // ------------------------------------------------------------------ Conversions

    /** Converts [date] from its own [type] calendar to the proleptic Gregorian date. */
    fun toGregorian(date: CalDate, type: CalendarType): CalDate = when (type) {
        CalendarType.JALALI -> jdnToGregorian(jalaliToJdn(date.year, date.month, date.day))
        CalendarType.HIJRI -> jdnToGregorian(hijriToJdn(date.year, date.month, date.day))
        else -> date
    }

    fun fromMillis(millis: Long, type: CalendarType): CalDate {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val jdn = gregorianToJdn(gy, gm, gd)
        return when (type) {
            CalendarType.JALALI -> jdnToJalali(jdn)
            CalendarType.HIJRI -> jdnToHijri(jdn)
            else -> CalDate(gy, gm, gd)
        }
    }

    /** Converts a calendar date to epoch millis (local noon, so DST never shifts the day). */
    fun toMillis(date: CalDate, type: CalendarType): Long {
        val g = toGregorian(date, type)
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(g.year, g.month - 1, g.day, 12, 0, 0)
        return cal.timeInMillis
    }

    fun monthLength(type: CalendarType, year: Int, month: Int): Int = when (type) {
        CalendarType.JALALI -> jalaliMonthLength(year, month)
        CalendarType.HIJRI -> hijriMonthLength(year, month)
        else -> {
            val cal = Calendar.getInstance()
            cal.clear()
            cal.set(year, month - 1, 1, 12, 0, 0)
            cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
    }

    // ------------------------------------------------------------------ Formatting

    fun monthNames(ctx: Context, type: CalendarType): Array<String> {
        val resId = when (type) {
            CalendarType.JALALI -> R.array.months_jalali
            CalendarType.HIJRI -> R.array.months_hijri
            else -> R.array.months_gregorian
        }
        return ctx.resources.getStringArray(resId)
    }

    fun shortLabel(ctx: Context, type: CalendarType): String = ctx.getString(
        when (type) {
            CalendarType.JALALI -> R.string.calendar_short_jalali
            CalendarType.HIJRI -> R.string.calendar_short_hijri
            else -> R.string.calendar_short_gregorian
        }
    )

    fun format(ctx: Context, millis: Long, type: CalendarType = CalendarPrefs.effective(ctx)): String {
        if (millis <= 0L) return ""
        val d = fromMillis(millis, type)
        val names = monthNames(ctx, type)
        val monthName = if (d.month in 1..names.size) names[d.month - 1] else d.month.toString()
        return formatParts(ctx, d.year, d.day, monthName)
    }

    fun formatParts(ctx: Context, year: Int, day: Int, monthName: String): String {
        // Day is never zero-padded (۹ di 1405, not ۰۹), which keeps the digit run short and clear.
        val base = ctx.getString(
            R.string.date_full_fmt,
            Fmt.digits(ctx, day.toString()),
            monthName,
            Fmt.digits(ctx, year.toString())
        )
        // Wrap Persian/Arabic dates in an explicit RTL embedding (RLE … PDF) so the day digits
        // never merge with or reorder around a neighboring bullet/dash in a longer RTL line
        // (which made "ترکیه • ۹ دی ۱۴۰۵" render with the bullet glued to the ۹ as "۹۰").
        val rtlLang = Fmt.isPersian(ctx) || Fmt.languageCode(ctx) == "ar"
        return if (rtlLang) "\u202B$base\u202C" else base
    }
}
