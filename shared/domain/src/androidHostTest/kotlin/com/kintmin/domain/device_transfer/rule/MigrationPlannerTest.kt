package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationChoice
import com.kintmin.domain.device_transfer.model.MigrationCustomPractice
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationKaraokePitch
import com.kintmin.domain.device_transfer.model.MigrationEarnedBadge
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPassedTraining
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationPreviewMelodyProjects
import com.kintmin.domain.device_transfer.model.MigrationRef
import com.kintmin.domain.device_transfer.model.MigrationRef.Existing
import com.kintmin.domain.device_transfer.model.MigrationRef.Incoming
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.model.MigrationTrackAddition
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class MigrationPlannerTest {

    // 받는 기기 시스템 플레이리스트: 전체 1, 미분류 2, 즐겨찾기 3
    private val targetSystem = listOf(
        playlist(1, PlaylistType.TOTAL),
        playlist(2, PlaylistType.UNCATEGORIZED),
        playlist(3, PlaylistType.FAVORITE),
    )

    // 보내는 기기 시스템 플레이리스트: id 가 받는 쪽과 다르다
    private val sourceSystem = listOf(
        playlist(11, PlaylistType.TOTAL),
        playlist(12, PlaylistType.UNCATEGORIZED),
        playlist(13, PlaylistType.FAVORITE),
    )

    @Test
    fun `꾸민 썸네일은 새로 들어오는 자리에만 싣고 쓴 그림도 함께 받는다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b")),
            playlists = sourceSystem + playlist(14, PlaylistType.USER, name = "내 목록"),
            audioMediaThumbnailEdits = listOf(
                MigrationThumbnailEdit(targetId = 101, documentJson = "{}", imageFileNames = listOf("sticker.png")),
                // 받는 쪽에 이미 있는 곡이라 합쳐진다
                MigrationThumbnailEdit(targetId = 102, documentJson = "{}", imageFileNames = listOf("other.png")),
            ),
            playlistThumbnailEdits = listOf(
                MigrationThumbnailEdit(targetId = 14, documentJson = "{}", imageFileNames = emptyList()),
            ),
        )
        val target = snapshot(
            audios = listOf(audio(201, "https://youtu.be/b")),
            playlists = targetSystem,
        )

        val plan = MigrationPlanner.plan(source, target)

        // 합쳐지는 곡(102)의 것은 받는 쪽이 꾸며 둔 것을 덮지 않도록 싣지 않는다
        assertEquals(listOf(101), plan.audioMediaThumbnailEdits.map { it.targetId })
        assertEquals(listOf(14), plan.playlistThumbnailEdits.map { it.targetId })
        assertTrue(MigrationFile(MigrationFileKind.IMAGE, "sticker.png") in plan.requiredFiles)
        assertTrue(MigrationFile(MigrationFileKind.IMAGE, "other.png") !in plan.requiredFiles)
    }

    @Test
    fun `음정 결과는 새로 들어오는 곡의 것만 옮기고 합쳐지는 곡은 받는 쪽 결과를 둔다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b")),
            playlists = sourceSystem,
            karaokePitches = listOf(MigrationKaraokePitch(101, "a"), MigrationKaraokePitch(102, "b")),
        )
        val target = snapshot(
            audios = listOf(audio(201, "https://youtu.be/b")),
            playlists = targetSystem,
        )

        val plan = MigrationPlanner.plan(source, target)

        assertEquals(listOf(MigrationKaraokePitch(101, "a")), plan.karaokePitches)
    }

    @Test
    fun `비어 있는 기기로 옮기면 전부 새로 들어가고 시스템 플레이리스트는 type 으로 맞춘다`() {
        val source = snapshot(
            audios = listOf(
                audio(101, "https://youtu.be/a", image = "a.jpg", lyric = "a.lrc", edited = "a-edit.m4a"),
                audio(102, "https://youtu.be/b"),
            ),
            playlists = sourceSystem + playlist(14, PlaylistType.USER, name = "드라이브", customImage = "p.jpg"),
            tracks = listOf(
                track(11, 101, 1), track(11, 102, 2),
                track(14, 101, 1),
                track(12, 102, 1),
                track(13, 102, 1),
            ),
            editProjects = listOf(MigrationEditProject(101, "{}")),
            steps = listOf(MigrationStep(1L, 10L)),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertEquals(listOf(101, 102), plan.newAudioMedias.map { it.id })
        assertEquals(listOf(14), plan.newPlaylists.map { it.id })
        assertEquals(
            setOf(
                MigrationTrackAddition(Existing(1), listOf(Incoming(101), Incoming(102))),
                MigrationTrackAddition(Existing(3), listOf(Incoming(102))),
                MigrationTrackAddition(Incoming(14), listOf(Incoming(101))),
                MigrationTrackAddition(Existing(2), listOf(Incoming(102))),
            ),
            plan.trackAdditions.toSet(),
        )
        assertEquals(listOf(MigrationEditProject(101, "{}")), plan.editProjects)
        assertEquals(listOf(MigrationStep(1L, 10L)), plan.steps)
        assertEquals(
            setOf(
                MigrationFile(MigrationFileKind.AUDIO, "101.m4a"),
                MigrationFile(MigrationFileKind.AUDIO, "a-edit.m4a"),
                MigrationFile(MigrationFileKind.IMAGE, "a.jpg"),
                MigrationFile(MigrationFileKind.LYRIC, "a.lrc"),
                MigrationFile(MigrationFileKind.AUDIO, "102.m4a"),
                MigrationFile(MigrationFileKind.IMAGE, "p.jpg"),
            ),
            plan.requiredFiles,
        )
    }

    @Test
    fun `같은 곡이면 받는 기기 쪽을 남기고 파일과 편집 상태를 가져오지 않는다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a?si=x", image = "src.jpg")),
            playlists = sourceSystem,
            tracks = listOf(track(11, 101, 1), track(12, 101, 1)),
            editProjects = listOf(MigrationEditProject(101, "{}")),
        )
        val target = snapshot(
            audios = listOf(audio(7, "https://www.youtube.com/watch?v=a")),
            playlists = targetSystem,
            tracks = listOf(track(1, 7, 1), track(2, 7, 1)),
        )

        val plan = MigrationPlanner.plan(source, target)

        assertTrue(plan.newAudioMedias.isEmpty())
        assertTrue(plan.trackAdditions.isEmpty())
        assertTrue(plan.editProjects.isEmpty())
        assertTrue(plan.requiredFiles.isEmpty())
    }

    @Test
    fun `같은 곡의 소속과 즐겨찾기는 합치고 USER 에 들어가면 미분류에서 뺀다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a")),
            playlists = sourceSystem + playlist(14, PlaylistType.USER, name = "운동"),
            tracks = listOf(track(11, 101, 1), track(13, 101, 1), track(14, 101, 1)),
        )
        val target = snapshot(
            audios = listOf(audio(7, "https://youtu.be/a")),
            playlists = targetSystem,
            tracks = listOf(track(1, 7, 1), track(2, 7, 1)),
        )

        val plan = MigrationPlanner.plan(source, target)

        assertEquals(
            listOf(
                MigrationTrackAddition(Existing(3), listOf(Existing(7))),
                MigrationTrackAddition(Incoming(14), listOf(Existing(7))),
            ),
            plan.trackAdditions,
        )
        assertEquals(listOf(7), plan.uncategorizedRemovals)
    }

    @Test
    fun `이름이 같은 USER 플레이리스트는 합치고 받는 쪽에 여러 개면 순서상 첫 번째로 간다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a")),
            playlists = sourceSystem + playlist(14, PlaylistType.USER, name = " 드라이브 "),
            tracks = listOf(track(11, 101, 1), track(14, 101, 1)),
        )
        val target = snapshot(
            playlists = targetSystem +
                playlist(21, PlaylistType.USER, name = "드라이브", sequence = 2) +
                playlist(22, PlaylistType.USER, name = "드라이브", sequence = 1),
        )

        val plan = MigrationPlanner.plan(source, target)

        assertTrue(plan.newPlaylists.isEmpty())
        assertTrue(MigrationTrackAddition(Existing(22), listOf(Incoming(101))) in plan.trackAdditions)
        assertTrue(plan.trackAdditions.none { it.playlist == Existing(2) })
    }

    @Test
    fun `비밀 플레이리스트는 이름이 같은 비밀 플레이리스트와만 합치고 새로 만들 때 종류를 지킨다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b")),
            playlists = sourceSystem +
                playlist(14, PlaylistType.SECRET, name = "드라이브") +
                playlist(15, PlaylistType.SECRET, name = "밤"),
            tracks = listOf(track(11, 101, 1), track(11, 102, 2), track(14, 101, 1), track(15, 102, 1)),
        )
        val target = snapshot(
            playlists = targetSystem +
                playlist(21, PlaylistType.USER, name = "드라이브") +
                playlist(22, PlaylistType.SECRET, name = "밤"),
        )

        val plan = MigrationPlanner.plan(source, target)

        assertEquals(listOf(14 to PlaylistType.SECRET), plan.newPlaylists.map { it.id to it.type })
        assertTrue(MigrationTrackAddition(Incoming(14), listOf(Incoming(101))) in plan.trackAdditions)
        assertTrue(MigrationTrackAddition(Existing(22), listOf(Incoming(102))) in plan.trackAdditions)
        assertTrue(plan.trackAdditions.none { it.playlist == Existing(21) })
        // 비밀 플레이리스트에 든 곡은 분류된 곡이라 미분류에 넣지 않는다.
        assertTrue(plan.trackAdditions.none { it.playlist == Existing(2) })
    }

    @Test
    fun `보내는 쪽의 비밀 전체는 새로 만들지 않고 받는 쪽의 비밀 전체에 합친다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a")),
            playlists = sourceSystem + playlist(16, PlaylistType.SECRET_TOTAL) + playlist(14, PlaylistType.SECRET, name = "밤"),
            tracks = listOf(track(16, 101, 1), track(14, 101, 1)),
        )
        val target = snapshot(playlists = targetSystem + playlist(5, PlaylistType.SECRET_TOTAL))

        val plan = MigrationPlanner.plan(source, target)

        assertEquals(listOf(14), plan.newPlaylists.map { it.id })
        assertTrue(MigrationTrackAddition(Existing(5), listOf(Incoming(101))) in plan.trackAdditions)
    }

    @Test
    fun `보내는 쪽에 이름이 같은 플레이리스트가 여럿이면 하나로 만들어 합친다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b")),
            playlists = sourceSystem +
                playlist(14, PlaylistType.USER, name = "A", sequence = 1) +
                playlist(15, PlaylistType.USER, name = "A", sequence = 2),
            tracks = listOf(track(11, 101, 1), track(11, 102, 2), track(14, 101, 1), track(15, 102, 1)),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertEquals(listOf(14), plan.newPlaylists.map { it.id })
        assertTrue(MigrationTrackAddition(Incoming(14), listOf(Incoming(101), Incoming(102))) in plan.trackAdditions)
    }

    @Test
    fun `보내는 쪽 안의 중복 곡은 먼저 만든 곡 하나로 합친다`() {
        val source = snapshot(
            audios = listOf(
                audio(101, "https://youtu.be/a?si=1", createdTime = 20),
                audio(102, "https://youtu.be/a?si=2", createdTime = 10),
            ),
            playlists = sourceSystem + playlist(14, PlaylistType.USER, name = "A"),
            tracks = listOf(track(11, 101, 1), track(11, 102, 2), track(14, 101, 1), track(14, 102, 2)),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertEquals(listOf(102), plan.newAudioMedias.map { it.id })
        assertTrue(MigrationTrackAddition(Existing(1), listOf(Incoming(102))) in plan.trackAdditions)
        assertTrue(MigrationTrackAddition(Incoming(14), listOf(Incoming(102))) in plan.trackAdditions)
    }

    @Test
    fun `보내는 쪽 전체 목록에 빠진 새 곡도 전체에 넣는다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a")),
            playlists = sourceSystem,
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertTrue(MigrationTrackAddition(Existing(1), listOf(Incoming(101))) in plan.trackAdditions)
        assertTrue(MigrationTrackAddition(Existing(2), listOf(Incoming(101))) in plan.trackAdditions)
    }

    @Test
    fun `편집본 파일이 없는 곡도 편집 배치는 옮긴다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a", edited = "a-edit.m4a"), audio(102, "https://youtu.be/b")),
            playlists = sourceSystem,
            editProjects = listOf(MigrationEditProject(101, "{}"), MigrationEditProject(102, "{}")),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertEquals(listOf(MigrationEditProject(101, "{}"), MigrationEditProject(102, "{}")), plan.editProjects)
    }

    @Test
    fun `중복으로 합쳐져 빠진 곡의 편집 배치는 남는 곡으로 옮긴다`() {
        val source = snapshot(
            audios = listOf(
                audio(101, "https://youtu.be/a?si=1", createdTime = 20),
                audio(102, "https://youtu.be/a?si=2", createdTime = 10),
            ),
            playlists = sourceSystem,
            editProjects = listOf(MigrationEditProject(101, "{}")),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertEquals(listOf(102), plan.newAudioMedias.map { it.id })
        assertEquals(listOf(MigrationEditProject(102, "{}")), plan.editProjects)
    }

    @Test
    fun `중복 곡 양쪽에 편집 배치가 있어도 하나만 옮긴다`() {
        val source = snapshot(
            audios = listOf(
                audio(101, "https://youtu.be/a?si=1", createdTime = 20),
                audio(102, "https://youtu.be/a?si=2", createdTime = 10),
            ),
            playlists = sourceSystem,
            editProjects = listOf(MigrationEditProject(101, "{\"a\":1}"), MigrationEditProject(102, "{\"b\":2}")),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertEquals(listOf(102), plan.editProjects.map { it.audioMediaId })
    }

    @Test
    fun `뮤직랩의 기록과 뱃지, 만든 연습은 이 앱이 모르는 것까지 모두 계획에 실린다`() {
        val source = snapshot(playlists = sourceSystem).copy(
            answeredQuestions = listOf(
                MigrationAnsweredQuestion(20, 10, "ARCADE_MIX", "CHORD_TRIAD", "MAJOR,MINOR", "MAJOR", "MINOR", 1_500),
                MigrationAnsweredQuestion(30, 10, "SOMETHING_NEW", "SOMETHING_NEW", "A,B", "A", "A", 900),
            ),
            passedTrainings = listOf(
                MigrationPassedTraining(40, "LESSON", "CHORD_TRIAD", ""),
                MigrationPassedTraining(50, "SOMETHING_NEW", "SOMETHING_NEW", "A,B"),
            ),
            earnedBadges = listOf(MigrationEarnedBadge("ARCADE_DEPTH", 10, 60), MigrationEarnedBadge("SOMETHING_NEW", 1, 70)),
            customPractices = listOf(MigrationCustomPractice(80, "연습 1", "SOMETHING_NEW", "A,B", null, null, 10)),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem))

        assertEquals(source.answeredQuestions, plan.answeredQuestions)
        assertEquals(source.passedTrainings, plan.passedTrainings)
        assertEquals(source.earnedBadges, plan.earnedBadges)
        assertEquals(source.customPractices, plan.customPractices)
    }

    @Test
    fun `이미 옮겨 온 데이터를 다시 옮기면 할 일이 없다`() {
        val data = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b")),
            playlists = sourceSystem + playlist(14, PlaylistType.USER, name = "A"),
            tracks = listOf(
                track(11, 101, 1), track(11, 102, 2),
                track(14, 101, 1), track(12, 102, 1), track(13, 101, 1),
            ),
            editProjects = listOf(MigrationEditProject(101, "{}")),
            steps = listOf(MigrationStep(1L, 10L)),
        )

        val plan = MigrationPlanner.plan(data, data)

        assertTrue(plan.newAudioMedias.isEmpty())
        assertTrue(plan.newPlaylists.isEmpty())
        assertTrue(plan.trackAdditions.isEmpty())
        assertTrue(plan.uncategorizedRemovals.isEmpty())
        assertTrue(plan.editProjects.isEmpty())
        assertTrue(plan.requiredFiles.isEmpty())
        assertTrue(plan.steps.isEmpty())
    }

    private val seoul = TimeZone.of("Asia/Seoul")
    private val today = LocalDate(2026, 11, 21)
    private fun step(iso: String, sensor: Long) = MigrationStep(Instant.parse(iso).toEpochMilliseconds(), sensor)

    @Test
    fun `이 기기에 걸음 기록이 있는 날은 보내는 쪽 기록을 하나도 넣지 않는다`() {
        val source = snapshot(
            playlists = sourceSystem,
            steps = listOf(
                step("2026-11-19T09:00:00+09:00", 100), step("2026-11-19T18:00:00+09:00", 900),
                step("2026-11-20T09:00:00+09:00", 5_000), step("2026-11-20T18:00:00+09:00", 9_000),
            ),
        )
        val target = snapshot(playlists = targetSystem, steps = listOf(step("2026-11-20T12:00:00+09:00", 30)))

        val plan = MigrationPlanner.plan(source, target, timeZone = seoul, today = today)

        assertEquals(source.steps.take(2), plan.steps)
    }

    @Test
    fun `오늘 기록은 이 기기에 없어도 넣지 않는다`() {
        val source = snapshot(
            playlists = sourceSystem,
            steps = listOf(step("2026-11-20T09:00:00+09:00", 100), step("2026-11-21T08:00:00+09:00", 300)),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem), timeZone = seoul, today = today)

        assertEquals(source.steps.take(1), plan.steps)
    }

    @Test
    fun `0시 정각에 적힌 마감값은 앞날의 기록으로 넣는다`() {
        val source = snapshot(
            playlists = sourceSystem,
            steps = listOf(step("2026-11-20T23:30:00+09:00", 9_000), step("2026-11-21T00:00:00+09:00", 9_400)),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem), timeZone = seoul, today = today)

        val dayEnd = Instant.parse("2026-11-21T00:00:00+09:00").toEpochMilliseconds()
        assertEquals(listOf(source.steps[0], MigrationStep(dayEnd - 1, 9_400)), plan.steps)
    }

    @Test
    fun `다음 날도 넣으면 0시 정각 마감값은 그 자리에 둔다`() {
        val source = snapshot(
            playlists = sourceSystem,
            steps = listOf(
                step("2026-11-19T23:30:00+09:00", 9_000), step("2026-11-20T00:00:00+09:00", 9_400),
                step("2026-11-20T09:00:00+09:00", 12_000),
            ),
        )

        val plan = MigrationPlanner.plan(source, snapshot(playlists = targetSystem), timeZone = seoul, today = today)

        assertEquals(source.steps, plan.steps)
    }

    @Test
    fun `이 기기의 0시 정각 마감값은 앞날에 기록이 있다는 뜻이다`() {
        val source = snapshot(
            playlists = sourceSystem,
            steps = listOf(step("2026-11-19T18:00:00+09:00", 900), step("2026-11-20T09:00:00+09:00", 5_000)),
        )
        val target = snapshot(playlists = targetSystem, steps = listOf(step("2026-11-20T00:00:00+09:00", 30)))

        val plan = MigrationPlanner.plan(source, target, timeZone = seoul, today = today)

        assertEquals(source.steps.drop(1), plan.steps)
    }

    @Test
    fun `날짜는 기기 시간대로 자른다`() {
        // 서울 11월 20일 08시는 UTC 로 11월 19일이다.
        val source = snapshot(playlists = sourceSystem, steps = listOf(step("2026-11-20T08:00:00+09:00", 100)))
        val target = snapshot(playlists = targetSystem, steps = listOf(step("2026-11-20T20:00:00+09:00", 30)))

        assertTrue(MigrationPlanner.plan(source, target, timeZone = seoul, today = today).steps.isEmpty())
        assertEquals(source.steps, MigrationPlanner.plan(source, target, timeZone = TimeZone.UTC, today = today).steps)
    }

    @Test
    fun `고르지 않은 플레이리스트는 이름이 겹쳐도 따로 만든다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a")),
            playlists = sourceSystem + playlist(14, PlaylistType.USER, name = "운동"),
            tracks = listOf(track(11, 101, 1), track(14, 101, 1)),
        )
        val target = snapshot(playlists = targetSystem + playlist(7, PlaylistType.USER, name = "운동"))

        val separated = MigrationPlanner.plan(source, target, MigrationChoice(mergingPlaylistSourceIds = emptySet()))
        val merged = MigrationPlanner.plan(source, target, MigrationChoice(mergingPlaylistSourceIds = setOf(14)))

        assertEquals(listOf(14), separated.newPlaylists.map { it.id })
        assertTrue(MigrationTrackAddition(Incoming(14), listOf(Incoming(101))) in separated.trackAdditions)
        assertTrue(merged.newPlaylists.isEmpty())
        assertTrue(MigrationTrackAddition(Existing(7), listOf(Incoming(101))) in merged.trackAdditions)
    }

    @Test
    fun `보내는 쪽에 이름이 같은 플레이리스트가 여럿이면 미리보기에 뜬 하나를 고르는 것으로 함께 합친다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b")),
            playlists = sourceSystem +
                playlist(14, PlaylistType.USER, name = "운동", sequence = 1) +
                playlist(15, PlaylistType.USER, name = "운동", sequence = 2),
            tracks = listOf(track(11, 101, 1), track(11, 102, 2), track(14, 101, 1), track(15, 102, 1)),
        )
        val target = snapshot(playlists = targetSystem + playlist(7, PlaylistType.USER, name = "운동"))
        val shown = MigrationPlanner.preview(source, target).playlists.map { it.sourceId }.toSet()

        val plan = MigrationPlanner.plan(source, target, MigrationChoice(mergingPlaylistSourceIds = shown))

        assertTrue(plan.newPlaylists.isEmpty())
        assertTrue(MigrationTrackAddition(Existing(7), listOf(Incoming(101), Incoming(102))) in plan.trackAdditions)
    }

    @Test
    fun `곡만 왔으면 받는 쪽이 고른 플레이리스트에 담고 미분류로 보내지 않는다`() {
        val source = snapshot(audios = listOf(audio(101, "https://youtu.be/a")))
        val target = snapshot(playlists = targetSystem + playlist(7, PlaylistType.USER, name = "받은 곡"))

        val plan = MigrationPlanner.plan(source, target, MigrationChoice(audioMediaDestinationPlaylistId = 7))

        assertEquals(
            listOf(
                MigrationTrackAddition(Existing(7), listOf(Incoming(101))),
                MigrationTrackAddition(Existing(1), listOf(Incoming(101))),
            ),
            plan.trackAdditions,
        )
    }

    private fun snapshot(
        audios: List<MigrationAudioMedia> = emptyList(),
        playlists: List<MigrationPlaylist> = emptyList(),
        tracks: List<MigrationTrack> = emptyList(),
        editProjects: List<MigrationEditProject> = emptyList(),
        steps: List<MigrationStep> = emptyList(),
        audioMediaThumbnailEdits: List<MigrationThumbnailEdit> = emptyList(),
        playlistThumbnailEdits: List<MigrationThumbnailEdit> = emptyList(),
        karaokePitches: List<MigrationKaraokePitch> = emptyList(),
    ) = MigrationSnapshot(
        audioMedias = audios,
        playlists = playlists,
        tracks = tracks,
        editProjects = editProjects,
        steps = steps,
        audioMediaThumbnailEdits = audioMediaThumbnailEdits,
        playlistThumbnailEdits = playlistThumbnailEdits,
        karaokePitches = karaokePitches,
    )

    private fun audio(
        id: Int,
        source: String,
        image: String? = null,
        lyric: String? = null,
        edited: String? = null,
        createdTime: Long = id.toLong(),
    ) = MigrationAudioMedia(
        id = id,
        source = source,
        name = "곡$id",
        artist = "",
        description = "",
        rawAudioDurationSeconds = 100,
        audioFile = MigrationAudioFile.App("$id.m4a"),
        imageFileName = image,
        lyricFileName = lyric,
        tjKaraokeNumber = null,
        editedAudioFileName = edited,
        editedAudioDurationSeconds = edited?.let { 90 },
        createdTimeMillis = createdTime,
    )

    private fun playlist(
        id: Int,
        type: PlaylistType,
        name: String = type.defaultName,
        sequence: Int = if (type == PlaylistType.USER) 1 else 0,
        customImage: String? = null,
    ) = MigrationPlaylist(
        id = id,
        name = name,
        description = "",
        customImageFileName = customImage,
        sequence = sequence,
        type = type,
        createdTimeMillis = 0,
    )

    private fun track(playlistId: Int, audioMediaId: Int, sequence: Int) =
        MigrationTrack(playlistId, audioMediaId, sequence)

    @Test
    fun `멜로디 프로젝트의 완성곡과 레이어는 받는 기기의 곡을 가리키고, 오지 않은 곡은 아무 곡도 가리키지 않는다`() {
        val project = melodyProject(
            audioMediaId = 103,
            MelodyMaterial.AppAudio(101), MelodyMaterial.AppAudio(102), MelodyMaterial.AppAudio(8), MelodyMaterial.AppAudio(9),
            MelodyMaterial.CopiedAudio("a.mp3", "녹음"),
        )
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(102, "https://youtu.be/b"), audio(103, "melody://c")),
            playlists = sourceSystem,
        ).copy(melodyProjects = listOf(project))
        // 받는 기기에는 오지 않은 곡과 id 가 같은 다른 곡이 있다.
        val target = snapshot(audios = listOf(audio(7, "https://youtu.be/a"), audio(8, "https://youtu.be/z")), playlists = targetSystem)

        val plan = MigrationPlanner.plan(source, target)

        val added = plan.melodyProjects.single()
        assertEquals(MigrationRef.Incoming(103), added.audioMedia)
        assertEquals(mapOf(101 to MigrationRef.Existing(7), 102 to MigrationRef.Incoming(102)), added.materialAudioMedias)
        val missingIds = added.project.score.materials.filterIsInstance<MelodyMaterial.AppAudio>().map { it.audioMediaId } - listOf(101, 102)
        assertEquals(2, missingIds.toSet().size)
        assertTrue(missingIds.all { it < 0 })
        assertTrue(MigrationFile(MigrationFileKind.MELODY_MATERIAL, "a.mp3") in plan.requiredFiles)
    }

    @Test
    fun `완성곡이 오지 않아도 프로젝트는 들이지만, 그 곡이 비밀 곡이면 들이지 않는다`() {
        val source = snapshot(
            playlists = sourceSystem + playlist(15, PlaylistType.SECRET, name = "비밀"),
            tracks = listOf(track(15, 102, 1)),
        ).copy(melodyProjects = listOf(melodyProject(audioMediaId = 101), melodyProject(audioMediaId = 102, createdTime = 2)))

        val added = MigrationPlanner.plan(source, snapshot(playlists = targetSystem)).melodyProjects.single()

        assertEquals(101, added.project.audioMediaId)
        assertNull(added.audioMedia)
    }

    @Test
    fun `이미 있는 멜로디 프로젝트는 고친 것이 달라도 이 기기의 것을 둔다`() {
        val project = melodyProject(audioMediaId = null)
        val source = snapshot(playlists = sourceSystem).copy(melodyProjects = listOf(project))
        val target = snapshot(playlists = targetSystem).copy(melodyProjects = listOf(project.copy(name = "고친 이름", changedTimeMillis = 99)))

        assertTrue(MigrationPlanner.plan(source, target).melodyProjects.isEmpty())
    }

    @Test
    fun `받기 전에 새로 들어올 프로젝트와 이미 있는 프로젝트를 나눠 알린다`() {
        val existing = melodyProject(audioMediaId = null)
        val source = snapshot().copy(
            melodyProjects = listOf(existing, melodyProject(audioMediaId = null, createdTime = 2), melodyProject(audioMediaId = null, createdTime = 3)),
        )
        val target = snapshot(playlists = targetSystem).copy(melodyProjects = listOf(existing.copy(name = "고친 이름")))

        val preview = MigrationPlanner.preview(source, target)

        assertEquals(MigrationPreviewMelodyProjects(newCount = 2, existingCount = 1), preview.melodyProjectsWithSecret)
    }

    @Test
    fun `받는 기기에서 비밀 곡이 된 프로젝트는 이미 있다고 알리지 않는다`() {
        val source = snapshot().copy(melodyProjects = listOf(melodyProject(audioMediaId = null)))
        val target = snapshot(
            audios = listOf(audio(7, "melody://a")),
            playlists = targetSystem + playlist(8, PlaylistType.SECRET, name = "비밀"),
            tracks = listOf(track(8, 7, 1)),
        ).copy(melodyProjects = listOf(melodyProject(audioMediaId = 7)))

        assertEquals(MigrationPreviewMelodyProjects(), MigrationPlanner.preview(source, target).melodyProjectsWithSecret)
    }

    @Test
    fun `비밀을 받지 않을 때의 프로젝트 수에는 비밀 곡의 프로젝트가 없다`() {
        val source = snapshot(
            audios = listOf(audio(102, "melody://a")),
            playlists = sourceSystem + playlist(15, PlaylistType.SECRET, name = "비밀"),
            tracks = listOf(track(15, 102, 1)),
        ).copy(melodyProjects = listOf(melodyProject(audioMediaId = null), melodyProject(audioMediaId = 102, createdTime = 2)))

        val preview = MigrationPlanner.preview(source, snapshot(playlists = targetSystem))

        assertEquals(2, preview.melodyProjectsWithSecret.newCount)
        assertEquals(1, preview.melodyProjectsWithoutSecret.newCount)
    }

    @Test
    fun `프로젝트와 함께 온 곡은 새 곡만 고른 플레이리스트에 담고, 새 곡이 없으면 담을 곳을 묻지 않는다`() {
        val existing = audio(101, "https://youtu.be/a")
        val source = snapshot(audios = listOf(existing, audio(102, "https://youtu.be/b")))
            .copy(melodyProjects = listOf(melodyProject(null, MelodyMaterial.AppAudio(101), MelodyMaterial.AppAudio(102))))
        val target = snapshot(
            audios = listOf(audio(5, "https://youtu.be/a")),
            playlists = targetSystem + playlist(7, PlaylistType.USER, name = "운동할 때"),
            tracks = listOf(track(1, 5, 1), track(2, 5, 1)),
        )

        val plan = MigrationPlanner.plan(source, target, MigrationChoice(audioMediaDestinationPlaylistId = 7))

        assertEquals(listOf(Incoming(102)), plan.trackAdditions.single { it.playlist == Existing(7) }.audioMedias)
        assertTrue(plan.uncategorizedRemovals.isEmpty())
        assertTrue(MigrationPlanner.preview(source, target).needsAudioMediaDestination)
        assertFalse(MigrationPlanner.preview(source.copy(audioMedias = listOf(existing)), target).needsAudioMediaDestination)
    }

    @Test
    fun `끊긴 채 들어온 프로젝트는 이번에 온 곡과 파일로만 잇고, 다시 고른 음원과 이어진 완성곡은 그대로 둔다`() {
        val source = snapshot(
            audios = listOf(audio(101, "https://youtu.be/a"), audio(103, "melody://c")),
            playlists = sourceSystem,
        ).copy(
            melodyProjects = listOf(
                melodyProject(
                    audioMediaId = 103,
                    MelodyMaterial.AppAudio(101), MelodyMaterial.AppAudio(102), MelodyMaterial.CopiedAudio("a.mp3", "녹음"), MelodyMaterial.CopiedAudio("b.mp3", "효과음"),
                ),
                melodyProject(audioMediaId = 103, createdTime = 2),
            ),
        )
        val repicked = MelodyMaterial.CopiedAudio("mine.mp3", "다시 고른 것")
        val target = snapshot(audios = listOf(audio(7, "melody://d")), playlists = targetSystem).copy(
            melodyProjects = listOf(
                melodyProject(
                    audioMediaId = null,
                    MelodyMaterial.AppAudio(-101), MelodyMaterial.AppAudio(-102), MelodyMaterial.DeviceAudio("", "녹음"), repicked,
                ),
                melodyProject(audioMediaId = 7, createdTime = 2),
            ),
        )

        val plan = MigrationPlanner.plan(source, target)

        assertTrue(plan.melodyProjects.isEmpty())
        val fill = plan.melodyProjectFills.single()
        assertEquals(MigrationRef.Incoming(103), fill.audioMedia)
        assertEquals(
            listOf(MelodyMaterial.AppAudio(101), MelodyMaterial.AppAudio(-102), MelodyMaterial.CopiedAudio("a.mp3", "녹음"), repicked),
            fill.applyTo(target.melodyProjects.first().score) { it }.layers.map { (it as MelodyAudioLayer).material },
        )
        assertEquals(
            listOf(MigrationFile(MigrationFileKind.MELODY_MATERIAL, "a.mp3")),
            plan.requiredFiles.filter { it.kind == MigrationFileKind.MELODY_MATERIAL },
        )
    }

    private fun melodyProject(audioMediaId: Int?, vararg materials: MelodyMaterial, createdTime: Long = 1) = MigrationMelodyProject(
        name = "새 멜로디",
        score = MelodyScore(layers = materials.map { MelodyAudioLayer.initial(it, 1_000) }),
        createdTimeMillis = createdTime,
        changedTimeMillis = createdTime,
        savedTimeMillis = null,
        audioMediaId = audioMediaId,
    )
}
