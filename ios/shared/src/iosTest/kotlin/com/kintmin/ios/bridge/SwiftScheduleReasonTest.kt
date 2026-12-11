package com.kintmin.ios.bridge

import com.kintmin.domain.listening_stats.model.ListenStartReason
import kotlin.test.Test
import kotlin.test.assertEquals

class SwiftScheduleReasonTest {

    @Test
    fun 같은_곡이_다시_걸렸을_때_새로_듣기인_사유와_이어_듣기인_사유() {
        val restarts = SwiftScheduleReason.entries.filter { it.restartsIfSame }.toSet()

        assertEquals(
            setOf(
                SwiftScheduleReason.PLAYLIST_START,
                SwiftScheduleReason.USER_STARTED,
                SwiftScheduleReason.NEXT,
                SwiftScheduleReason.PREVIOUS,
                SwiftScheduleReason.REMOVED_CURRENT,
                SwiftScheduleReason.AUTO_ADVANCE,
            ),
            restarts,
        )
        // 탐색바·구간 반복(SEEK), 편집 결과로 바꿔 끼움, 출력 장치가 바뀌어 다시 건 것은 횟수를 늘리지 않는다.
        assertEquals(
            setOf(SwiftScheduleReason.SEEK, SwiftScheduleReason.REPLACED, SwiftScheduleReason.OUTPUT_CONFIG_CHANGED),
            SwiftScheduleReason.entries.toSet() - restarts,
        )
    }

    @Test
    fun 저절로_넘어간_것만_자동으로_적는다() {
        assertEquals(
            listOf(SwiftScheduleReason.AUTO_ADVANCE),
            SwiftScheduleReason.entries.filter { it.startReason == ListenStartReason.AUTO_ADVANCE },
        )
        assertEquals(
            SwiftScheduleReason.entries.size - 1,
            SwiftScheduleReason.entries.count { it.startReason == ListenStartReason.USER_SELECTED },
        )
    }
}
