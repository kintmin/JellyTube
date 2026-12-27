package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Scale

/** 모든 음을 [scale] 의 음으로 옮긴다. 으뜸음은 첫 화음의 맨 아래 음이다. */
data class ScaleChange(val scale: Scale) : ChordChange {
    override val group: ChordTechniqueGroup get() = ChordTechniqueGroup.SCALE
}
