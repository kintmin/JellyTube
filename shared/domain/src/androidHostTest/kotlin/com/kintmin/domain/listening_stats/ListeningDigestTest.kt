package com.kintmin.domain.listening_stats

import com.kintmin.domain.listening_stats.model.DayPart
import com.kintmin.domain.listening_stats.model.ListenRecord
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class ListeningDigestTest {

    private val seoul = TimeZone.of("Asia/Seoul")
    private val newYork = TimeZone.of("America/New_York")

    private fun record(local: String, zone: TimeZone, playlistId: Int?, minutes: Int) = ListenRecord(
        startedAtMillis = LocalDateTime.parse(local).toInstant(zone).toEpochMilliseconds(),
        playlistId = playlistId,
        listenedMillis = minutes * 60_000L,
    )

    @Test
    fun `시간대의 경계는 시작 시각을 포함한다`() {
        assertEquals(DayPart.DAWN, DayPart.of(0))
        assertEquals(DayPart.DAWN, DayPart.of(5))
        assertEquals(DayPart.MORNING, DayPart.of(6))
        assertEquals(DayPart.MORNING, DayPart.of(11))
        assertEquals(DayPart.AFTERNOON, DayPart.of(12))
        assertEquals(DayPart.AFTERNOON, DayPart.of(17))
        assertEquals(DayPart.EVENING, DayPart.of(18))
        assertEquals(DayPart.EVENING, DayPart.of(23))
    }

    @Test
    fun `시간대마다 가장 오래 들은 플레이리스트를 고른다 - 횟수가 아니라 시간이다`() {
        val records = listOf(
            record("2026-03-02T07:00", seoul, playlistId = 1, minutes = 10),
            record("2026-03-03T08:00", seoul, playlistId = 1, minutes = 10),
            record("2026-03-04T09:00", seoul, playlistId = 2, minutes = 30),
            record("2026-03-04T19:00", seoul, playlistId = 1, minutes = 5),
        )

        val favorite = ListeningDigest.favoritePlaylistByDayPart(records, seoul)

        assertEquals(2 to 30.minutes, favorite[DayPart.MORNING])
        assertEquals(1 to 5.minutes, favorite[DayPart.EVENING])
        assertTrue(DayPart.DAWN !in favorite)
        assertTrue(DayPart.AFTERNOON !in favorite)
    }

    @Test
    fun `플레이리스트가 지워진 기록은 시간대 취향에 넣지 않는다`() {
        val records = listOf(record("2026-03-02T07:00", seoul, playlistId = null, minutes = 300))

        assertTrue(ListeningDigest.favoritePlaylistByDayPart(records, seoul).isEmpty())
    }

    @Test
    fun `같은 기록도 보는 곳의 시간대에 따라 다른 시간대에 든다`() {
        // 서울의 아침 8시는 뉴욕의 전날 저녁이다.
        val records = listOf(record("2026-03-02T08:00", seoul, playlistId = 1, minutes = 10))

        assertEquals(setOf(DayPart.MORNING), ListeningDigest.favoritePlaylistByDayPart(records, seoul).keys)
        assertEquals(setOf(DayPart.EVENING), ListeningDigest.favoritePlaylistByDayPart(records, newYork).keys)
    }

    @Test
    fun `서머타임으로 시계가 건너뛴 날에도 그날의 현지 시각으로 묶는다`() {
        // 뉴욕은 2026-03-08 02:00 에 03:00 으로 건너뛴다. 그 뒤의 05:30 은 새벽, 06:30 은 아침이다.
        val records = listOf(
            record("2026-03-08T05:30", newYork, playlistId = 1, minutes = 10),
            record("2026-03-08T06:30", newYork, playlistId = 2, minutes = 10),
        )

        val favorite = ListeningDigest.favoritePlaylistByDayPart(records, newYork)

        assertEquals(1, favorite.getValue(DayPart.DAWN).first)
        assertEquals(2, favorite.getValue(DayPart.MORNING).first)
    }

    @Test
    fun `들은 시간이 같으면 볼 때마다 같은 플레이리스트가 나온다`() {
        val records = listOf(
            record("2026-03-02T07:00", seoul, playlistId = 9, minutes = 10),
            record("2026-03-02T08:00", seoul, playlistId = 3, minutes = 10),
        )

        assertEquals(3, ListeningDigest.favoritePlaylistByDayPart(records, seoul).getValue(DayPart.MORNING).first)
        assertEquals(3, ListeningDigest.favoritePlaylistByDayPart(records.reversed(), seoul).getValue(DayPart.MORNING).first)
    }

    @Test
    fun `달마다 들은 시간은 현지 달로 가른다`() {
        val records = listOf(
            record("2026-01-31T23:50", seoul, playlistId = 1, minutes = 60),
            record("2026-02-01T00:10", seoul, playlistId = null, minutes = 30),
            record("2026-12-31T23:00", seoul, playlistId = 1, minutes = 120),
        )

        val byMonth = ListeningDigest.listenedByMonth(records, seoul)

        assertEquals(12, byMonth.size)
        assertEquals(1.hours, byMonth[0])
        assertEquals(30.minutes, byMonth[1])
        assertEquals(2.hours, byMonth[11])
        assertEquals(3.hours + 30.minutes, byMonth.fold(0.minutes) { sum, it -> sum + it })
    }

    @Test
    fun `최근은 오늘을 포함한 30일이고 한 해는 현지 1월 1일 0시부터다`() {
        val today = LocalDate(2026, 3, 30)

        assertEquals(
            LocalDateTime.parse("2026-03-01T00:00").toInstant(seoul).toEpochMilliseconds(),
            ListeningDigest.recentStartMillis(today, seoul),
        )
        assertEquals(
            LocalDateTime.parse("2026-03-31T00:00").toInstant(seoul).toEpochMilliseconds(),
            ListeningDigest.dayEndMillis(today, seoul),
        )
        assertEquals(
            LocalDateTime.parse("2026-01-01T00:00").toInstant(seoul).toEpochMilliseconds(),
            ListeningDigest.yearStartMillis(2026, seoul),
        )
    }
}
