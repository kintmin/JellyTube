package com.kintmin.data.local_file.backup

import com.kintmin.data.file_share.DeviceAudioTransferName
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.BackupFileInvalidException
import com.kintmin.domain.backup.model.BackupVersionUnsupportedException
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.playlist.model.PlaylistType
import okio.Buffer
import okio.Sink
import okio.Source
import okio.buffer
import okio.gzip
import okio.use
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

class BackupCodecTest {

    private fun audio(id: Int) = MigrationAudioMedia(
        id = id, source = "https://youtu.be/video$id", name = "노래 제목 $id", artist = "가수 $id",
        description = "설명", rawAudioDurationSeconds = 240, audioFile = MigrationAudioFile.App("${uuid(id)}.m4a"),
        imageFileName = "${uuid(id + 1_000_000)}.webp", lyricFileName = "$id.lrc", tjKaraokeNumber = "12345",
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = 1_700_000_000_000 + id,
    )

    private fun uuid(seed: Int) = Random(seed).let { r -> List(32) { "0123456789abcdef"[r.nextInt(16)] }.joinToString("") }

    private val content = BackupContent(
        snapshot = MigrationSnapshot(
            audioMedias = listOf(audio(1)),
            playlists = listOf(MigrationPlaylist(10, "드라이브", "설명", null, 0, PlaylistType.USER, 3)),
            tracks = listOf(MigrationTrack(10, 1, 0)),
            editProjects = listOf(MigrationEditProject(1, "{\"version\":1}")),
            steps = listOf(MigrationStep(1_000, 42)),
            melodyProjects = listOf(
                MigrationMelodyProject(
                    name = "새 멜로디",
                    score = MelodyScore(
                        layers = listOf(
                            MelodyMaterial.AppAudio(1), MelodyMaterial.DeviceAudio("content://1", "녹음"), MelodyMaterial.CopiedAudio("a.mp3", "효과음"),
                        ).map { MelodyAudioLayer.initial(it, 1_000) },
                    ),
                    createdTimeMillis = 1, changedTimeMillis = 3, savedTimeMillis = 2, audioMediaId = 1,
                ),
            ),
        ),
        downloadSettings = MigrationDownloadSettings(shouldInsertAtTop = true, playlistId = 10),
        lyrics = mapOf("1.lrc" to "[00:01.00]가사"),
        createdAtMillis = 123,
        melodyDeviceAudioSha256 = mapOf("content://1" to "abc"),
        installId = "9f1c2d3e-4a5b-6c7d-8e9f-0a1b2c3d4e5f",
    )

    @Test
    fun `쓴 그대로 읽힌다`() {
        assertEquals(content, BackupCodec.decode(BackupCodec.encode(content)))
    }

    @Test
    fun `기기 파일을 가리키던 곡은 다시 읽어도 그 파일을 안다`() {
        val deviceAudio = MigrationAudioFile.Device("content://media/external_primary/audio/media/123", "deadbeef")
        val audio = audio(1).copy(audioFile = deviceAudio)
        val written = content.copy(snapshot = content.snapshot.copy(audioMedias = listOf(audio)))

        assertEquals(deviceAudio, BackupCodec.decode(BackupCodec.encode(written)).snapshot.audioMedias.single().audioFile)
    }

    @Test
    fun `다른 기기에서 받아 앱 파일이 된 곡은 기기 파일로 읽지 않는다`() {
        val name = DeviceAudioTransferName.withExt(DeviceAudioTransferName.build("deadbeef", "content://media/external_primary/audio/media/123"), "mp3")
        val written = content.copy(snapshot = content.snapshot.copy(audioMedias = listOf(audio(1).copy(audioFile = MigrationAudioFile.App(name)))))

        assertEquals(MigrationAudioFile.App(name), BackupCodec.decode(BackupCodec.encode(written)).snapshot.audioMedias.single().audioFile)
    }

    @Test
    fun `설치 값이 없는 옛 백업도 읽힌다`() {
        val old = gzip(
            """{"backupVersion":${BackupCodec.FORMAT_VERSION},"createdAtMillis":5,
            "snapshot":{"audioMedias":[],"playlists":[],"tracks":[],"editProjects":[],"steps":[]}}""",
        )

        assertNull(BackupCodec.decode(old).installId)
    }

    @Test
    fun `비밀 곡이 전체에 담겨 있던 v1 백업도 그 모양 그대로 읽힌다`() {
        // v1 에는 '비밀 전체' 가 없고 비밀 곡도 '전체' 에 담겼다. 격리는 복원의 적용 단계가 다시 세운다.
        val snapshot = MigrationSnapshot(
            audioMedias = listOf(audio(1), audio(2)),
            playlists = listOf(
                MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0),
                MigrationPlaylist(15, "나만 듣는 곡", "", null, 0, PlaylistType.SECRET, 1),
            ),
            tracks = listOf(MigrationTrack(1, 1, 1), MigrationTrack(1, 2, 2), MigrationTrack(15, 1, 1)),
            editProjects = emptyList(),
            steps = emptyList(),
        )
        val v2 = BackupCodec.encode(content.copy(snapshot = snapshot))
        val v1 = gzip(gunzip(v2).replace("\"backupVersion\":${BackupCodec.FORMAT_VERSION}", "\"backupVersion\":1"))

        assertEquals(snapshot, BackupCodec.decode(v1).snapshot)
    }

    @Test
    fun `더 새 버전의 백업은 읽지 않는다`() {
        val newer = gzip("""{"backupVersion":${BackupCodec.FORMAT_VERSION + 1},"createdAtMillis":0,
            "snapshot":{"audioMedias":[],"playlists":[],"tracks":[],"editProjects":[],"steps":[]}}""")

        assertThrows(BackupVersionUnsupportedException::class.java) { BackupCodec.decode(newer) }
    }

    @Test
    fun `더 새 버전이 나머지 모양을 바꿨어도 손상이 아니라 버전이 높다고 알린다`() {
        val reshaped = gzip("""{"backupVersion":${BackupCodec.FORMAT_VERSION + 1},"library":{"songs":[]}}""")

        assertThrows(BackupVersionUnsupportedException::class.java) { BackupCodec.decode(reshaped) }
    }

    @Test
    fun `백업 파일이 아니면 읽을 수 없다고 알린다`() {
        assertThrows(BackupFileInvalidException::class.java) { BackupCodec.decode("hello".encodeToByteArray()) }
        assertThrows(BackupFileInvalidException::class.java) { BackupCodec.decode(gzip("{}")) }
    }

    private fun gzip(text: String): ByteArray {
        val buffer = Buffer()
        (buffer as Sink).gzip().buffer().use { it.writeUtf8(text) }
        return buffer.readByteArray()
    }

    private fun gunzip(bytes: ByteArray): String = (Buffer().write(bytes) as Source).gzip().buffer().use { it.readUtf8() }
}
