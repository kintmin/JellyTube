package com.kintmin.buildSrc

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 입력은 benchmark 라이브러리가 만드는 JSON 이다 — 우리가 소유하지 않은 포맷이라, 구조가 바뀌면
 * 파싱이 빈 결과를 돌려주고 **판정이 조용히 통과한다.** 그 경계를 여기서 고정한다.
 */
class FrameTimingVerificationTest {

    private val dir: File = Files.createTempDirectory("frame-timing").toFile()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private val report = File(dir, "verdict.txt")

    private fun resultFile(json: String): List<File> =
        listOf(File(dir, "x-benchmarkData.json").apply { writeText(json) })

    /** 반복마다 최대 초과량이 [overruns] 인 미는 측정. */
    private fun scrollJson(
        name: String = "scrollLongPlaylist",
        overruns: List<Double>,
        frameCount: Int = MIN_FRAME_COUNT.toInt(),
    ) = """
        {"benchmarks":[{
          "name":"$name",
          "metrics":{"frameCount":{"median":$frameCount}},
          "sampledMetrics":{"frameOverrunMs":{"runs":[${overruns.joinToString { "[$it]" }}]}}
        }]}
    """.trimIndent()

    private fun kindsOf(json: String) = verifyFrameTiming(resultFile(json), report).failures.map { it.kind }

    @Test
    fun `기준선 안이면 통과한다`() {
        val verdict = verifyFrameTiming(resultFile(scrollJson(overruns = listOf(1.0, 2.0, 3.0))), report)

        assertEquals(emptyList(), verdict.failures)
    }

    @Test
    fun `최대 초과량 중앙값이 기준을 넘으면 막는다`() {
        val kinds = kindsOf(scrollJson(overruns = List(3) { OVERRUN_MEDIAN_LIMIT_MS + 1 }))

        assertTrue(FrameTimingFailure.Kind.OVERRUN_MEDIAN in kinds)
    }

    @Test
    fun `한 반복만 튀어도 막는다`() {
        val kinds = kindsOf(scrollJson(overruns = listOf(1.0, 2.0, OVERRUN_SPIKE_LIMIT_MS + 1)))

        assertEquals(listOf(FrameTimingFailure.Kind.OVERRUN_SPIKE), kinds)
    }

    @Test
    fun `프레임을 거의 그리지 않은 측정은 좋은 수치라도 막는다`() {
        val kinds = kindsOf(scrollJson(overruns = listOf(0.1, 0.1, 0.1), frameCount = MIN_FRAME_COUNT.toInt() - 1))

        assertEquals(listOf(FrameTimingFailure.Kind.TOO_FEW_FRAMES), kinds)
    }

    @Test
    fun `화면 열기 측정은 다 보이기까지의 시간으로 본다`() {
        val json = """{"benchmarks":[{"name":"open","metrics":{"timeToFullDisplayMs":{"median":${FULL_DISPLAY_LIMIT_MS + 1}}}}]}"""

        assertEquals(listOf(FrameTimingFailure.Kind.FULL_DISPLAY), kindsOf(json))
    }

    @Test
    fun `측정을 하나도 읽지 못하면 통과가 아니라 실패다`() {
        val json = """{"benchmarks":[{"name":"open","metrics":{"unknownMetric":{"median":1}}}]}"""

        assertEquals(listOf(FrameTimingFailure.Kind.NO_MEASUREMENT), kindsOf(json))
    }
}
