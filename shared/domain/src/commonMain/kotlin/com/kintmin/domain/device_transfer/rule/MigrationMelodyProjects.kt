package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationMelodyProjectAddition
import com.kintmin.domain.device_transfer.model.MigrationRef
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import kotlin.math.abs

internal object MigrationMelodyProjects {

    /**
     * 받는 기기에 없는 프로젝트. 비밀 곡의 프로젝트는 그 곡이 [isAudioMediaArriving] 이 아니면 뺀다 —
     * 곡 없이 들이면 비밀이던 프로젝트가 드러난 자리에 나온다.
     */
    fun incoming(
        source: MigrationSnapshot,
        target: MigrationSnapshot,
        isAudioMediaArriving: (audioMediaId: Int) -> Boolean,
    ): List<MigrationMelodyProject> {
        val targetCreatedTimes = target.melodyProjects.map { it.createdTimeMillis }.toSet()
        val secretIds = source.secretAudioMediaIds()
        return source.melodyProjects.filter { project ->
            project.createdTimeMillis !in targetCreatedTimes &&
                (project.audioMediaId !in secretIds || isAudioMediaArriving(project.audioMediaId!!))
        }
    }

    fun additions(
        source: MigrationSnapshot,
        target: MigrationSnapshot,
        audioRefBySourceId: Map<Int, MigrationRef>,
    ): List<MigrationMelodyProjectAddition> = incoming(source, target) { it in audioRefBySourceId }.map { project ->
        val songIds = project.score.materials.filterIsInstance<MelodyMaterial.AppAudio>().map { it.audioMediaId }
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
            materialAudioMedias = audioRefBySourceId.filterKeys { it in songIds },
        )
    }
}
