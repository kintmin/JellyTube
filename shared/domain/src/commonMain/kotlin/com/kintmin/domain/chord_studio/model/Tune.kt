package com.kintmin.domain.chord_studio.model

/**
 * 이은 화음 위에 얹는 가락. [skeleton] 은 마디마다 딛는 건반이고, 사이의 음은 나머지가 정한다. 화음을 더 잇거나 바꿔도 여기
 * 담은 건반은 그대로 두고, 부를 때 맞춘다.
 */
data class Tune(
    val skeleton: List<Int>,
    /** 뼈대를 그렸을 때의 으뜸음. 화음을 다른 조로 옮기면 그만큼 뼈대도 함께 옮긴다. */
    val tonicPitchClass: Int,
    val rhythm: TuneRhythm,
    val contour: TuneContour,
    val form: TuneForm,
    val ornament: TuneOrnament = TuneOrnament.NORMAL,
    /** 가락의 생각이 되는 마디에서 오르내리는 쪽을 뒤집는다. */
    val isFlipped: Boolean = false,
    /** 굴곡과 짜임을 길이에 맞춰 둔 마디 수. 여기까지는 그대로 두고, 뒤에 이은 마디는 새 악절로 부른다. */
    val formBars: Int = 0,
)
