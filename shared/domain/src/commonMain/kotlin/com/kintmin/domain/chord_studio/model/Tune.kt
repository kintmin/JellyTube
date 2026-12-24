package com.kintmin.domain.chord_studio.model

/**
 * 이은 화음 위에 얹는 가락. [skeleton] 은 마디마다 딛는 건반이고, 사이의 음은 나머지가 정한다. 화음을 더 잇거나 바꿔도 여기
 * 담은 건반은 그대로 두고, 부를 때 맞춘다.
 */
data class Tune(
    val skeleton: List<Int>,
    val rhythm: TuneRhythm,
    val contour: TuneContour,
    val form: TuneForm,
    val ornament: TuneOrnament = TuneOrnament.NORMAL,
    /** 가락의 생각이 되는 마디에서 오르내리는 쪽을 뒤집는다. */
    val isFlipped: Boolean = false,
)
