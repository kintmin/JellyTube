package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import com.kintmin.data.local_db.model.AudioMediaThumbnailEditEntity
import com.kintmin.data.local_db.model.PlaylistThumbnailEditEntity

/** 곡과 플레이리스트의 썸네일 편집 문서. 테이블은 둘이지만 다루는 방법이 같아 한 자리에 둔다. */
@Dao
interface ThumbnailEditProjectDao {

    @Query("SELECT * FROM AUDIO_MEDIA_THUMBNAIL_EDIT WHERE audioMediaId = :audioMediaId")
    suspend fun getByAudioMediaId(audioMediaId: Int): AudioMediaThumbnailEditEntity?

    @Query("SELECT * FROM PLAYLIST_THUMBNAIL_EDIT WHERE playlistId = :playlistId")
    suspend fun getByPlaylistId(playlistId: Int): PlaylistThumbnailEditEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM AUDIO_MEDIA_THUMBNAIL_EDIT WHERE audioMediaId = :audioMediaId)")
    fun observeExistsByAudioMediaId(audioMediaId: Int): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM PLAYLIST_THUMBNAIL_EDIT WHERE playlistId = :playlistId)")
    fun observeExistsByPlaylistId(playlistId: Int): Flow<Boolean>

    @Query("SELECT * FROM AUDIO_MEDIA_THUMBNAIL_EDIT")
    suspend fun getAllForAudioMedia(): List<AudioMediaThumbnailEditEntity>

    @Query("SELECT * FROM PLAYLIST_THUMBNAIL_EDIT")
    suspend fun getAllForPlaylist(): List<PlaylistThumbnailEditEntity>

    /** 다시 저장하면 이전 문서를 덮어쓴다. */
    @Upsert
    suspend fun upsert(entity: AudioMediaThumbnailEditEntity)

    @Upsert
    suspend fun upsert(entity: PlaylistThumbnailEditEntity)

    @Query("DELETE FROM AUDIO_MEDIA_THUMBNAIL_EDIT WHERE audioMediaId = :audioMediaId")
    suspend fun deleteByAudioMediaId(audioMediaId: Int)

    @Query("DELETE FROM PLAYLIST_THUMBNAIL_EDIT WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylistId(playlistId: Int)
}
