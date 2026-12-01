package com.kintmin.jellytube.benchmark

import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 곡이 많은 플레이리스트 상세를 미는 동안의 프레임.
 *
 * **곡 수로 대조군을 두지 않는다.** 100곡과 1000곡이 썸네일이 있을 때도 없을 때도 0.5ms 안쪽으로
 * 같게 나왔다 — 목록 길이는 스크롤 프레임을 바꾸지 않는다. 들고 있으면 측정 시간만 두 배가 된다.
 */
@RunWith(AndroidJUnit4::class)
class PlaylistScrollBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollLongPlaylist() = rule.measureListScroll(seedBenchmarkData().playlistDetail)
}
