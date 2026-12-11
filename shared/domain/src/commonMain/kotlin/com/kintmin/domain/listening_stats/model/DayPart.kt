package com.kintmin.domain.listening_stats.model

/** 하루를 넷으로 나눈 시간대. [startHour] 부터 다음 시간대 전까지다. */
enum class DayPart(val startHour: Int) {
    DAWN(0),
    MORNING(6),
    AFTERNOON(12),
    EVENING(18);

    companion object {
        fun of(hour: Int): DayPart = entries.last { hour >= it.startHour }
    }
}
