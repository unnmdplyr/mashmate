package org.kszm.mashmate.ui.settings

import org.kszm.mashmate.transfer.ExportSummary
import kotlin.test.Test
import kotlin.test.assertEquals

class ExportSummaryTextTest {

    @Test
    fun countsAreSingularForOne() {
        assertEquals("1 year · 5 barrels · 0 samples", ExportSummary(1, 5, 0).text())
    }
}
