package com.kintmin.jellytube.benchmark

import android.content.Intent
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until

/** 시드가 만든 화면들의 주소. 재는 화면마다 다른 것을 쓴다. */
data class SeededScreens(
    val playlistDetail: String,
    val playlistAdd: String,
    val player: String,
)

/** 패키지를 묶지 않으면 https 주소를 브라우저가 가로챈다. */
fun deepLinkIntent(url: String): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(BuildConfig.TARGET_PACKAGE)

/** 재는 화면이 달라도 부하는 같아야 비교가 된다. */
const val SEED_TRACK_COUNT = 1000

private const val SEED_TIMEOUT_MS = 10 * 60 * 1000L

/**
 * 측정 빌드는 실행마다 새로 깔려 DB 가 비어 있다. `measureRepeated` 의 setupBlock 은 반복마다
 * 돌아 거기 둘 수 없다 — 곡을 다시 넣는 시간이 측정 사이에 끼어든다.
 */
fun seedBenchmarkData(trackCount: Int = SEED_TRACK_COUNT): SeededScreens {
    val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    // 화면이 꺼져 있으면 시드 화면이 떠도 완료 텍스트를 읽을 수 없다. 측정 전이라 규칙이 아직
    // 화면을 깨우지 않는다.
    device.wakeUp()
    device.pressMenu()
    // -S 가 없으면 이미 떠 있는 인스턴스에 intent 만 전달되고, onCreate 가 다시 돌지 않아 곡 수가
    // 조용히 무시된다.
    device.executeShellCommand(
        "am start -S -n ${BuildConfig.TARGET_PACKAGE}/${BuildConfig.SEED_ACTIVITY}" +
            " --ei ${BuildConfig.SEED_EXTRA_TRACK_COUNT} $trackCount"
    )
    val status = device.wait(
        Until.findObject(By.textStartsWith(BuildConfig.SEED_STATUS_DONE)),
        SEED_TIMEOUT_MS,
    ) ?: error("$trackCount 곡 시드가 ${SEED_TIMEOUT_MS}ms 안에 끝나지 않았다")

    val urls = status.text.removePrefix("${BuildConfig.SEED_STATUS_DONE} ").split(" ")
    return SeededScreens(playlistDetail = urls[0], playlistAdd = urls[1], player = urls[2])
}
