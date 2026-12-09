plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
    alias(libs.plugins.baselineProfiles)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt)
}

val localProps =
    run {
        val map = mutableMapOf<String, String>()
        val f = rootProject.file("local.properties")
        if (f.exists()) {
            f.readLines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                    val eq = trimmed.indexOf('=')
                    if (eq > 0) map[trimmed.substring(0, eq).trim()] = trimmed.substring(eq + 1).trim()
                }
            }
        }
        map
    }

// 密钥文件不存在时（如 CI 检出）退化为 unsigned 冒烟构建
val releaseStoreFile = file("../${localProps["RELEASE_STORE_FILE"] ?: "release.jks"}")

android {
    namespace = "com.palmnote.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.palmnote"
        minSdk = 26
        // targetSdk 34：自用侧载，禁用 Android 15+ 强制 predictive back，恢复传统返回动画；
        // compileSdk 保持 36 不损失编译能力。上 Play 时需升回 35+。
        targetSdk = 34
        // versionCode 单调递增：1.5.1 为 17；1.5.0 为 16；1.4.3 正式版为 15；1.4.3-beta3 为 14。
        versionCode = 17
        versionName = libs.versions.palmnote.get()
        // 版本号的单一事实来源就是 `libs.versions.toml` 的 palmnote 键：
        // 界面取 `BuildConfig.VERSION_NAME`（AboutScreen 就是这么读的）。
        // 原先这里还 `resValue` 生成过一个 `app_version` 字符串资源，注释说给 About/AppLock 用，
        // 但两处实际都用 BuildConfig —— 全仓无人引用，已删（lint 的 UnusedResources 也报过它）。

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // README 截图专用：`-PhideDemoBanner=true` 打出的包会隐藏「示例模式」状态条
        // （说明见 AppNavigation）。默认 false —— 发布包必须带状态条。
        buildConfigField(
            "boolean",
            "HIDE_DEMO_BANNER",
            (project.findProperty("hideDemoBanner") == "true").toString()
        )
        vectorDrawables {
            useSupportLibrary = true
        }

        ndk {
            // release 仅 arm64-v8a：手机/平板已全面 64 位，省去 ~30MB 32 位 native 库体积
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        create("release") {
            // 密钥文件不存在时（如 CI 检出）退化为 unsigned 冒烟构建
            if (releaseStoreFile.exists()) {
                storeFile = releaseStoreFile
                storePassword = localProps["RELEASE_STORE_PASSWORD"] ?: ""
                keyAlias = localProps["RELEASE_KEY_ALIAS"] ?: ""
                keyPassword = localProps["RELEASE_KEY_PASSWORD"] ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )

            // CI 无密钥时保持 unsigned 冒烟构建
            if (releaseStoreFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            // debug 补充 x86_64 以便本机模拟器安装（release 仅 arm64-v8a 精简体积）
            ndk {
                abiFilters += listOf("arm64-v8a", "x86_64")
            }
            // debug 与 release 使用同一签名，避免 ANDROID_USER_HOME 或默认 debug.keystore
            // 变化导致签名漂移；CI 无发布密钥时仍退化为默认 debug 签名。
            if (releaseStoreFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            // 本目录是 PalmNote-custom 的 git worktree，与它共享仓库、同基线、同包名。
            // 不加后缀的话，同机安装会互相覆盖，且两边的 Room schema 不同
            // （本项目 v25 / WIP v27），覆盖后必然触发 identity 校验崩溃。
            // 后缀只在 debug 生效；release 保持 com.palmnote 不变。
            // manifest 里的 authorities 都写成 ${applicationId}.*，会自动跟随。
            project.findProperty("palmnote.debugApplicationIdSuffix")
                ?.toString()?.takeIf { it.isNotBlank() }
                ?.let { applicationIdSuffix = it }
        }
    }

    lint {
        abortOnError = true
    }

    testOptions {
        unitTests {
            // Robolectric 需要访问 Android 资源（如 manifest/asset）
            isIncludeAndroidResources = true

            all {
                it.jvmArgs(
                    // MockK 基于 ByteBuddy，需要 JVM Attach API 注入 agent。
                    // JDK 9+ 默认**禁止**进程 attach 自己（jdk.attach.allowAttachSelf
                    // 默认为 false），于是 mockk<T>() 会在类初始化时抛
                    // IllegalStateException: Could not self-attach to current VM。
                    //
                    // 这不是环境或磁盘路径的问题：换 temp 目录、加 UsePerfData、
                    // 换 JVM 参数都无效，只有这一个开关能解决。不开它，
                    // 全项目约 300 个用 MockK 的测试都会失败。
                    "-Djdk.attach.allowAttachSelf=true"
                )
            }
        }
    }

    baselineProfile {
        // 关闭自动生成：已提交静态 baseline-prof.txt，本地 release 构建不再依赖模拟器。
        // 需要更新 profile 时手动执行 generateBaselineProfile 任务。
        automaticGenerationDuringBuild = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.addAll(
                "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
                "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
                "-Xjvm-default=all",
            )
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
        arg("room.generateKotlin", "true")
    }
    sourceSets {
        // Room 2.7 MigrationTestHelper 从 assets 读取导出的 schema，
        // 直接把 schemas 目录挂为 assets，保持单一来源、随 ksp 自动更新。
        // androidTest：instrumentation 测试直接读 APK assets。
        // debug：Robolectric 单测读取的 merged assets 只包含 debug sourceSet，
        //   所以把 schemas 挂到 debug（而非 test），避免打进 release APK。
        getByName("androidTest") {
            assets.srcDirs("$projectDir/schemas", "$rootDir/core/schemas")
        }
        getByName("debug") {
            assets.srcDirs("$projectDir/schemas", "$rootDir/core/schemas")
        }
    }
    // 仅保留中英文本地化资源：剥离 AppCompat/Compose 等库携带的其余 ~80 个语言包
    androidResources {
        localeFilters += listOf("zh", "en")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("robolectric.dependency.repo.url", "https://maven.aliyun.com/repository/central")
    systemProperty("robolectric.dependency.repo.id", "aliyun-central")
    providers.gradleProperty("robolectricOfflineDir").orNull?.let { dir ->
        systemProperty("robolectric.offline", "true")
        systemProperty("robolectric.dependency.dir", dir)
    }
}
// CI 诊断开关：测试 JVM 被原生库打死（exit 134）时，Gradle 只留一个空的 results 目录，
// 看不到崩在哪个用例。加 `-PtestLoggingStarted` 后逐用例打印 STARTED，
// 崩溃前最后一行 STARTED 就是罪魁。默认关闭，避免日常输出被刷屏。
if (hasProperty("testLoggingStarted")) {
    tasks.withType<Test>().configureEach {
        testLogging { events("started") }
    }
}

detekt {
    config.setFrom("$rootDir/config/detekt/detekt.yml")
    baseline = file("$rootDir/config/detekt/baseline.xml")
    buildUponDefaultConfig = true
    allRules = false
}

// 输出文件名：PalmNote-<version>.apk
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            if (output is com.android.build.api.variant.impl.VariantOutputImpl) {
                output.outputFileName = "PalmNote-${output.versionName.get()}.apk"
            }
        }
    }
}

