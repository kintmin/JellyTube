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
    /** 그릴 때의 마디 수. 첫 악절의 굴곡과 짜임을 여기 맞춰 두고, 뒤에 이은 마디는 새 악절로 부른다. */
    val formBars: Int = 0,
    /** 앞 구간에서 이어 부르는 가락이 돌아갈 곡의 처음. */
    val opening: List<OpeningBar> = emptyList(),
)
