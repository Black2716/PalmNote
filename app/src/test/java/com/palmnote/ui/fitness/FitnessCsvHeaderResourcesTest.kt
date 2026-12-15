package com.palmnote.ui.fitness

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.palmnote.app.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class FitnessCsvHeaderResourcesTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    @Config(qualifiers = "en")
    fun englishExportHeaderUsesEnglishLabels() {
        assertEquals(
            "Date,Duration (seconds),Sets,Volume (kg)",
            context.getString(R.string.fitness_mine_export_csv_header)
        )
    }

    @Test
    @Config(qualifiers = "zh")
    fun chineseExportHeaderUsesChineseLabels() {
        assertEquals(
            "日期,时长（秒）,组数,容量（kg）",
            context.getString(R.string.fitness_mine_export_csv_header)
        )
    }

    @Test
    @Config(qualifiers = "en")
    fun englishExportFailureOffersRetry() {
        assertEquals(
            "Export failed. Please try again.",
            context.getString(R.string.fitness_mine_export_failed)
        )
        assertEquals("Retry", context.getString(R.string.fitness_mine_export_retry))
    }

    @Test
    @Config(qualifiers = "zh")
    fun chineseExportFailureOffersRetry() {
        assertEquals("导出失败，请重试", context.getString(R.string.fitness_mine_export_failed))
        assertEquals("重试", context.getString(R.string.fitness_mine_export_retry))
    }
}
