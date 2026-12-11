package com.kintmin.data.data_migration

import com.kintmin.data.backup.BackupCodec
import com.kintmin.domain.data_migration.model.MigrationExport
import com.kintmin.domain.data_migration.model.MigrationListenEvent
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationTrack
import com.kintmin.domain.listening_stats.model.ListenStartReason
import com.kintmin.fileshare.MigrationManifestDto
import com.kintmin.fileshare.MigrationSnapshotDto
import kotlinx.serialization.json.Json
import okio.Buffer
import okio.Sink
import okio.buffer
import okio.gzip
import okio.use
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationListenEventDtoTest {

    private val snapshot = MigrationSnapshot(
        audioMedias = emptyList(),
        playlists = emptyList(),
        tracks = listOf(MigrationTrack(2, 1, 1, createdTimeMillis = 77), MigrationTrack(2, 3, 2)),
        editProjects = emptyList(),
        steps = emptyList(),
        listenEvents = listOf(
            MigrationListenEvent(1_000, 1, 2, 45_000, ListenStartReason.AUTO_ADVANCE, isSecret = false),
            MigrationListenEvent(2_000, null, null, 30_000, ListenStartReason.REPEAT, isSecret = true),
        ),
    )

    @Test
    fun `들은 기록과 담은 시각과 기기 옮기기 여부가 JSON 을 거쳐 그대로 돌아온다`() {
        val export = MigrationExport(snapshot, emptyList(), downloadSettings = null, isDeviceMove = true)

        val json = Json.encodeToString(MigrationManifestDto.serializer(), export.toManifestDto())

        assertEquals(export, Json.decodeFromString(MigrationManifestDto.serializer(), json).toExport())
    }

    @Test
    fun `새 칸이 없는 옛 스냅샷은 기록 없음과 시각 없음으로 읽힌다`() {
        val old = """{"audioMedias":[],"playlists":[],"tracks":[{"playlistId":2,"audioMediaId":1,"sequence":1}],
            "editProjects":[],"steps":[]}"""

        val decoded = Json.decodeFromString(MigrationSnapshotDto.serializer(), old).toDomain()

        assertTrue(decoded.listenEvents.isEmpty())
        assertNull(decoded.tracks.single().createdTimeMillis)
    }

    @Test
    fun `들은 기록이 없는 옛 백업 파일도 버전을 올리지 않고 읽힌다`() {
        val old = Buffer().also { buffer ->
            (buffer as Sink).gzip().buffer().use {
                it.writeUtf8(
                    """{"backupVersion":${BackupCodec.FORMAT_VERSION},"createdAtMillis":5,
                    "snapshot":{"audioMedias":[],"playlists":[],"tracks":[],"editProjects":[],"steps":[]}}""",
                )
            }
        }.readByteArray()

        assertTrue(BackupCodec.decode(old).snapshot.listenEvents.isEmpty())
    }

    @Test
    fun `모르는 시작 사유는 기록을 버리지 않고 읽는다`() {
        val json = """{"audioMedias":[],"playlists":[],"tracks":[],"editProjects":[],"steps":[],
            "listenEvents":[{"startedAtMillis":1,"listenedMillis":30000,"startReason":"SOMETHING_NEW"}]}"""

        val event = Json.decodeFromString(MigrationSnapshotDto.serializer(), json).toDomain().listenEvents.single()

        assertEquals(30_000L, event.listenedMillis)
        assertEquals(ListenStartReason.USER_SELECTED, event.startReason)
        assertFalse(event.isSecret)
    }

    @Test
    fun `기기 옮기기 표시가 없는 manifest 는 골라 보낸 것으로 읽는다`() {
        val json = """{"formatVersion":5,"snapshot":{"audioMedias":[],"playlists":[],"tracks":[],"editProjects":[],"steps":[]},"files":[]}"""

        assertFalse(Json.decodeFromString(MigrationManifestDto.serializer(), json).toExport().isDeviceMove)
    }
}
