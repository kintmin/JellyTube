package com.kintmin.domain.melody_studio.repository

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyMaterialSource
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodySound
import kotlinx.coroutines.flow.Flow

interface MelodyProjectRepository {

    /** 최근에 고친 순. 완성곡이 비밀 곡인 프로젝트는 없다. */
    fun observeProjects(): Flow<List<MelodyProjectSummary>>

    fun observeProject(projectId: Int): Flow<MelodyProject?>

    fun observeProjectIdByAudioMediaId(): Flow<Map<Int, Int>>

    suspend fun createProject(name: String, score: MelodyScore): Result<Int>

    suspend fun updateScore(projectId: Int, score: MelodyScore): Result<Unit>

    suspend fun updateName(projectId: Int, name: String): Result<Unit>

    suspend fun deleteProject(projectId: Int): Result<Unit>

    suspend fun importMaterial(contentUri: String): Result<MelodyMaterial>

    /** 쓸 수 없으면 null. 비밀 곡이 된 곡도 지운 곡과 똑같이 null 이다. */
    fun observeMaterialSource(material: MelodyMaterial): Flow<MelodyMaterialSource?>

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
