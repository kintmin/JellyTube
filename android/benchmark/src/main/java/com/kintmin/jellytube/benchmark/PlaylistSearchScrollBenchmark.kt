package com.kintmin.jellytube.benchmark

import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val SEARCH_FIELD_DESC = "음원 검색"
private const val SEARCH_FIELD_CLASS = "android.widget.EditText"
private const val UI_TIMEOUT_MS = 10 * 1000L

/**
 * 같은 플레이리스트를 **끌어 옮기기 장치 없이** 미는 동안의 프레임.
 *
 * 상세 화면은 검색 중에 행을 끌어 옮길 수 없어 그 장치를 달지 않는다. 화면도 곡도 행 높이도
 * 행 내용도 그대로라, 평소 스크롤([PlaylistScrollBenchmark])과의 차이가 그 장치의 비용이다.
 *
 * 검색어로 시드한 곡의 제목 접두어를 넣어 **모든 곡이 걸리게** 한다. 목록이 짧아지면 미는 거리가
 * 달라져 비교가 깨진다.
 */
@RunWith(AndroidJUnit4::class)
class PlaylistSearchScrollBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollWhileSearching() = rule.measureListScroll(seedBenchmarkData().playlistDetail) {
        device.findObject(By.desc(SEARCH_FIELD_DESC)).click()
        val field = device.wait(Until.findObject(By.clazz(SEARCH_FIELD_CLASS)), UI_TIMEOUT_MS)
            ?: error("검색 입력칸이 ${UI_TIMEOUT_MS}ms 안에 열리지 않았다")
        field.text = BuildConfig.SEED_TRACK_TITLE_PREFIX
        // 키보드가 목록의 절반을 덮으면 미는 제스처를 키보드가 먹어 한 줄도 움직이지 않는다.
        // 뒤로 가기는 키보드만 닫고 검색어는 남긴다.
        device.pressBack()
        // 검색 입력칸에도 같은 접두어가 들어가 있어, 행이 그려졌는지는 **개수**로 본다.
        check(
            device.wait(Until.hasObject(By.textStartsWith(BuildConfig.SEED_TRACK_TITLE_PREFIX)), UI_TIMEOUT_MS) &&
                device.findObjects(By.textStartsWith(BuildConfig.SEED_TRACK_TITLE_PREFIX)).size > 1
        ) { "검색 결과가 ${UI_TIMEOUT_MS}ms 안에 그려지지 않았다" }
    }
}
