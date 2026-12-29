package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationCustomPractice
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationKaraokePitch
import com.kintmin.domain.device_transfer.model.MigrationEarnedBadge
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPassedTraining
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.playlist.model.PlaylistType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationScopesTest {

    // 전체 1 · 미분류 2 · 즐겨찾기 3 · 내 플레이리스트 4 · 비밀 5 · 비밀 찜 6
    // 곡 101 은 내 플레이리스트에, 102 는 미분류에, 103 은 비밀에만 담겨 있다.
    private val snapshot = MigrationSnapshot(
        audioMedias = listOf(audio(101), audio(102), audio(103)),
        playlists = listOf(
            playlist(1, PlaylistType.TOTAL),
            playlist(2, PlaylistType.UNCATEGORIZED),
            playlist(3, PlaylistType.FAVORITE),
            playlist(4, PlaylistType.USER, name = "운동할 때"),
            playlist(5, PlaylistType.SECRET, name = "나만 듣는 곡"),
            playlist(6, PlaylistType.SECRET_FAVORITE),
        ),
        tracks = listOf(
            MigrationTrack(1, 101, 1), MigrationTrack(1, 102, 2),
            MigrationTrack(2, 102, 1),
            MigrationTrack(3, 101, 1),
            MigrationTrack(4, 101, 1),
            MigrationTrack(5, 103, 1),
            MigrationTrack(6, 103, 1),
        ),
        editProjects = listOf(MigrationEditProject(101, "{}"), MigrationEditProject(103, "{}")),
        steps = listOf(MigrationStep(1L, 10L)),
        karaokePitches = listOf(MigrationKaraokePitch(101, "a"), MigrationKaraokePitch(103, "c")),
        answeredQuestions = listOf(
            MigrationAnsweredQuestion(20, 10, "ARCADE_MIX", "CHORD_TRIAD", "MAJOR,MINOR", "MAJOR", "MINOR", 1_500),
        ),
        passedTrainings = listOf(MigrationPassedTraining(30, "LESSON", "CHORD_TRIAD", "")),
        earnedBadges = listOf(MigrationEarnedBadge("ARCADE_DEPTH", 10, 40)),
        customPractices = listOf(MigrationCustomPractice(50, "연습 1", "MAJOR_DEGREE", "0,4", null, null, 10)),
        melodyProjects = listOf(null, 101, 103).mapIndexed { index, audioMediaId ->
            MigrationMelodyProject("멜로디 $index", MelodyScore(), index.toLong(), index.toLong(), null, audioMediaId)
        },
    )

    @Test
    fun `비밀모드가 켜진 동기화는 스냅샷을 그대로 내보낸다`() {
        val narrowed = MigrationScopes.narrow(snapshot, MigrationScope.Everything(includesSecret = true))

        assertEquals(snapshot, narrowed)
    }

    @Test
    fun `비밀모드가 꺼진 동기화는 비밀 플레이리스트와 거기에만 담긴 곡을 뺀다`() {
        val narrowed = MigrationScopes.narrow(snapshot, MigrationScope.Everything(includesSecret = false))

        assertEquals(listOf(1, 2, 3, 4), narrowed.playlists.map { it.id })
        assertEquals(listOf(101, 102), narrowed.audioMedias.map { it.id })
        // 전체 목록에 남은 비밀 곡도 따라가지 않는다 — 받는 기기의 전체에 드러난다.
        assertTrue(narrowed.tracks.none { it.audioMediaId == 103 })
        assertEquals(listOf(101), narrowed.editProjects.map { it.audioMediaId })
        assertEquals(listOf(101), narrowed.karaokePitches.map { it.audioMediaId })
        assertEquals(snapshot.steps, narrowed.steps)
    }

    @Test
    fun `플레이리스트 공유는 고른 것과 그 안의 곡만 내보내고 걸음 기록은 두고 간다`() {
        val narrowed = MigrationScopes.narrow(snapshot, MigrationScope.Playlists(setOf(4)))

        assertEquals(listOf(4), narrowed.playlists.map { it.id })
        assertEquals(listOf(101), narrowed.audioMedias.map { it.id })
        assertEquals(listOf(MigrationTrack(4, 101, 1)), narrowed.tracks)
        assertEquals(emptyList<MigrationStep>(), narrowed.steps)
    }

    @Test
    fun `뮤직랩의 기록과 뱃지, 만든 연습은 비밀을 빼더라도 기기를 옮길 때만 따라간다`() {
        fun MigrationSnapshot.records() = listOf(answeredQuestions, passedTrainings, earnedBadges, customPractices)
        fun recordsIn(scope: MigrationScope) = MigrationScopes.narrow(snapshot, scope).records()
        val all = snapshot.records()
        val none = all.map { emptyList<Any>() }

        assertEquals(all, recordsIn(MigrationScope.Everything(includesSecret = true)))
        assertEquals(all, recordsIn(MigrationScope.Everything(includesSecret = false)))
        assertEquals(none, recordsIn(MigrationScope.Playlists(setOf(4))))
        assertEquals(none, recordsIn(MigrationScope.AudioMedias(setOf(101))))
    }

    @Test
    fun `멜로디 프로젝트는 기기를 옮길 때만 따라가고, 비밀을 빼면 비밀 곡의 프로젝트도 뺀다`() {
        fun projectsIn(scope: MigrationScope) = MigrationScopes.narrow(snapshot, scope).melodyProjects.map { it.audioMediaId }

        assertEquals(listOf(null, 101, 103), projectsIn(MigrationScope.Everything(includesSecret = true)))
        assertEquals(listOf(null, 101), projectsIn(MigrationScope.Everything(includesSecret = false)))
        assertEquals(emptyList<Int?>(), projectsIn(MigrationScope.Playlists(setOf(4))))
        assertEquals(emptyList<Int?>(), projectsIn(MigrationScope.AudioMedias(setOf(101))))
    }

    @Test
    fun `프로젝트 공유는 고른 프로젝트와 얹은 곡만 내보내고, 완성곡과 비밀 곡과 기기의 기록은 두고 간다`() {
        val score = MelodyScore(layers = listOf(102, 103).map { MelodyAudioLayer.initial(MelodyMaterial.AppAudio(it), 1_000) })
        // 프로젝트 1 은 곡 101 로 저장했고 곡 102 와 비밀 곡 103 을 얹었다. 프로젝트 3 의 완성곡은 비밀 곡이다.
        val picked = MigrationMelodyProject("고른 것", score, 1, 1, 1, audioMediaId = 101, id = 1)
        val source = snapshot.copy(
            melodyProjects = listOf(
                picked,
                MigrationMelodyProject("고르지 않은 것", MelodyScore(), 2, 2, null, audioMediaId = null, id = 2),
                MigrationMelodyProject("비밀 곡의 것", MelodyScore(), 3, 3, 3, audioMediaId = 103, id = 3),
            ),
        )

        val narrowed = MigrationScopes.narrow(source, MigrationScope.MelodyProjects(setOf(1, 3)))

        assertEquals(
            MigrationSnapshot(
                audioMedias = listOf(audio(102)),
                playlists = emptyList(),
                tracks = emptyList(),
                editProjects = emptyList(),
                steps = emptyList(),
                melodyProjects = listOf(picked),
            ),
            narrowed,
        )
    }

    @Test
    fun `시스템 플레이리스트를 공유하면 받는 쪽에서 내 플레이리스트가 된다`() {
        val narrowed = MigrationScopes.narrow(snapshot, MigrationScope.Playlists(setOf(2, 3, 6)))

        assertEquals(
            listOf(PlaylistType.USER, PlaylistType.USER, PlaylistType.SECRET),
            narrowed.playlists.map { it.type },
        )
    }

    @Test
    fun `내 플레이리스트와 비밀 플레이리스트는 이름과 종류가 그대로 간다`() {
        val narrowed = MigrationScopes.narrow(snapshot, MigrationScope.Playlists(setOf(4, 5)))

        assertEquals(
            listOf(PlaylistType.USER to "운동할 때", PlaylistType.SECRET to "나만 듣는 곡"),
            narrowed.playlists.map { it.type to it.name },
        )
    }

    @Test
    fun `곡 공유는 플레이리스트와 소속을 비워 보낸다`() {
        val narrowed = MigrationScopes.narrow(snapshot, MigrationScope.AudioMedias(setOf(102, 103)))

        assertEquals(listOf(102, 103), narrowed.audioMedias.map { it.id })
        assertEquals(emptyList<MigrationPlaylist>(), narrowed.playlists)
        assertEquals(emptyList<MigrationTrack>(), narrowed.tracks)
        assertEquals(emptyList<MigrationStep>(), narrowed.steps)
        assertEquals(listOf(103), narrowed.editProjects.map { it.audioMediaId })
    }

    private fun audio(id: Int) = MigrationAudioMedia(
        id = id,
        source = "https://youtu.be/$id",
        name = "곡$id",
        artist = "",
        description = "",
        rawAudioDurationSeconds = 100,
        audioFile = MigrationAudioFile.App("$id.m4a"),
        imageFileName = null,
        lyricFileName = null,
        tjKaraokeNumber = null,
        editedAudioFileName = null,
        editedAudioDurationSeconds = null,
        createdTimeMillis = id.toLong(),
    )

    private fun playlist(id: Int, type: PlaylistType, name: String = type.defaultName) = MigrationPlaylist(
        id = id,
        name = name,
        description = "",
        customImageFileName = null,
        sequence = id,
        type = type,
        createdTimeMillis = 0,
    )
}
