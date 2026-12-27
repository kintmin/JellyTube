package com.kintmin.data.file_share

import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationCustomPractice
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationEarnedBadge
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationPassedTraining
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.fileshare.MigrationFileDto
import com.kintmin.fileshare.MigrationManifestDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class MigrationDtoMapperTest {

    private val export = MigrationExport(
        snapshot = MigrationSnapshot(
            audioMedias = listOf(
                MigrationAudioMedia(
                    id = 1, source = "https://youtu.be/a", name = "곡", artist = "가수", description = "설명",
                    rawAudioDurationSeconds = 100, audioFile = MigrationAudioFile.App("a.m4a"), imageFileName = "a.jpg",
                    lyricFileName = "a.lrc", tjKaraokeNumber = "123", editedAudioFileName = "e.m4a",
                    editedAudioDurationSeconds = 90, createdTimeMillis = 5,
                    lyricsEditedTimeMillis = 11, audioEditedTimeMillis = 12, thumbnailEditedTimeMillis = 13,
                ),
            ),
            playlists = listOf(
                MigrationPlaylist(2, "드라이브", "", "p.jpg", 1, PlaylistType.USER, 6),
                MigrationPlaylist(3, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 7),
            ),
            tracks = listOf(MigrationTrack(2, 1, 1)),
            editProjects = listOf(MigrationEditProject(1, "{}")),
            steps = listOf(MigrationStep(8, 9)),
            answeredQuestions = listOf(
                MigrationAnsweredQuestion(20, 10, "SOMETHING_NEW", "CHORD_TRIAD", "MAJOR,MINOR", "MAJOR", "MINOR", 1_500),
                MigrationAnsweredQuestion(30, 25, "CUSTOM_PRACTICE", null, "0,4", "0", "4", 900, soundKind = "MAJOR_DEGREE"),
            ),
            passedTrainings = listOf(MigrationPassedTraining(21, "CONFUSED_PAIR", "CHORD_TRIAD", "MAJOR,MINOR")),
            earnedBadges = listOf(MigrationEarnedBadge("SOMETHING_NEW", 10, 22)),
            customPractices = listOf(
                MigrationCustomPractice(23, "헷갈리는 것", "INTERVAL", "MAJOR_THIRD,PERFECT_FOURTH", "ADVANCED", 1, 10),
                MigrationCustomPractice(24, "연습 2", "MAJOR_DEGREE", "0,4", null, null, 20),
            ),
        ),
        files = listOf(MigrationFileEntry(MigrationFile(MigrationFileKind.AUDIO, "a.m4a"), 10)),
        downloadSettings = MigrationDownloadSettings(shouldInsertAtTop = true, playlistId = 2),
    )

    @Test
    fun `JSON 을 거쳐 왕복해도 같은 값이다`() {
        val json = Json.encodeToString(MigrationManifestDto.serializer(), export.toManifestDto())

        assertEquals(export, Json.decodeFromString(MigrationManifestDto.serializer(), json).toExport())
    }

    @Test
    fun `모르는 종류의 파일은 버린다`() {
        val dto = export.toManifestDto().copy(files = listOf(MigrationFileDto("VIDEO", "v.mp4", 1)))

        assertEquals(emptyList<MigrationFileEntry>(), dto.toExport().files)
    }
}
