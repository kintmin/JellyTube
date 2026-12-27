package com.kintmin.domain.device_transfer.model

import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 받는 기기에 이미 있는 프로젝트의 끊긴 자리만 잇는다. 그 사이 고친 음표와 다시 고른 음원은 건드리지 않는다. */
data class MigrationMelodyProjectFill(
    val createdTimeMillis: Long,
    val layers: List<Layer>,
    val materialAudioMedias: Map<Int, MigrationRef>,
    val audioMedia: MigrationRef?,
    val savedTimeMillis: Long?,
) {
    /** 음원이 [disconnected] 이고 원본 길이가 [originDurationMs] 인 레이어에 [material] 을 잇는다. */
    data class Layer(val disconnected: MelodyMaterial, val originDurationMs: Long, val material: MelodyMaterial)

    fun applyTo(score: MelodyScore, resolve: (MelodyMaterial) -> MelodyMaterial): MelodyScore = score.copy(
        layers = score.layers.map { layer ->
            val fill = (layer as? MelodyAudioLayer)?.let {
                layers.firstOrNull { it.disconnected == layer.material && it.originDurationMs == layer.timeline.originDurationMs }
            }
            if (fill == null) layer else layer.copy(material = resolve(fill.material))
        },
    )
}
