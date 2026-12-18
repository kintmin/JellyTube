package com.kintmin.data.local_db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.database.MIGRATION_3_4
import com.kintmin.data.local_db.database.MIGRATION_14_15
import com.kintmin.data.local_db.database.MIGRATION_8_9
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * v13 DB 를 지금 버전까지 올린다. v13 모양은 `schemas/…/13.json` 의 CREATE 문 그대로다.
 * v13 → v14 는 AUDIO_MEDIA 를 다시 만들므로 CASCADE 로 가리키는 자식 행이 남는지 본다.
 */
@RunWith(AndroidJUnit4::class)
class DeviceAudioMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val dbFile: File = context.getDatabasePath("device-audio-migration-test.db")

    @Before
    fun setup() {
        dbFile.parentFile?.mkdirs()
        dbFile.delete()
        BundledSQLiteDriver().open(dbFile.path).apply {
            V13_SCHEMA.forEach { execSQL(it) }
            execSQL("INSERT INTO PLAYLIST (id, name, description, audioMediaCount, rawPlayTimeDuration, rawCreatedTime, isCustomImage, sequence, type) VALUES (1, '전체', '', 1, 0, 0, 0, 0, 'TOTAL')")
            execSQL("INSERT INTO PLAYLIST (id, name, description, audioMediaCount, rawPlayTimeDuration, rawCreatedTime, isCustomImage, sequence, type) VALUES (2, '미분류', '', 0, 0, 0, 0, 0, 'UNCATEGORIZED')")
            execSQL("INSERT INTO PLAYLIST (id, name, description, audioMediaCount, rawPlayTimeDuration, rawCreatedTime, isCustomImage, sequence, type) VALUES (3, '미분류', '', 0, 0, 0, 0, 0, 'USER')")
            execSQL("INSERT INTO AUDIO_MEDIA (id, source, name, artist, description, audioFileNameWithExt, rawCreatedTime) VALUES (7, 'https://example.com/a', '곡', '', '', 'a.m4a', 0)")
            execSQL("INSERT INTO PLAYLIST_TRACK (playlistId, audioMediaId, sequence, rawCreatedTime) VALUES (1, 7, 0, 0)")
            execSQL("INSERT INTO AUDIO_EDIT_PROJECT (audioMediaId, timelineJson) VALUES (7, '{}')")
            execSQL("PRAGMA user_version = 13")
            close()
        }
    }

    @After
    fun tearDown() {
        dbFile.delete()
    }

    private fun openMigrated() = Room.databaseBuilder<JellyTubeDatabase>(context, dbFile.path)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(MIGRATION_3_4, MIGRATION_8_9, MIGRATION_14_15)
        .build()

    @Test
    fun 곡_테이블을_다시_만들어도_곡에_딸린_행이_남는다() = runTest {
        val db = openMigrated()

        val audio = db.audioMediaDao().getDataById(7)
        assertEquals("a.m4a", audio.audioFileNameWithExt)
        assertNull(audio.deviceAudioUri)
        assertEquals(1, db.playlistTrackDao().getAll().count { it.audioMediaId == 7 })
        assertEquals(1, db.audioEditProjectDao().getAll().count { it.audioMediaId == 7 })
        db.close()
    }

    @Test
    fun 담지_않은_곡의_옛_이름은_새_이름이_되고_같은_이름의_내_플레이리스트는_그대로다() = runTest {
        val db = openMigrated()

        assertEquals(PlaylistType.UNCATEGORIZED.defaultName, db.playlistDao().getPlaylistById(2).name)
        assertEquals("미분류", db.playlistDao().getPlaylistById(3).name)
        db.close()
    }
}

