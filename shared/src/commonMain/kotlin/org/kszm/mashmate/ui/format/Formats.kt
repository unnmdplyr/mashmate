package org.kszm.mashmate.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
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
}

/** The phone's time zone, for showing times. */
@Composable
fun rememberTimeZone(): TimeZone = remember { TimeZone.currentSystemDefault() }
