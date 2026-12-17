package com.kintmin.ios

import kotlin.test.Test
import kotlin.test.assertEquals

class SwiftScheduleReasonTest {

    @Test
    fun 이전_곡_버튼만_구간_반복을_푼다() {
        assertEquals(
            setOf(SwiftScheduleReason.PREVIOUS),
            SwiftScheduleReason.entries.filter { it.clearsRepeatRange }.toSet(),
        )
    }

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
}
