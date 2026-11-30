package com.kintmin.jellytube.benchmark

import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 담을 곡을 고르는 화면을 미는 동안의 프레임.
 *
 * 상세 화면과 **같은 곡을 같은 거리로** 민다. 두 목록의 다른 점은 이쪽 행이 끌어 옮기기를 달고
 * 있지 않다는 것이라, 두 측정의 차이가 그 비용이다.
 */
@RunWith(AndroidJUnit4::class)
class PlaylistAddBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollAddCandidates() = rule.measureListScroll(seedBenchmarkData().playlistAdd)
}
