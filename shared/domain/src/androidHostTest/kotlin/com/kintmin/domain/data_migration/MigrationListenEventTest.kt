package com.kintmin.domain.data_migration

import com.kintmin.domain.data_migration.model.MigrationAudioMedia
import com.kintmin.domain.data_migration.model.MigrationListenEvent
import com.kintmin.domain.data_migration.model.MigrationPlaylist
import com.kintmin.domain.data_migration.model.MigrationRef
import com.kintmin.domain.data_migration.model.MigrationScope
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationTrack
import com.kintmin.domain.listening_stats.model.ListenStartReason
import com.kintmin.domain.playlist.model.PlaylistType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationListenEventTest {

    // 보내는 기기: 전체 11 · 미분류 12 · 즐겨찾기 13 · 운동 14 · 비밀 전체 15 · 비밀 16
    // 곡 101 은 운동에, 102 는 미분류에, 103 은 비밀에 있다.
    private val source = MigrationSnapshot(
        audioMedias = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b"), audio(103, "https://youtu.be/c")),
        playlists = listOf(
            playlist(11, PlaylistType.TOTAL),
            playlist(12, PlaylistType.UNCATEGORIZED),
            playlist(13, PlaylistType.FAVORITE),
            playlist(14, PlaylistType.USER, "운동"),
            playlist(15, PlaylistType.SECRET_TOTAL),
            playlist(16, PlaylistType.SECRET, "나만"),
        ),
        tracks = listOf(
            MigrationTrack(11, 101, 1, createdTimeMillis = 1_000), MigrationTrack(11, 102, 2, createdTimeMillis = 2_000),
            MigrationTrack(12, 102, 1, createdTimeMillis = 2_000),
            MigrationTrack(14, 101, 1, createdTimeMillis = 5_000),
            MigrationTrack(15, 103, 1), MigrationTrack(16, 103, 1),
        ),
        editProjects = emptyList(),
        steps = emptyList(),
        listenEvents = listOf(
            event(startedAt = 10, audioMediaId = 101, playlistId = 14),
            event(startedAt = 20, audioMediaId = 102, playlistId = 11),
            event(startedAt = 30, audioMediaId = 103, playlistId = 16, isSecret = true),
            event(startedAt = 40, audioMediaId = null, playlistId = null),
            event(startedAt = 50, audioMediaId = null, playlistId = null, isSecret = true),
        ),
    )

    // 받는 기기: 전체 1 · 미분류 2 · 즐겨찾기 3 · 비밀 전체 4. 곡 b 는 이미 7 번으로 있다.
    private val target = MigrationSnapshot(
        audioMedias = listOf(audio(7, "https://youtu.be/b")),
        playlists = listOf(
            playlist(1, PlaylistType.TOTAL),
            playlist(2, PlaylistType.UNCATEGORIZED),
            playlist(3, PlaylistType.FAVORITE),
            playlist(4, PlaylistType.SECRET_TOTAL),
        ),
        tracks = listOf(MigrationTrack(1, 7, 1), MigrationTrack(2, 7, 1)),
        editProjects = emptyList(),
        steps = emptyList(),
    )

    @Test
    fun `들은 기록은 기기를 옮길 때만 따라간다`() {
        assertEquals(
            source.listenEvents,
            MigrationScopes.narrow(source, MigrationScope.Everything(includesSecret = true)).listenEvents,
        )
        assertTrue(MigrationScopes.narrow(source, MigrationScope.Playlists(setOf(14))).listenEvents.isEmpty())
        assertTrue(MigrationScopes.narrow(source, MigrationScope.AudioMedias(setOf(101))).listenEvents.isEmpty())
    }

    @Test
    fun `비밀을 빼고 옮기면 비밀 기록은 곡이 지워진 것까지 빠진다`() {
        val narrowed = MigrationScopes.narrow(source, MigrationScope.Everything(includesSecret = false))

        assertEquals(listOf(10L, 20L, 40L), narrowed.listenEvents.map { it.startedAtMillis })
    }

    @Test
    fun `들은 기록의 곡과 플레이리스트는 받는 기기의 자리로 바뀐다`() {
        val plan = MigrationPlanner.plan(source, target)
        val events = plan.listenEvents.associateBy { it.startedAtMillis }

        // 새로 들어오는 곡과 새로 만드는 플레이리스트
        assertEquals(MigrationRef.Incoming(101), events.getValue(10).audioMedia)
        assertEquals(MigrationRef.Incoming(14), events.getValue(10).playlist)
        // 이미 있는 곡과 시스템 플레이리스트
        assertEquals(MigrationRef.Existing(7), events.getValue(20).audioMedia)
        assertEquals(MigrationRef.Existing(1), events.getValue(20).playlist)
        // 지워져 비어 있던 칸은 비어 있는 채로, 비밀 여부는 실려 온 대로
        assertNull(events.getValue(40).audioMedia)
        assertFalse(events.getValue(40).isSecret)
        assertTrue(events.getValue(50).isSecret)
        assertEquals(5, plan.listenEvents.size)
    }

    @Test
    fun `들여오지 못한 곡의 기록은 곡 칸을 비워 남긴다`() {
        val withoutA = source.copy(audioMedias = source.audioMedias.filterNot { it.id == 101 })

        val event = MigrationPlanner.plan(withoutA, target).listenEvents.first { it.startedAtMillis == 10L }

        assertNull(event.audioMedia)
        assertEquals(60_000L, event.listenedMillis)
    }

    @Test
    fun `곡을 담은 시각이 계획에 실린다`() {
        val plan = MigrationPlanner.plan(source, target)

        val exercise = plan.trackAdditions.first { it.playlist == MigrationRef.Incoming(14) }
        assertEquals(mapOf<MigrationRef, Long>(MigrationRef.Incoming(101) to 5_000L), exercise.createdTimeMillisByAudioMedia)
        // 시각이 없는 옛 백업의 행은 싣지 않는다 — 받는 순간으로 적힌다.
        val secret = plan.trackAdditions.first { it.playlist == MigrationRef.Incoming(16) }
        assertTrue(secret.createdTimeMillisByAudioMedia.isEmpty())
    }

    @Test
    fun `시각을 그대로 둘지는 계획을 세울 때 정하고 기본은 그대로다`() {
        assertTrue(MigrationPlanner.plan(source, target).keepsOriginalTime)
        assertFalse(MigrationPlanner.plan(source, target, keepsOriginalTime = false).keepsOriginalTime)
    }

    private fun event(startedAt: Long, audioMediaId: Int?, playlistId: Int?, isSecret: Boolean = false) =
        MigrationListenEvent(startedAt, audioMediaId, playlistId, 60_000, ListenStartReason.USER_SELECTED, isSecret)

    private fun audio(id: Int, source: String) = MigrationAudioMedia(
        id = id, source = source, name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = 100,
        audioFileName = "$id.m4a", imageFileName = null, lyricFileName = null, tjKaraokeNumber = null,
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = id.toLong(),
    )

    private fun playlist(id: Int, type: PlaylistType, name: String = type.defaultName) =
        MigrationPlaylist(id, name, "", null, if (type.isSystem) 0 else 1, type, 0)
}
