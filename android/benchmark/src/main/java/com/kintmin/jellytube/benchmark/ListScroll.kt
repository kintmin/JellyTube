package com.kintmin.jellytube.benchmark

import android.content.Intent
import android.net.Uri
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

/** 목록 끝에 닿으면 멈춘 프레임이 섞여 측정이 흐려진다. 시드한 곡 수면 여유가 넉넉하다. */
private const val SCROLL_SCREEN_COUNT = 5
private const val GESTURE_MARGIN_DIVISOR = 5
private const val LIST_TIMEOUT_MS = 60 * 1000L

/**
 * 곡 목록 화면 하나를 밀면서 프레임 초과량을 잰다.
 *
 * **화면끼리 비교하려고 한 자리에 둔다.** 미는 거리도 반복도 같아야 두 화면의 차이가 화면 때문이
 * 된다. fling 은 거리가 들쭉날쭉해 한 화면씩 민다.
 *
 * [prepare] 는 목록이 뜬 뒤 되감기 전에 돈다. 같은 화면을 다른 상태로 재는 자리다.
 */
fun MacrobenchmarkRule.measureListScroll(
    deepLink: String,
    prepare: MacrobenchmarkScope.() -> Unit = {},
) = measureRepeated(
    packageName = BuildConfig.TARGET_PACKAGE,
    metrics = listOf(FrameTimingMetric()),
    compilationMode = CompilationMode.Partial(),
    startupMode = StartupMode.WARM,
    iterations = 10,
    setupBlock = {
        grantRuntimePermissions()
        // 패키지를 묶지 않으면 https 주소를 브라우저가 가로챈다.
        startActivityAndWait(
            Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).setPackage(BuildConfig.TARGET_PACKAGE)
        )
        // startActivityAndWait 는 첫 프레임까지만 기다린다. 목록은 그 뒤 DB 에서 오고 곡이 많을수록
        // 늦어, 기다리지 않으면 빈 화면을 밀어 그려진 프레임이 하나도 없다.
        check(
            device.wait(
                Until.hasObject(By.textStartsWith(BuildConfig.SEED_TRACK_TITLE_PREFIX)),
                LIST_TIMEOUT_MS,
            )
        ) { "목록이 ${LIST_TIMEOUT_MS}ms 안에 그려지지 않았다" }
        prepare()
        // Activity 만 끝나고 프로세스는 살아 있어 목록 위치가 복원된다. 되감지 않으면 반복마다 더
        // 아래에서 시작해, 짧은 목록은 끝에 닿아 한 프레임도 그리지 않는다.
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
