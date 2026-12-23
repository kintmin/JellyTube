package com.kintmin.domain.chord_studio.model

/** 이은 화음을 달리 들려주는 방법 하나. 치는 방식([ChordPattern])과 화음 바꾸기([ChordChange])가 있고 하나씩 겹쳐 쓴다. */
sealed interface ChordTechnique {
    val group: ChordTechniqueGroup
}
