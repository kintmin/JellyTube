package com.kintmin.domain.chord_studio.model

/**
 * 곡에 붙인 화음의 흐름. 음을 덜어 내거나 펼쳐 친 것은 음표만 보고 무슨 화음이었는지 알 수 없어 함께 담는다. [cues] 는 [startTick]
 * 부터 재고, [lengthTick] 은 마지막 화음의 몫이 끝날 때까지다.
 */
data class ChordSection(
    val song: ChordSample.Varied,
    val setting: ChordSetting,
    val cues: List<ChordCue>,
    val lengthTick: Int,
    val parts: List<ChordPart>,
) {
    /** 부분마다 따로 끌어 옮길 수 있어, 남아 있는 첫째를 따른다. */
    val startTick: Int get() = parts.first { it.layerIndex != null }.startTick

    val endTick: Int get() = startTick + lengthTick

    fun layerIndexOf(role: ChordRole): Int? = parts.find { it.role == role }?.layerIndex
}
