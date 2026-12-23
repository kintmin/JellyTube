package com.kintmin.domain.melody_studio.repository

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodySound
import kotlinx.coroutines.flow.Flow

interface MelodyProjectRepository {

    fun observeUnfinishedProjects(): Flow<List<MelodyProject>>

    fun observeProject(projectId: Int): Flow<MelodyProject?>

    fun observeProjectIdByAudioMediaId(): Flow<Map<Int, Int>>

    suspend fun createProject(name: String): Result<Int>

    suspend fun updateScore(projectId: Int, score: MelodyScore): Result<Unit>

    suspend fun updateName(projectId: Int, name: String): Result<Unit>

    suspend fun deleteProject(projectId: Int): Result<Unit>

    suspend fun importMaterial(contentUri: String): Result<MelodyMaterial>

    fun openSound(material: MelodyMaterial): Flow<MelodySound>

    suspend fun deleteUnusedMaterials(): Result<Int>

    fun observeSavingProjectIds(): Flow<Set<Int>>

    fun reserveSaving(projectId: Int): Boolean

    fun releaseSaving(projectId: Int)

    suspend fun saveAsNewAudioMedia(
        projectId: Int,
        name: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AudioMedia>

    suspend fun replaceAudioMedia(projectId: Int, audioMediaId: Int): Result<AudioMedia>
}
