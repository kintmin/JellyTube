package com.kintmin.data.backup

import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.BackupFileInvalidException
import com.kintmin.domain.backup.model.BackupVersionUnsupportedException
import com.kintmin.domain.data_migration.model.MigrationAudioMedia
import com.kintmin.domain.data_migration.model.MigrationDownloadSettings
import com.kintmin.domain.data_migration.model.MigrationEditProject
import com.kintmin.domain.data_migration.model.MigrationPlaylist
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationStep
import com.kintmin.domain.data_migration.model.MigrationTrack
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
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BackupCodecTest {

    private fun audio(id: Int, description: String = "설명", lyric: String? = "$id.lrc") = MigrationAudioMedia(
        id = id, source = "https://youtu.be/video$id", name = "노래 제목 $id", artist = "가수 $id",
        description = description, rawAudioDurationSeconds = 240, audioFileName = "${uuid(id)}.m4a",
        imageFileName = "${uuid(id + 1_000_000)}.webp", lyricFileName = lyric, tjKaraokeNumber = "12345",
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = 1_700_000_000_000 + id,
    )

    private fun uuid(seed: Int) = Random(seed).let { r -> List(32) { "0123456789abcdef"[r.nextInt(16)] }.joinToString("") }

    private val content = BackupContent(
        snapshot = MigrationSnapshot(
            audioMedias = listOf(audio(1)),
            playlists = listOf(MigrationPlaylist(10, "드라이브", "설명", null, 0, PlaylistType.USER, 3)),
            tracks = listOf(MigrationTrack(10, 1, 0)),
            editProjects = listOf(MigrationEditProject(1, "{\"version\":1}")),
            steps = listOf(MigrationStep(1_000, 42), MigrationStep(2_000, 50, "Asia/Seoul")),
        ),
        downloadSettings = MigrationDownloadSettings(shouldInsertAtTop = true, playlistId = 10),
        lyrics = mapOf("1.lrc" to "[00:01.00]가사"),
        createdAtMillis = 123,
        installId = "9f1c2d3e-4a5b-6c7d-8e9f-0a1b2c3d4e5f",
    )

    // 인코딩과 디코딩이 백업 전체를 한 번에 ByteArray 로 들고 있다. 그 한 덩어리가 터지지 않을 상한이다.
    private val encodeLimitBytes = 24L * 1024 * 1024

    @Test
    fun `쓴 그대로 읽힌다`() {
        assertEquals(content, BackupCodec.decode(BackupCodec.encode(content)))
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
    fun `지역이 없는 옛 걸음 기록도 읽힌다`() {
        val old = gzip(
            """{"backupVersion":${BackupCodec.FORMAT_VERSION},"createdAtMillis":5,
            "snapshot":{"audioMedias":[],"playlists":[],"tracks":[],"editProjects":[],
            "steps":[{"createdTimeMillis":1000,"stepSensor":42}]}}""",
        )

        assertEquals(listOf(MigrationStep(1_000, 42)), BackupCodec.decode(old).snapshot.steps)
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

    @Test
    fun `5천 곡과 10년치 걸음수도 한 번에 인코딩된다`() {
        val random = Random(7)
        // 한글 음절을 무작위로 엮은 낱말 2천 개. 실제 글보다 덜 반복돼 크기를 넉넉히 잡는다.
        val words = List(2_000) { String(CharArray(2 + random.nextInt(3)) { '가' + random.nextInt(11_172) }) } +
            listOf("https://youtu.be/", "#노래", "MV", "Official", "가사", "작사", "작곡", "편곡")
        fun text(chars: Int) = buildString { while (length < chars) append(words[random.nextInt(words.size)]).append(' ') }
        fun lyricText() = buildString {
            var second = 0
            while (length < 4_000) {
                append("[%02d:%02d.00]".format(second / 60, second % 60)).append(text(30)).append('\n')
                second += 4
            }
        }
        val songCount = 5_000
        val audios = (1..songCount).map { audio(it, description = text(1_500)) }
        val playlists = (1..200).map { MigrationPlaylist(it, "재생목록 $it", text(100), null, it, PlaylistType.USER, it.toLong()) }
        val tracks = audios.flatMap { listOf(MigrationTrack(1, it.id, it.id), MigrationTrack(1 + it.id % 200, it.id, it.id)) }
        var sensor = 0L
        val steps = (0 until 3_650 * 50).map { MigrationStep(1_600_000_000_000 + it * 1_800_000L, sensor.also { sensor += random.nextInt(300) }) }
        val large = BackupContent(
            snapshot = MigrationSnapshot(audios, playlists, tracks, emptyList(), steps),
            downloadSettings = null,
            lyrics = audios.associate { it.lyricFileName!! to lyricText() },
            createdAtMillis = 0,
        )

        val size = BackupCodec.encode(large).size
        println("백업 크기: ${size / 1024} KB (상한 ${encodeLimitBytes / 1024} KB)")

        assertTrue("백업 ${size}B", size < encodeLimitBytes)
    }

    private fun gzip(text: String): ByteArray {
        val buffer = Buffer()
        (buffer as Sink).gzip().buffer().use { it.writeUtf8(text) }
        return buffer.readByteArray()
    }

    private fun gunzip(bytes: ByteArray): String = (Buffer().write(bytes) as Source).gzip().buffer().use { it.readUtf8() }
}
