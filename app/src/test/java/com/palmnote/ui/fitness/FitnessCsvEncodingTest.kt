package com.palmnote.ui.fitness

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class FitnessCsvEncodingTest {
    @Test
    fun localizedCsvIsEncodedAsUtf8WithSpreadsheetBom() {
        val csv = "日期,时长（秒）,组数,容量（kg）\n2026-12-10,600,4,120.5"

        val bytes = encodeFitnessCsv(csv)

        assertArrayEquals(
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()),
            bytes.take(3).toByteArray()
        )
        assertEquals(csv, bytes.copyOfRange(3, bytes.size).toString(Charsets.UTF_8))
    }
}
