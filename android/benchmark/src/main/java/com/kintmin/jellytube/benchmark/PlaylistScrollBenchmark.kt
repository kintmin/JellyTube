package com.kintmin.jellytube.benchmark

import android.content.Intent
import android.net.Uri
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 곡이 많은 플레이리스트를 미는 동안의 프레임을 잰다. 같은 거리를 밀어야 측정끼리 비교되므로
 * fling 이 아니라 한 화면씩이다.
 *
 * **곡 수는 대조군을 두지 않는다.** 100곡과 1000곡이 썸네일이 있을 때도 없을 때도 0.5ms 안쪽으로
 * 같게 나왔다 — 목록 길이는 스크롤 프레임을 바꾸지 않는다. 대조군을 들고 있으면 측정 시간만
 * 두 배가 된다.
 */
@RunWith(AndroidJUnit4::class)
class PlaylistScrollBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollLongPlaylist() {
        val deepLink = seedPlaylist(TRACK_COUNT)
        rule.measureRepeated(
            packageName = BuildConfig.TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            startupMode = StartupMode.WARM,
            iterations = 10,
            setupBlock = {
                grantRuntimePermissions()
                // 패키지를 묶지 않으면 https 주소를 브라우저가 가로챈다.
                startActivityAndWait(
                    Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
                        .setPackage(BuildConfig.TARGET_PACKAGE)
                )
                // startActivityAndWait 는 첫 프레임까지만 기다린다. 목록은 그 뒤 DB 에서 오고 곡이
                // 많을수록 늦어, 기다리지 않으면 빈 화면을 밀어 그려진 프레임이 하나도 없다.
                check(
                    device.wait(
                        Until.hasObject(By.textStartsWith(BuildConfig.SEED_TRACK_TITLE_PREFIX)),
                        LIST_TIMEOUT_MS,
                    )
                ) { "목록이 ${LIST_TIMEOUT_MS}ms 안에 그려지지 않았다" }
                // Activity 만 끝나고 프로세스는 살아 있어 LazyListState 가 복원된다. 되감지 않으면
                // 반복마다 더 아래에서 시작해, 짧은 목록은 끝에 닿아 한 프레임도 그리지 않는다.
                device.findObject(By.scrollable(true))?.let { list ->
                    repeat(SCROLL_SCREEN_COUNT) { list.scroll(Direction.UP, 1f) }
                }
            },
        ) {
            val list = device.findObject(By.scrollable(true))
            // 손가락이 화면 가장자리에서 시작하면 시스템 제스처가 먼저 먹는다.
            list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
            repeat(SCROLL_SCREEN_COUNT) {
                list.scroll(Direction.DOWN, 1f)
                device.waitForIdle()
            }
        }
    }

    /**
     * 시드한 플레이리스트의 딥링크를 돌려준다. 측정 빌드는 실행마다 새로 깔려 DB 가 비어 있어
     * 측정 전에 채워야 한다.
     */
    private fun seedPlaylist(trackCount: Int): String {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        // 화면이 꺼져 있으면 시드 Activity 가 떠도 완료 텍스트를 읽을 수 없다. 측정 전이라 규칙이
        // 아직 화면을 깨우지 않는다.
        device.wakeUp()
        device.pressMenu()
        // -S 가 없으면 이미 떠 있는 인스턴스에 intent 만 전달되고, onCreate 가 다시 돌지 않아
        // 곡 수가 조용히 무시된다.
        device.executeShellCommand(
            "am start -S -n ${BuildConfig.TARGET_PACKAGE}/${BuildConfig.SEED_ACTIVITY}" +
                " --ei ${BuildConfig.SEED_EXTRA_TRACK_COUNT} $trackCount"
        )
        val status = device.wait(
            Until.findObject(By.textStartsWith(BuildConfig.SEED_STATUS_DONE)),
            SEED_TIMEOUT_MS,
        ) ?: error("$trackCount 곡 시드가 ${SEED_TIMEOUT_MS}ms 안에 끝나지 않았다")
        return status.text.substringAfter("${BuildConfig.SEED_STATUS_DONE} ")
    }

    private companion object {
        const val TRACK_COUNT = 1000
        const val SEED_TIMEOUT_MS = 10 * 60 * 1000L
        const val LIST_TIMEOUT_MS = 60 * 1000L
        /** 목록 끝에 닿으면 멈춘 프레임이 섞여 측정이 흐려진다. 이 곡 수면 여유가 넉넉하다. */
        const val SCROLL_SCREEN_COUNT = 5
        const val GESTURE_MARGIN_DIVISOR = 5
    }
}
