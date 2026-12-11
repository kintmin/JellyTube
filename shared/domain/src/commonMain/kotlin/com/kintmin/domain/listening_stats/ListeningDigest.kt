package com.kintmin.domain.listening_stats

import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.listening_stats.model.DayPart
import com.kintmin.domain.listening_stats.model.ListenRecord
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** 들은 기록을 화면이 보여 줄 모양으로 묶는다. 기록은 UTC 로 적혀 있고, 묶는 것은 보는 사람의 시간대로 한다. */
object ListeningDigest {

    /** "최근" 과 "한동안" 을 가르는 길이. */
    const val RECENT_DAYS = 30

    /** 인기곡으로 보는 곡 수. */
    const val TOP_AUDIO_MEDIA_LIMIT = 50

    /** 오늘을 포함해 [RECENT_DAYS] 일의 시작. */
    fun recentStartMillis(today: LocalDate, timeZone: TimeZone): Long =
        today.minus(RECENT_DAYS - 1, DateTimeUnit.DAY).startOfDayMillis(timeZone)

    fun dayEndMillis(today: LocalDate, timeZone: TimeZone): Long =
        LocalDate.fromEpochDays(today.toEpochDays() + 1).startOfDayMillis(timeZone)

    fun yearStartMillis(year: Int, timeZone: TimeZone): Long = LocalDate(year, 1, 1).startOfDayMillis(timeZone)

    /** 시간대마다 가장 오래 들은 플레이리스트와 그 시간. 기록은 듣기 시작한 시각의 시간대에 넣는다. */
    fun favoritePlaylistByDayPart(records: List<ListenRecord>, timeZone: TimeZone): Map<DayPart, Pair<Int, Duration>> =
        records
            .filter { it.playlistId != null }
            .groupBy { DayPart.of(it.localDateTime(timeZone).hour) }
            .mapValues { (_, inPart) ->
                inPart.groupBy { it.playlistId!! }
                    .mapValues { (_, ofPlaylist) -> ofPlaylist.sumOf { it.listenedMillis } }
                    // 같으면 id 가 작은 쪽 — 볼 때마다 바뀌지 않게 한다.
                    .entries.sortedWith(compareByDescending<Map.Entry<Int, Long>> { it.value }.thenBy { it.key })
                    .first()
                    .let { it.key to it.value.milliseconds }
            }

    /** 1월부터 12월까지 달마다 들은 시간. */
    fun listenedByMonth(records: List<ListenRecord>, timeZone: TimeZone): List<Duration> {
        val millisByMonth = LongArray(12)
        records.forEach { millisByMonth[it.localDateTime(timeZone).month.number - 1] += it.listenedMillis }
        return millisByMonth.map { it.milliseconds }
    }

    private fun ListenRecord.localDateTime(timeZone: TimeZone) =
        Instant.fromEpochMilliseconds(startedAtMillis).toLocalDateTime(timeZone)
}
