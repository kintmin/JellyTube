package com.kintmin.domain.chord_studio.model

/** 뼈대 음이 마디를 거치며 그리는 굴곡. */
enum class TuneContour {
    ARCH,
    FALL,
    RISE,
    WAVE,

    /** 한자리를 지키다 끝에 한 번 솟는다. */
    STAY,
}