private val V13_SCHEMA = listOf(
        "CREATE TABLE IF NOT EXISTS `AUDIO_MEDIA` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `source` TEXT NOT NULL, `name` TEXT NOT NULL, `artist` TEXT NOT NULL, `description` TEXT NOT NULL, `rawAudioDurationSeconds` INTEGER, `audioFileNameWithExt` TEXT NOT NULL, `imageFileNameWithExt` TEXT, `customImageFileNameWithExt` TEXT, `lyricFileNameWithExt` TEXT, `tjKaraokeNumber` TEXT, `editedAudioFileNameWithExt` TEXT, `editedAudioDurationSeconds` INTEGER, `rawCreatedTime` INTEGER NOT NULL, `lyricsEditedTime` INTEGER, `audioEditedTime` INTEGER)",
        "CREATE TABLE IF NOT EXISTS `PLAYLIST` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `audioMediaCount` INTEGER NOT NULL, `rawPlayTimeDuration` INTEGER NOT NULL, `rawCreatedTime` INTEGER NOT NULL, `imageFileNameWithExt` TEXT, `isCustomImage` INTEGER NOT NULL, `sequence` INTEGER NOT NULL DEFAULT 0, `type` TEXT NOT NULL DEFAULT 'USER')",
        "CREATE TABLE IF NOT EXISTS `PLAYLIST_TRACK` (`playlistId` INTEGER NOT NULL, `audioMediaId` INTEGER NOT NULL, `sequence` INTEGER NOT NULL, `rawCreatedTime` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `audioMediaId`), FOREIGN KEY(`audioMediaId`) REFERENCES `AUDIO_MEDIA`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION , FOREIGN KEY(`playlistId`) REFERENCES `PLAYLIST`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )",
        "CREATE INDEX IF NOT EXISTS `index_PLAYLIST_TRACK_playlistId_sequence` ON `PLAYLIST_TRACK` (`playlistId`, `sequence`)",
        "CREATE INDEX IF NOT EXISTS `index_PLAYLIST_TRACK_audioMediaId` ON `PLAYLIST_TRACK` (`audioMediaId`)",
        "CREATE TABLE IF NOT EXISTS `STEP` (`rawCreatedTime` INTEGER NOT NULL, `stepSensor` INTEGER NOT NULL, PRIMARY KEY(`rawCreatedTime`))",
        "CREATE TABLE IF NOT EXISTS `AUDIO_EDIT_PROJECT` (`audioMediaId` INTEGER NOT NULL, `timelineJson` TEXT NOT NULL, PRIMARY KEY(`audioMediaId`), FOREIGN KEY(`audioMediaId`) REFERENCES `AUDIO_MEDIA`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS `AUDIO_MEDIA_THUMBNAIL_EDIT` (`audioMediaId` INTEGER NOT NULL, `documentJson` TEXT NOT NULL, PRIMARY KEY(`audioMediaId`), FOREIGN KEY(`audioMediaId`) REFERENCES `AUDIO_MEDIA`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS `PLAYLIST_THUMBNAIL_EDIT` (`playlistId` INTEGER NOT NULL, `documentJson` TEXT NOT NULL, PRIMARY KEY(`playlistId`), FOREIGN KEY(`playlistId`) REFERENCES `PLAYLIST`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS `KARAOKE_PITCH` (`audioMediaId` INTEGER NOT NULL, `notesJson` TEXT NOT NULL, PRIMARY KEY(`audioMediaId`), FOREIGN KEY(`audioMediaId`) REFERENCES `AUDIO_MEDIA`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS `LISTEN_EVENT` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `audioMediaId` INTEGER, `playlistId` INTEGER, `startedAt` INTEGER NOT NULL, `listenedMs` INTEGER NOT NULL, `startReason` TEXT NOT NULL, `isSecret` INTEGER NOT NULL, FOREIGN KEY(`audioMediaId`) REFERENCES `AUDIO_MEDIA`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`playlistId`) REFERENCES `PLAYLIST`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_LISTEN_EVENT_startedAt` ON `LISTEN_EVENT` (`startedAt`)",
        "CREATE INDEX IF NOT EXISTS `index_LISTEN_EVENT_isSecret_startedAt` ON `LISTEN_EVENT` (`isSecret`, `startedAt`)",
        "CREATE INDEX IF NOT EXISTS `index_LISTEN_EVENT_audioMediaId_isSecret_startedAt` ON `LISTEN_EVENT` (`audioMediaId`, `isSecret`, `startedAt`)",
        "CREATE INDEX IF NOT EXISTS `index_LISTEN_EVENT_playlistId` ON `LISTEN_EVENT` (`playlistId`)",
        "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '9e5a9c37c59475c3d7490a2728b57c45')",
)
