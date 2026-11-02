package org.kszm.mashmate.ui.format

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class FormatsTest {

    @Test
    fun fixedRoundsAndKeepsTrailingZeros() {
        assertEquals("4.90", Formats.fixed(4.9, 2))
        assertEquals("3.36", Formats.fixed(3.356, 2))
        assertEquals("18.0", Formats.fixed(17.96, 1))
        assertEquals("-2.5", Formats.fixed(-2.45, 1))
        assertEquals("0.0", Formats.fixed(-0.01, 1))
        assertEquals("7", Formats.fixed(6.6, 0))
    }

    @Test
    fun valuesAreShownWithTheirUsualDecimals() {
        assertEquals("17.2", Formats.temperature(17.2))
        assertEquals("3.60", Formats.ph(3.6))
        assertEquals("15.0", Formats.brix(15.0))
        assertEquals("7.6 %", Formats.abv(7.62))
    }

    @Test
    fun editableDropsAnEmptyFraction() {
        assertEquals("18", Formats.editable(18.0))
        assertEquals("3.62", Formats.editable(3.62))
    }

    @Test
    fun aDecimalCommaIsAccepted() {
        assertEquals(18.2, Formats.parseDecimal(" 18,2 "))
        assertEquals(18.2, Formats.parseDecimal("18.2"))
        assertNull(Formats.parseDecimal("abc"))
    }

    @Test
    fun datesAndTimes() {
        val instant = Instant.parse("2026-10-18T08:40:00Z")
        assertEquals("Oct 18, 2026", Formats.date(instant, TimeZone.UTC))
        assertEquals("Oct 18, 08:40", Formats.dateTime(instant, TimeZone.UTC))
        assertEquals("10:40", Formats.time(instant, TimeZone.of("Europe/Budapest")))
    }
}
