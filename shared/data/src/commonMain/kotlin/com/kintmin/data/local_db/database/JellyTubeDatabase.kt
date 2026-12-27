package com.kintmin.data.local_db.database

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.kintmin.data.local_db.dao.AudioEditProjectDao
import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.CustomPracticeDao
import com.kintmin.data.local_db.dao.EarTrainingRecordDao
import com.kintmin.data.local_db.dao.KaraokePitchDao
import com.kintmin.data.local_db.dao.ListenEventDao
import com.kintmin.data.local_db.dao.MelodyProjectDao
import com.kintmin.data.local_db.dao.PlaylistDao
import com.kintmin.data.local_db.dao.PlaylistTrackDao
import com.kintmin.data.local_db.dao.StepDao
import com.kintmin.data.local_db.dao.ThumbnailEditProjectDao
import com.kintmin.data.local_db.model.*

@Database(
    entities = [
        AudioMediaEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        StepEntity::class,
        AudioEditProjectEntity::class,
        AudioMediaThumbnailEditEntity::class,
        PlaylistThumbnailEditEntity::class,
        KaraokePitchEntity::class,
        ListenEventEntity::class,
        MelodyProjectEntity::class,
        AnsweredQuestionEntity::class,
        PassedTrainingEntity::class,
        EarnedBadgeEntity::class,
        CustomPracticeEntity::class,
    ],
    exportSchema = true,
    version = 20,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        // 3 -> 4 는 MIGRATION_3_4 참고
        AutoMigration(from = 4, to = 5),
        // 5 -> 6: AUDIO_MEDIA에 tjKaraokeNumber 컬럼(nullable) 추가
        AutoMigration(from = 5, to = 6),
        // 6 -> 7: 음원 편집
        //  - AUDIO_MEDIA에 editedAudioFileNameWithExt, editedAudioDurationSeconds 컬럼(nullable) 추가
        //  - 편집 상태를 담는 AUDIO_EDIT_PROJECT 테이블 추가(AUDIO_MEDIA와 1:1, 삭제 시 CASCADE)
        AutoMigration(from = 6, to = 7),
        // 7 -> 8: AUDIO_MEDIA에 customImageFileNameWithExt 컬럼(nullable) 추가
        AutoMigration(from = 7, to = 8),
        // 8 -> 9 는 MIGRATION_8_9 참고
        // 9 -> 10: 썸네일 편집 문서를 담는 AUDIO_MEDIA_THUMBNAIL_EDIT ·
        //  PLAYLIST_THUMBNAIL_EDIT 테이블 추가(각각 1:1, 삭제 시 CASCADE)
        AutoMigration(from = 9, to = 10),
        // 10 -> 11: 노래방 음정 결과를 담는 KARAOKE_PITCH 테이블 추가(AUDIO_MEDIA와 1:1, 삭제 시 CASCADE)
        AutoMigration(from = 10, to = 11),
        // 11 -> 12: 들은 기록을 담는 LISTEN_EVENT 테이블 추가(곡·플레이리스트 삭제 시 SET NULL)
        AutoMigration(from = 11, to = 12),
        // 12 -> 13: AUDIO_MEDIA에 lyricsEditedTime, audioEditedTime 컬럼(nullable) 추가
        AutoMigration(from = 12, to = 13),
        // 13 -> 14: 기기의 원본을 가리키는 곡. audioFileNameWithExt 를 nullable 로 바꿔 테이블을 다시 만들고,
        //  deviceAudioUri·audioUnavailableTime·deviceAudioSha256 컬럼(nullable)과 그 인덱스, source 인덱스를 더한다.
        //  외래키는 마이그레이션 뒤 onOpen 에서 켜지므로 옛 테이블을 지워도 CASCADE 가 걸리지 않는다.
        AutoMigration(from = 13, to = 14),
        // 14 -> 15: AUDIO_MEDIA에 thumbnailEditedTime 컬럼(nullable) 추가
        AutoMigration(from = 14, to = 15),
        // 15 -> 16: 멜로디 프로젝트를 담는 MELODY_PROJECT 테이블 추가(완성한 곡 삭제 시 SET NULL)
        AutoMigration(from = 15, to = 16),
        // 16 -> 17: 뮤직랩에서 답한 문제를 담는 ANSWERED_QUESTION 테이블 추가
        AutoMigration(from = 16, to = 17),
        // 17 -> 18: 기준을 넘긴 트레이닝을 담는 PASSED_TRAINING 테이블 추가
        AutoMigration(from = 17, to = 18),
        // 18 -> 19: 뮤직랩에서 받은 뱃지를 담는 EARNED_BADGE 테이블 추가
        AutoMigration(from = 18, to = 19),
        // 19 -> 20: 직접 만든 연습을 담는 CUSTOM_PRACTICE 테이블 추가. 그 연습에서 답한 문제는 과가 없으므로 ANSWERED_QUESTION 의
        //  lesson 을 nullable 로 바꿔 테이블을 다시 만들고 soundKind 컬럼(nullable)을 더한다.
        AutoMigration(from = 19, to = 20),
    ],
)
@ConstructedBy(JellyTubeDatabaseConstructor::class)
abstract class JellyTubeDatabase : RoomDatabase() {

    abstract fun audioMediaDao(): AudioMediaDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playlistTrackDao(): PlaylistTrackDao
    abstract fun stepDao(): StepDao
    abstract fun listenEventDao(): ListenEventDao
    abstract fun audioEditProjectDao(): AudioEditProjectDao
    abstract fun thumbnailEditProjectDao(): ThumbnailEditProjectDao
    abstract fun karaokePitchDao(): KaraokePitchDao
    abstract fun melodyProjectDao(): MelodyProjectDao
    abstract fun earTrainingRecordDao(): EarTrainingRecordDao
    abstract fun customPracticeDao(): CustomPracticeDao

    companion object {

        const val DB_NAME = "jelly_tube_database"
    }
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object JellyTubeDatabaseConstructor : RoomDatabaseConstructor<JellyTubeDatabase> {
    override fun initialize(): JellyTubeDatabase
}
