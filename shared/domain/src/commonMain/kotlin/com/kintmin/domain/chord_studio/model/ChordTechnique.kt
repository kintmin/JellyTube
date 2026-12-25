package com.kintmin.domain.chord_studio.model

/**
 * 이은 화음을 달리 들려주는 방법 하나. 화음 바꾸기([ChordChange])와 보이싱([ChordVoicing]), 베이스([ChordBassLine]), 치는
 * 방식([ChordPattern])이 있고 하나씩 겹쳐 쓴다.
 */
sealed interface ChordTechnique {
    val group: ChordTechniqueGroup
}
