import com.kintmin.buildSrc.AppConfiguration
import com.kintmin.buildSrc.BenchmarkSeedContract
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
 * 비교하지 않게 된다.
 *
 * 기준은 **지난번 대비**다. 절대 기준(16ms·700ms)으로 가리려면 그 기기의 주사율이 필요한데
 * 결과 파일에 없다. 지금이 그 절대 기준에서 어디인지는 `docs/DECISIONS.md` 가 갖는다.
 */

/** 반복마다 구한 최대 초과량의 **중앙값**. 한 번만 튀는 값(워밍업·GC)은 중앙값이 흡수한다. */
val OVERRUN_MEDIAN_LIMIT_MS = 12.0

/**
 * 측정마다 하는 일이 달라 한 잣대로 묶이지 않는다. 미는 것은 같은 행을 이어 그리지만, 곡을
 * 넘기는 것은 한 번에 그림과 배경색을 통째로 바꾼다 — 그 전환 한 번이 미는 한 프레임보다 비싼
 * 것은 정상이다. 대신 **연속 4프레임이면 눈에 띄므로**(`docs/DECISIONS.md`) 거기를 상한으로 잡는다.
 */
val OVERRUN_MEDIAN_LIMIT_OVERRIDES = mapOf("skipTracksWhilePlaying" to 66.0)

/** 어느 반복도 넘으면 안 되는 값. 중앙값이 못 잡는 단발 스파이크를 여기서 막는다. */
val OVERRUN_SPIKE_LIMIT_MS = 50.0
val OVERRUN_SPIKE_LIMIT_OVERRIDES = mapOf("skipTracksWhilePlaying" to 150.0)

/**
 * 반복마다 그려야 하는 최소 프레임 수. 미는 제스처가 먹히지 않으면(목록이 비거나 키보드가 덮거나)
 * **아주 적은 프레임이 아주 좋은 수치로** 나와 조용히 통과한다. 그 측정은 결과가 아니라 사고다.
 */
val MIN_FRAME_COUNT = 100.0

/**
 * 화면을 열어 내용이 다 보이기까지의 상한. 공식 기준으로 **한 프레임이 700ms 를 넘으면 멈춤**이고
 * (`docs/DECISIONS.md`), 여는 데 그만큼 걸리면 사용자는 앱이 멈춘 것으로 본다.
 */
val FULL_DISPLAY_LIMIT_MS = 700.0

val verifyFrameTiming = tasks.register("verifyFrameTiming") {
    group = "verification"
    description = "매크로벤치마크가 남긴 프레임 초과량이 기준선 안인지 본다."
    val resultRoot = layout.buildDirectory.dir("outputs/connected_android_test_additional_output")
    val reportFile = layout.buildDirectory.file("reports/frame-timing/verdict.txt")
    // 같은 결과를 다시 판정해도 통과를 재사용하지 않는다. 판정이 기준선 변경으로 뒤집힐 수 있다.
    outputs.upToDateWhen { false }
    doLast {
        val resultFiles = resultRoot.get().asFile
            .walkTopDown()
            .filter { it.name.endsWith("-benchmarkData.json") }
            .toList()
        check(resultFiles.isNotEmpty()) {
            "벤치마크 결과 파일이 없다. connectedBenchmarkReleaseAndroidTest 를 먼저 돌린다."
        }
        verifyFrameTiming(resultFiles, reportFile.get().asFile)
    }
}

// 측정이 실패해도 판정은 돈다 — 통과한 테스트의 수치는 그대로 볼 값이 있다.
tasks.matching { it.name == "connectedBenchmarkReleaseAndroidTest" }
    .configureEach { finalizedBy(verifyFrameTiming) }

// JsonSlurper 는 Map/List 로만 돌려줘 결과 구조를 타입으로 받을 수 없다.
@Suppress("UNCHECKED_CAST")
fun verifyFrameTiming(resultFiles: List<File>, report: File) {
    val lines = mutableListOf<String>()
    val failures = mutableListOf<String>()

    resultFiles.forEach { file ->
        val root = groovy.json.JsonSlurper().parse(file) as Map<String, Any>
        val benchmarks = root["benchmarks"] as? List<Map<String, Any>> ?: emptyList()
        benchmarks.forEach { benchmark ->
            val name = benchmark["name"] as? String ?: return@forEach
            val metrics = benchmark["metrics"] as? Map<String, Any>

            // 화면을 여는 측정. 스크롤을 재지 않으므로 프레임 기준은 적용하지 않는다.
            val fullDisplay = (metrics?.get("timeToFullDisplayMs") as? Map<String, Any>)
                ?.get("median") as? Number
            if (fullDisplay != null) {
                lines += "%s: 열어서 다 보이기까지 %.0fms".format(name, fullDisplay.toDouble())
                if (fullDisplay.toDouble() > FULL_DISPLAY_LIMIT_MS) {
                    failures += "%s: 다 보이기까지 %.0fms 로 기준 %.0fms 를 넘었다"
                        .format(name, fullDisplay.toDouble(), FULL_DISPLAY_LIMIT_MS)
                }
            }

            // 미는 측정.
            val runs = ((benchmark["sampledMetrics"] as? Map<String, Any>)
                ?.get("frameOverrunMs") as? Map<String, Any>)
                ?.get("runs") as? List<List<Number>>
            if (runs.isNullOrEmpty()) return@forEach

            val maxPerRun = runs.mapNotNull { run -> run.maxOfOrNull { it.toDouble() } }
            val median = maxPerRun.sorted()[maxPerRun.size / 2]
            val spike = maxPerRun.max()
            val frameMedian = (metrics?.get("frameCount") as? Map<String, Any>)
                ?.get("median") as? Number

            lines += "%s: 반복 %d회, 프레임 %s개, 최대 초과량 중앙값 %.1fms, 최고 %.1fms"
                .format(name, maxPerRun.size, frameMedian?.toInt()?.toString() ?: "?", median, spike)
            if (frameMedian != null && frameMedian.toDouble() < MIN_FRAME_COUNT) {
                failures += "%s: 반복마다 %d 프레임만 그렸다. 미는 제스처가 먹히지 않은 측정이다"
                    .format(name, frameMedian.toInt())
            }
            val medianLimit = OVERRUN_MEDIAN_LIMIT_OVERRIDES[name] ?: OVERRUN_MEDIAN_LIMIT_MS
            if (median > medianLimit) {
                failures += "%s: 최대 초과량 중앙값이 %.1fms 로 기준 %.1fms 를 넘었다"
                    .format(name, median, medianLimit)
            }
            val spikeLimit = OVERRUN_SPIKE_LIMIT_OVERRIDES[name] ?: OVERRUN_SPIKE_LIMIT_MS
            if (spike > spikeLimit) {
                failures += "%s: 한 반복이 %.1fms 까지 튀어 기준 %.1fms 를 넘었다"
                    .format(name, spike, spikeLimit)
            }
        }
    }

    if (lines.isEmpty()) lines += "판정할 측정이 없다."

    report.parentFile.mkdirs()
    report.writeText((lines + failures).joinToString("\n", postfix = "\n"))
    logger.lifecycle(lines.joinToString("\n"))
    if (failures.isNotEmpty()) error(failures.joinToString("\n", prefix = "프레임 기준선을 넘었다:\n"))
}
