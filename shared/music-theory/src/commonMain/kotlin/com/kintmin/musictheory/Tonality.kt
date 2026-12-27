package com.kintmin.musictheory

/** 조성. 으뜸음 [tonic] 에서 시작하는 [scale] 이다. */
data class Tonality(val tonic: PitchName, val scale: Scale) {

    /** 이 조에 드는 음의 종류. */
    val pitchClasses: Set<Int> get() = scale.pitchClassesFrom(tonic.pitchClass)
}
