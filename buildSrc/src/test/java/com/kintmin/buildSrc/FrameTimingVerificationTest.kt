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
        frameCount: Int = 300,
    ) = """
        {"benchmarks":[{
          "name":"$name",
          "metrics":{"frameCount":{"median":$frameCount}},
          "sampledMetrics":{"frameOverrunMs":{"runs":[${overruns.joinToString { "[$it]" }}]}}
        }]}
    """.trimIndent()

    @Test
    fun `기준선 안이면 통과한다`() {
        val verdict = verifyFrameTiming(resultFile(scrollJson(overruns = listOf(1.0, 2.0, 3.0))), report)

        assertEquals(emptyList(), verdict.failures)
    }

    @Test
    fun `최대 초과량 중앙값이 기준을 넘으면 막는다`() {
        val verdict = verifyFrameTiming(resultFile(scrollJson(overruns = listOf(13.0, 14.0, 15.0))), report)

        assertTrue(verdict.failures.any { "중앙값" in it })
    }

    @Test
    fun `곡을 넘기는 측정은 더 큰 기준으로 본다`() {
        val overruns = listOf(20.0, 20.0, 20.0)

        val skip = verifyFrameTiming(resultFile(scrollJson("skipTracksWhilePlaying", overruns)), report)
        val scroll = verifyFrameTiming(resultFile(scrollJson("scrollLongPlaylist", overruns)), report)

        assertEquals(emptyList(), skip.failures)
        assertTrue(scroll.failures.isNotEmpty())
    }

    @Test
    fun `한 반복만 튀어도 막는다`() {
        val verdict = verifyFrameTiming(resultFile(scrollJson(overruns = listOf(1.0, 2.0, 60.0))), report)

        assertTrue(verdict.failures.any { "튀어" in it })
    }

    @Test
    fun `프레임을 거의 그리지 않은 측정은 좋은 수치라도 막는다`() {
        val verdict = verifyFrameTiming(
            resultFile(scrollJson(overruns = listOf(0.1, 0.1, 0.1), frameCount = 20)),
            report,
        )

        assertTrue(verdict.failures.any { "프레임만 그렸다" in it })
    }

    @Test
    fun `화면 열기 측정은 다 보이기까지의 시간으로 본다`() {
        val json = """{"benchmarks":[{"name":"open","metrics":{"timeToFullDisplayMs":{"median":900}}}]}"""

        val verdict = verifyFrameTiming(resultFile(json), report)

        assertTrue(verdict.failures.any { "다 보이기까지" in it })
    }

    @Test
    fun `판정할 측정이 없으면 통과가 아니라 그렇게 적는다`() {
        val verdict = verifyFrameTiming(resultFile("""{"benchmarks":[]}"""), report)

        assertEquals(listOf("판정할 측정이 없다."), verdict.lines)
    }

    @Test
    fun `판정 결과를 파일로 남긴다`() {
        verifyFrameTiming(resultFile(scrollJson(overruns = listOf(1.0, 2.0, 3.0))), report)

        assertTrue(report.readText().contains("scrollLongPlaylist"))
    }
}
