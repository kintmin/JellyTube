package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kintmin.data.local_db.model.KaraokePitchEntity

@Dao
interface KaraokePitchDao {

    @Query("SELECT * FROM KARAOKE_PITCH WHERE audioMediaId = :audioMediaId")
    suspend fun getByAudioMediaId(audioMediaId: Int): KaraokePitchEntity?

    @Query("SELECT * FROM KARAOKE_PITCH")
    suspend fun getAll(): List<KaraokePitchEntity>

    /** 다시 분석하면 이전 결과를 덮어쓴다. */
    @Upsert
    suspend fun upsert(entity: KaraokePitchEntity)

    @Query("DELETE FROM KARAOKE_PITCH WHERE audioMediaId = :audioMediaId")
    suspend fun deleteByAudioMediaId(audioMediaId: Int)
}
