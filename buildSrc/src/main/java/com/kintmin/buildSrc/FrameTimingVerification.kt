package com.kintmin.buildSrc

import groovy.json.JsonSlurper
import java.io.File

/*
 * 기준은 **지난번 대비**다. 절대 기준(16ms·700ms)으로 가리려면 그 기기의 주사율이 필요한데
 * 결과 파일에 없다. 지금이 그 절대 기준에서 어디인지는 `docs/DECISIONS.md` 가 갖는다.
 *
 * 판정이 빌드 스크립트가 아니라 여기 있는 이유는 configuration cache 다 — 스크립트의 함수와
 * 최상위 값을 task action 이 참조하면 스크립트 객체를 직렬화할 수 없어 캐시가 버려진다.
 */

/** 반복마다 구한 최대 초과량의 **중앙값**. 한 번만 튀는 값(워밍업·GC)은 중앙값이 흡수한다. */
internal const val OVERRUN_MEDIAN_LIMIT_MS = 12.0

/**
 * 측정마다 하는 일이 달라 한 잣대로 묶이지 않는다. 미는 것은 같은 행을 이어 그리지만, 곡을
 * 넘기는 것은 한 번에 그림과 배경색을 통째로 바꾼다 — 그 전환 한 번이 미는 한 프레임보다 비싼
 * 것은 정상이다. 대신 **연속 4프레임이면 눈에 띄므로**(`docs/DECISIONS.md`) 거기를 상한으로 잡는다.
 */
private val OVERRUN_MEDIAN_LIMIT_OVERRIDES = mapOf("skipTracksWhilePlaying" to 66.0)

/** 어느 반복도 넘으면 안 되는 값. 중앙값이 못 잡는 단발 스파이크를 여기서 막는다. */
internal const val OVERRUN_SPIKE_LIMIT_MS = 50.0
private val OVERRUN_SPIKE_LIMIT_OVERRIDES = mapOf("skipTracksWhilePlaying" to 150.0)

/**
 * 반복마다 그려야 하는 최소 프레임 수. 미는 제스처가 먹히지 않으면(목록이 비거나 키보드가 덮거나)
 * **아주 적은 프레임이 아주 좋은 수치로** 나와 조용히 통과한다. 그 측정은 결과가 아니라 사고다.
 */
internal const val MIN_FRAME_COUNT = 100.0

/**
 * 화면을 열어 내용이 다 보이기까지의 상한. 공식 기준으로 **한 프레임이 700ms 를 넘으면 멈춤**이고
 * (`docs/DECISIONS.md`), 여는 데 그만큼 걸리면 사용자는 앱이 멈춘 것으로 본다.
 */
internal const val FULL_DISPLAY_LIMIT_MS = 700.0

/** [lines] 는 그대로 보여 줄 수치, [failures] 가 비어 있지 않으면 통과가 아니다. */
data class FrameTimingVerdict(val lines: List<String>, val failures: List<FrameTimingFailure>)

data class FrameTimingFailure(val kind: Kind, val message: String) {
    enum class Kind { NO_MEASUREMENT, FULL_DISPLAY, TOO_FEW_FRAMES, OVERRUN_MEDIAN, OVERRUN_SPIKE }
}

// JsonSlurper 는 Map/List 로만 돌려줘 결과 구조를 타입으로 받을 수 없다.
@Suppress("UNCHECKED_CAST")
fun verifyFrameTiming(resultFiles: List<File>, report: File): FrameTimingVerdict {
    val lines = mutableListOf<String>()
    val failures = mutableListOf<FrameTimingFailure>()

    resultFiles.forEach { file ->
        val root = JsonSlurper().parse(file) as Map<String, Any>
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
                    failures += FrameTimingFailure(
                        FrameTimingFailure.Kind.FULL_DISPLAY,
                        "%s: 다 보이기까지 %.0fms 로 기준 %.0fms 를 넘었다"
                            .format(name, fullDisplay.toDouble(), FULL_DISPLAY_LIMIT_MS),
                    )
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
                failures += FrameTimingFailure(
                    FrameTimingFailure.Kind.TOO_FEW_FRAMES,
                    "%s: 반복마다 %d 프레임만 그렸다. 미는 제스처가 먹히지 않은 측정이다"
                        .format(name, frameMedian.toInt()),
                )
            }
            val medianLimit = OVERRUN_MEDIAN_LIMIT_OVERRIDES[name] ?: OVERRUN_MEDIAN_LIMIT_MS
            if (median > medianLimit) {
                failures += FrameTimingFailure(
                    FrameTimingFailure.Kind.OVERRUN_MEDIAN,
                    "%s: 최대 초과량 중앙값이 %.1fms 로 기준 %.1fms 를 넘었다"
                        .format(name, median, medianLimit),
                )
            }
            val spikeLimit = OVERRUN_SPIKE_LIMIT_OVERRIDES[name] ?: OVERRUN_SPIKE_LIMIT_MS
            if (spike > spikeLimit) {
                failures += FrameTimingFailure(
                    FrameTimingFailure.Kind.OVERRUN_SPIKE,
                    "%s: 한 반복이 %.1fms 까지 튀어 기준 %.1fms 를 넘었다"
                        .format(name, spike, spikeLimit),
                )
            }
        }
    }

    if (lines.isEmpty()) {
        failures += FrameTimingFailure(
            FrameTimingFailure.Kind.NO_MEASUREMENT,
            "판정할 측정이 없다. 결과 파일의 구조가 바뀌었거나 측정이 돌지 않았다.",
        )
    }

    report.parentFile.mkdirs()
    report.writeText((lines + failures.map { it.message }).joinToString("\n", postfix = "\n"))
    return FrameTimingVerdict(lines, failures)
}
