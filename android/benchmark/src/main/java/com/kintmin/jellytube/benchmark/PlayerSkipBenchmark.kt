package com.kintmin.jellytube.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PLAY_ALL_TEXT = "모두 재생"
private const val NEXT_TRACK_DESC = "다음 음원"
private const val UI_TIMEOUT_MS = 20 * 1000L

/** 넘길 때마다 아트워크를 다시 풀고 거기서 배경색을 다시 뽑는다. 쉬지 않고 넘겨 그 비용을 겹친다. */
private const val SKIP_COUNT = 20

/**
 * 재생 중에 곡을 빠르게 넘기는 동안의 프레임.
 *
 * 다른 측정과 성격이 다른 자리다. 목록은 그리는 일만 하지만 여기서는 **미디어 서비스가 도는
 * 동안** 화면이 갱신되고, 곡마다 아트워크를 새로 풀고 거기서 배경색을 뽑는다. 시드가 곡마다
 * 색을 확실히 다르게 주는 것은 그 때문이다 — 색이 같으면 다시 뽑을 일이 없어진다.
 */
@RunWith(AndroidJUnit4::class)
class PlayerSkipBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun skipTracksWhilePlaying() {
        val seeded = seedBenchmarkData()
        rule.measureRepeated(
            packageName = BuildConfig.TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            startupMode = StartupMode.WARM,
            iterations = 10,
            // 화면을 여는 비용이 측정에 섞이면 넘기는 비용과 구분되지 않는다. 여는 일은 여기서 끝낸다.
            setupBlock = {
                grantRuntimePermissions()
                startActivityAndWait(deepLinkIntent(seeded.playlistDetail))
                check(
                    device.wait(
                        Until.hasObject(By.textStartsWith(BuildConfig.SEED_TRACK_TITLE_PREFIX)),
                        UI_TIMEOUT_MS,
                    )
                ) { "목록이 ${UI_TIMEOUT_MS}ms 안에 그려지지 않았다" }

                // 반복마다 다시 틀어 앞 반복이 넘겨 둔 자리가 아니라 첫 곡에서 시작한다.
                device.findObject(By.text(PLAY_ALL_TEXT)).click()
                startActivityAndWait(deepLinkIntent(seeded.player))
                check(device.wait(Until.hasObject(By.desc(NEXT_TRACK_DESC)), UI_TIMEOUT_MS)) {
                    "재생 화면이 ${UI_TIMEOUT_MS}ms 안에 열리지 않았다"
                }
            },
        ) {
            val next = device.findObject(By.desc(NEXT_TRACK_DESC))
            repeat(SKIP_COUNT) {
                next.click()
                device.waitForIdle()
            }
        }
    }
}
