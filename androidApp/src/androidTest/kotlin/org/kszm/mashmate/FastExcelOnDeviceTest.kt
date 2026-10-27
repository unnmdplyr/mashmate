package org.kszm.mashmate

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.dhatim.fastexcel.Workbook
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals

/**
 * Checks on a real Android runtime that FastExcel can write a workbook and read it back.
 * Host tests cannot show this: the reader needs the StAX API (javax.xml.stream), which the JVM has but Android does not.
 */
@RunWith(AndroidJUnit4::class)
class FastExcelOnDeviceTest {

    @Test
    fun writeAndReadBackAWorkbook() {
        val bytes = ByteArrayOutputStream().use { out ->
            val workbook = Workbook(out, "MashMate", "1.0")
            val sheet = workbook.newWorksheet("Barrels")
            sheet.value(0, 0, "name")
            sheet.value(0, 1, "volumeLiters")
            sheet.value(1, 0, "Körte")
            sheet.value(1, 1, 200)
            workbook.finish()
            out.toByteArray()
        }

        val rows = ReadableWorkbook(ByteArrayInputStream(bytes)).use { workbook ->
            workbook.findSheet("Barrels").get().read().map { row -> row.map { it.rawValue } }
        }

        assertEquals(listOf(listOf("name", "volumeLiters"), listOf("Körte", "200")), rows)
    }
}
