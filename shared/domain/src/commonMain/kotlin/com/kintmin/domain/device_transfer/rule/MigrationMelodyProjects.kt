package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationMelodyProjectAddition
import com.kintmin.domain.device_transfer.model.MigrationMelodyProjectFill
import com.kintmin.domain.device_transfer.model.MigrationRef
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.math.abs

internal object MigrationMelodyProjects {

    /**
     * 받는 기기에 없는 프로젝트. 비밀 곡의 프로젝트는 그 곡이 [audioRefBySourceId] 에 없으면 뺀다 —
     * 곡 없이 들이면 비밀이던 프로젝트가 드러난 자리에 나온다.
     */
    fun additions(
        source: MigrationSnapshot,
        target: MigrationSnapshot,
        audioRefBySourceId: Map<Int, MigrationRef>,
    ): List<MigrationMelodyProjectAddition> {
        val targetCreatedTimes = target.melodyProjects.map { it.createdTimeMillis }.toSet()
        val secretIds = source.secretAudioMediaIds()
        return source.melodyProjects
            .filter { it.createdTimeMillis !in targetCreatedTimes }
            .filter { it.audioMediaId !in secretIds || it.audioMediaId in audioRefBySourceId }
            .map { project ->
                MigrationMelodyProjectAddition(
                    project = project.copy(
                        score = project.score.mapMaterials { material ->
                            if (material is MelodyMaterial.AppAudio && material.audioMediaId !in audioRefBySourceId) {
                                // 보내는 쪽 id 를 그대로 두면 받는 기기의 다른 곡을 튼다. 곡의 id 는 음수가 아니다.
                                // 값을 하나로 합치면 레이어 하나를 다시 고를 때 다른 끊긴 레이어까지 바뀐다.
                                MelodyMaterial.AppAudio(-abs(material.audioMediaId))
                            } else {
                                material
                            }
                        },
                    ),
                    audioMedia = project.audioMediaId?.let { audioRefBySourceId[it] },
                    materialAudioMedias = audioRefBySourceId.filterKeys { it in project.score.audioMediaIds },
                )
            }
    }

    /** 지난번에 곡이나 파일을 못 받아 끊긴 채 들어온 프로젝트에서, 이번에 온 것으로 이을 수 있는 자리. */
    fun fills(
        source: MigrationSnapshot,
        target: MigrationSnapshot,
        audioRefBySourceId: Map<Int, MigrationRef>,
    ): List<MigrationMelodyProjectFill> {
        val savedByCreatedTime = target.melodyProjects.associateBy { it.createdTimeMillis }
        val linkedIds = target.melodyProjects.mapNotNull { it.audioMediaId }.map { MigrationRef.Existing(it) }.toSet()
        return source.melodyProjects.mapNotNull { project ->
            val saved = savedByCreatedTime[project.createdTimeMillis] ?: return@mapNotNull null
            val layers = reconnectableLayers(saved.score, project.score).filter { (_, _, material) ->
                material !is MelodyMaterial.AppAudio || material.audioMediaId in audioRefBySourceId
            }
            val audioMedia = if (saved.audioMediaId == null) {
                project.audioMediaId?.let { audioRefBySourceId[it] }?.takeIf { it !in linkedIds }
            } else {
                null
            }
            if (layers.isEmpty() && audioMedia == null) return@mapNotNull null
            MigrationMelodyProjectFill(
                createdTimeMillis = project.createdTimeMillis,
                layers = layers,
                materialAudioMedias = audioRefBySourceId.filterKeys { it in project.score.audioMediaIds },
                audioMedia = audioMedia,
                savedTimeMillis = project.savedTimeMillis,
            )
        }
    }

    /** 이 프로젝트를 온전히 들이려면 함께 와야 하는 음원 파일. 앱의 곡은 곡으로 따로 온다. */
    fun materialsToReceive(project: MigrationMelodyProject, target: MigrationSnapshot): Set<MelodyMaterial> {
        val saved = target.melodyProjects.firstOrNull { it.createdTimeMillis == project.createdTimeMillis }
        val materials = if (saved == null) project.score.materials else reconnectableLayers(saved.score, project.score).map { it.material }
        return materials.filterNot { it is MelodyMaterial.AppAudio || it.isDisconnected }.toSet()
    }

    // 끊긴 음원에는 주소가 없어 제목과 원본 길이로 같은 것을 가린다.
    private fun reconnectableLayers(saved: MelodyScore, source: MelodyScore): List<MigrationMelodyProjectFill.Layer> =
        saved.audioLayers.filter { it.material.isDisconnected }.mapNotNull { broken ->
            val originDurationMs = broken.timeline.originDurationMs
            source.audioLayers
                .firstOrNull { it.timeline.originDurationMs == originDurationMs && it.material.canReconnect(broken.material) }
                ?.let { MigrationMelodyProjectFill.Layer(broken.material, originDurationMs, it.material) }
        }.distinct()

    private fun MelodyMaterial.canReconnect(broken: MelodyMaterial): Boolean = !isDisconnected && when (this) {
        is MelodyMaterial.AppAudio -> broken is MelodyMaterial.AppAudio && broken.audioMediaId == -audioMediaId
        is MelodyMaterial.DeviceAudio -> broken is MelodyMaterial.DeviceAudio && broken.title == title
        is MelodyMaterial.CopiedAudio -> broken is MelodyMaterial.DeviceAudio && broken.title == title
    }

    private val MelodyMaterial.isDisconnected: Boolean
        get() = when (this) {
            is MelodyMaterial.AppAudio -> audioMediaId < 0
            is MelodyMaterial.DeviceAudio -> uri.isEmpty()
            is MelodyMaterial.CopiedAudio -> false
        }

    private val MelodyScore.audioLayers get() = layers.filterIsInstance<MelodyAudioLayer>()

    private val MelodyScore.audioMediaIds: Set<Int>
        get() = materials.filterIsInstance<MelodyMaterial.AppAudio>().map { it.audioMediaId }.toSet()
}
