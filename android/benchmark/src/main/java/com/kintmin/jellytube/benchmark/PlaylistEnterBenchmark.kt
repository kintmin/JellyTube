package com.kintmin.jellytube.benchmark

import android.content.Intent
import android.net.Uri
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

private const val LIST_TIMEOUT_MS = 60 * 1000L

/**
 * 플레이리스트를 **여는** 데 걸리는 시간. 목록을 통째로 만드는 자리라, 곡 수에 비례하는 비용이
 * 있다면 스크롤이 아니라 여기서 드러난다 — 그래서 곡 수로 대조군을 둔다.
 *
 * **이 측정이 재는 것은 첫 프레임까지다.** 목록은 그 뒤 DB 에서 오므로, 곡 수를 바꿔도 값이
 * 움직이지 않으면 그것은 "빠르다" 가 아니라 **이 지표로는 보이지 않는다**는 뜻이다. 목록이 찬
 * 시점까지 재려면 앱이 다 그렸다고 알려야 하는데(`ReportDrawnWhen`) 지금은 그 호출이 없다.
 *
 * 측정 구간에 목록 대기를 넣어 두는 것은 **반복마다 같은 자리에서 끝내기 위해서다** — 목록이
 * 반쯤 차 있는 채로 다음 반복이 시작되면 프로세스를 죽이는 시점이 매번 달라진다.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class PlaylistEnterBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    // 이름이 곡 수를 담는 이유는 둘이다. 결과 파일이 테스트 이름으로만 두 측정을 가르고, 실행
    // 순서도 이름이 정한다 — 시드는 모자란 만큼만 채워 줄이지는 못한다.
    @Test
    fun enterWith0100Tracks() = enterPlaylist(100)

    @Test
    fun enterWith1000Tracks() = enterPlaylist(SEED_TRACK_COUNT)

    private fun enterPlaylist(trackCount: Int) {
        val deepLink = seedBenchmarkData(trackCount).playlistDetail
        rule.measureRepeated(
            packageName = BuildConfig.TARGET_PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            startupMode = StartupMode.COLD,
            iterations = 10,
            setupBlock = { grantRuntimePermissions() },
        ) {
            // 패키지를 묶지 않으면 https 주소를 브라우저가 가로챈다.
            startActivityAndWait(
                Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
                    .setPackage(BuildConfig.TARGET_PACKAGE)
            )
            check(
                device.wait(
                    Until.hasObject(By.textStartsWith(BuildConfig.SEED_TRACK_TITLE_PREFIX)),
                    LIST_TIMEOUT_MS,
                )
            ) { "목록이 ${LIST_TIMEOUT_MS}ms 안에 그려지지 않았다" }
        }
    }
}
