package org.kszm.mashmate.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Instant

/** How the UI writes dates and times, in English: "Sep 28, 2026", "08:40". */
object Formats {
    private val date = LocalDateTime.Format {
        monthName(MonthNames.ENGLISH_ABBREVIATED)
        char(' ')
        day(Padding.NONE)
        chars(", ")
        year()
    }

    private val time = LocalDateTime.Format {
        hour()
        char(':')
        minute()
    }

    fun date(instant: Instant, timeZone: TimeZone): String = date.format(instant.toLocalDateTime(timeZone))

    fun time(instant: Instant, timeZone: TimeZone): String = time.format(instant.toLocalDateTime(timeZone))

    /** "200 L"; whole liters only. */
    fun liters(volume: Int) = "$volume L"

    /** "Sep 28": the date without the year, e.g. on a chart axis. */
    fun shortDate(instant: Instant, timeZone: TimeZone): String = shortDate.format(instant.toLocalDateTime(timeZone))

    private val shortDate = LocalDateTime.Format {
        monthName(MonthNames.ENGLISH_ABBREVIATED)
        char(' ')
        day(Padding.NONE)
    }

    /** "Oct 18, 08:40": the date without the year, and the time. */
    fun dateTime(instant: Instant, timeZone: TimeZone): String = dateTime.format(instant.toLocalDateTime(timeZone))

    private val dateTime = LocalDateTime.Format {
        monthName(MonthNames.ENGLISH_ABBREVIATED)
        char(' ')
        day(Padding.NONE)
        chars(", ")
        hour()
        char(':')
        minute()
    }

    /** [value] rounded to [decimals] places, always with that many: fixed(4.9, 2) = "4.90". */
    fun fixed(value: Double, decimals: Int): String {
        var factor = 1L
        repeat(decimals) { factor *= 10 }
        val scaled = (abs(value) * factor).roundToLong()
        val sign = if (value < 0 && scaled != 0L) "-" else ""
        val whole = scaled / factor
        if (decimals == 0) return "$sign$whole"
        return "$sign$whole." + (scaled % factor).toString().padStart(decimals, '0')
    }

    fun temperature(celsius: Double) = fixed(celsius, 1)

    fun ph(ph: Double) = fixed(ph, 2)

    fun brix(brix: Double) = fixed(brix, 1)

    /** "7.6 %": the estimated alcohol content. */
    fun abv(abv: Double) = "${fixed(abv, 1)} %"

    /** A stored value as the user would type it: 18.0 → "18", 3.62 → "3.62". */
    fun editable(value: Double): String = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    /** What the user typed as a number, accepting a decimal comma too; null if it is not a number. */
    fun parseDecimal(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()
}

/** The phone's time zone, for showing times. */
@Composable
fun rememberTimeZone(): TimeZone = remember { TimeZone.currentSystemDefault() }
