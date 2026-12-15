import com.kintmin.buildSrc.AppConfiguration
import com.kintmin.buildSrc.BenchmarkSeedContract
import com.kintmin.buildSrc.verifyFrameTiming
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.androidx.baselineprofile)
}

val benchmarkNamespace = "com.kintmin.jellytube.benchmark"

android {
    namespace = benchmarkNamespace
    compileSdk = AppConfiguration.COMPILE_SDK

    defaultConfig {
        minSdk = AppConfiguration.MIN_SDK
        targetSdk = AppConfiguration.TARGET_SDK
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField(
            "String",
            "TARGET_PACKAGE",
            "\"${AppConfiguration.APPLICATION_ID}${AppConfiguration.PERF_APPLICATION_ID_SUFFIX}\"",
        )
        // 시드 입구의 계약. 구현은 :android:app 의 benchmarkRelease 소스셋에 있다.
        buildConfigField("String", "SEED_ACTIVITY", "\"${BenchmarkSeedContract.ACTIVITY}\"")
        buildConfigField("String", "SEED_EXTRA_TRACK_COUNT", "\"${BenchmarkSeedContract.EXTRA_TRACK_COUNT}\"")
        buildConfigField("String", "SEED_STATUS_DONE", "\"${BenchmarkSeedContract.STATUS_DONE}\"")
        buildConfigField("String", "SEED_TRACK_TITLE_PREFIX", "\"${BenchmarkSeedContract.TRACK_TITLE_PREFIX}\"")

        // 화면 하나만 재는 길. 측정은 화면마다 몇 분이 걸려 전부 돌릴 일이 거의 없다.
        // 예: -Pbenchmark=PlaylistScroll
        (findProperty("benchmark") as String?)?.let {
            testInstrumentationRunnerArguments["class"] = "$benchmarkNamespace.${it}Benchmark"
        }
    }

    targetProjectPath = ":android:app"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}

/*
 * 측정은 실기기가 필요해 사람이 돌리지만, 판정은 여기서 한다 — 숫자를 눈으로 비교하면 아무도
 * 비교하지 않게 된다. 기준값과 판정은 `buildSrc` 의 `FrameTimingVerification` 이 갖는다.
 */
val verifyFrameTiming = tasks.register("verifyFrameTiming") {
    group = "verification"
    description = "매크로벤치마크가 남긴 프레임 초과량이 기준선 안인지 본다."
    val resultRoot = layout.buildDirectory.dir("outputs/connected_android_test_additional_output")
    val reportFile = layout.buildDirectory.file("reports/frame-timing/verdict.txt")
    // 같은 결과를 다시 판정해도 통과를 재사용하지 않는다. 판정이 기준선 변경으로 뒤집힐 수 있다.
    outputs.upToDateWhen { false }
    // 설정 때 꺼내 둔다. doLast 안에서 부르면 task 를 캡처해 configuration cache 가 버려진다.
    val taskLogger = logger
    doLast {
        val resultFiles = resultRoot.get().asFile
            .walkTopDown()
            .filter { it.name.endsWith("-benchmarkData.json") }
            .toList()
        check(resultFiles.isNotEmpty()) {
            "벤치마크 결과 파일이 없다. connectedBenchmarkReleaseAndroidTest 를 먼저 돌린다."
        }
        val verdict = verifyFrameTiming(resultFiles, reportFile.get().asFile)
        taskLogger.lifecycle(verdict.lines.joinToString("\n"))
        if (verdict.failures.isNotEmpty()) {
            error(verdict.failures.joinToString("\n", prefix = "프레임 기준선을 넘었다:\n") { it.message })
        }
    }
}

// 측정이 실패해도 판정은 돈다 — 통과한 테스트의 수치는 그대로 볼 값이 있다.
tasks.matching { it.name == "connectedBenchmarkReleaseAndroidTest" }
    .configureEach { finalizedBy(verifyFrameTiming) }
