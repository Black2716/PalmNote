package com.palmnote

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val baselineRule = BaselineProfileRule()

    @Test
    fun generate() {
        // 不写死包名：debug 带 applicationIdSuffix（见 app/build.gradle.kts），
        // 写死 "com.palmnote" 会让这个基准测试在带后缀的构建上找不到应用。
        val target = InstrumentationRegistry.getInstrumentation().targetContext.packageName
        baselineRule.collect(packageName = target) {
            pressHome()
            startActivityAndWait()
        }
    }
}
