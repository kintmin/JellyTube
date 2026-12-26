package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup

internal val ChordTechniqueGroup.title: String
    get() = when (this) {
        ChordTechniqueGroup.VOICING -> "보이싱"
        ChordTechniqueGroup.BASS -> "베이스"
        ChordTechniqueGroup.MOTION -> "움직임"
        ChordTechniqueGroup.ADD_AND_OMIT -> "음 더하고 빼기"
        ChordTechniqueGroup.ORDER_AND_TIME -> "순서와 시간"
        ChordTechniqueGroup.RHYTHM -> "리듬"
        ChordTechniqueGroup.DANCE -> "춤곡"
        ChordTechniqueGroup.EXPERIMENT -> "현대와 실험"
        ChordTechniqueGroup.SCALE -> "음계로 물들이기"
        ChordTechniqueGroup.SUBSTITUTION -> "화음 갈아 끼우기"
    }

internal val ChordTechniqueGroup.description: String
    get() = when (this) {
        ChordTechniqueGroup.VOICING -> "같은 화음의 음을 어디에 놓을지 바꿉니다. 치는 방식과 겹쳐 씁니다."
        ChordTechniqueGroup.BASS -> "맨 아래에서 짚는 음만 바꿉니다. 위에서 치는 방식은 그대로 두고 겹쳐 씁니다."
        ChordTechniqueGroup.MOTION -> "같은 화음을 펼치고, 두드리고, 굴려 칩니다."
        ChordTechniqueGroup.ADD_AND_OMIT -> "화음에 없던 음을 끼우거나 있던 음을 뺍니다."
        ChordTechniqueGroup.ORDER_AND_TIME -> "같은 가락을 뒤집고, 늘이고 줄이고, 되풀이하며 키웁니다."
        ChordTechniqueGroup.RHYTHM -> "박을 나누고 묶는 방법을 바꿉니다."
        ChordTechniqueGroup.DANCE -> "춤마다 정해진 걸음으로 칩니다."
        ChordTechniqueGroup.EXPERIMENT -> "음을 정하는 일을 규칙이나 우연, 울림에 맡깁니다."
        ChordTechniqueGroup.SCALE -> "모든 음을 다른 음계로 옮겨 빛깔을 바꿉니다. 치는 방식과 겹쳐 씁니다."
        ChordTechniqueGroup.SUBSTITUTION -> "사이에 화음을 끼우거나 다른 화음으로 바꿉니다. 치는 방식과 겹쳐 씁니다."
    }