dependencies {
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)

    // Compose
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.window.size)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.animation)
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    // 系统启动画面（Android 12+ 原生 / 低版本由兼容库模拟）：首页数据未就绪时保持，
    // 见 AppStartupState 与 MainActivity.installSplashScreen。
    implementation(libs.core.splashscreen)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Navigation
    implementation(libs.navigation.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // SQLCipher 数据库加密
    implementation(libs.sqlcipher.android)

    // DataStore
    implementation(libs.datastore.preferences)

    // Coil 3.x
    implementation(libs.coil.compose)
    // 仅用于给动作演示素材站补 Referer（见 FitnessImageLoader）。
    // 素材站对无 Referer 请求返回 403，而 Coil 默认不带 — 没有这一层，封面在真机上也拉不到。
    implementation(libs.coil.network.okhttp)

    // 动作演示视频（本地缓存文件播放，不引 downloader —— 缓存逻辑由 FitnessMediaRepository 自己管）
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)

    implementation(project(":core"))

    // Paging3
    implementation(libs.paging.runtime.ktx)
    implementation(libs.paging.compose)

    // WorkManager
    implementation(libs.work.runtime.ktx)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Lunar calendar
    implementation(libs.lunar.java)

    // Core
    implementation(libs.core.ktx)
    // 侧载安装也能在运行期把 ART profile 写进 ReferenceProfile（安装期 dexopt 只吃 APK 内嵌 profile）
    implementation(libs.profileinstaller)
    implementation(libs.appcompat)
    implementation(libs.documentfile)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.process)

    // Biometric
    implementation(libs.biometric)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.androidx.compiler)

    // Debug
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.tooling.preview)
    // createComposeRule 在 Robolectric 单测里需要一个 ComponentActivity —— 由 ui-test-manifest 提供
    debugImplementation(libs.compose.ui.test.manifest)

    // Unit tests
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.room.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.monitor)
    // Compose 测量测试：详情页规格是"逐项像素"的，需要能真的量出来（首个用例：英雄区 110dp）
    testImplementation(libs.compose.ui.test.junit4)

    // Android instrumentation tests
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.benchmark.macro.junit4)
    androidTestImplementation(libs.androidx.test.core)
}
