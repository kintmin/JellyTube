package com.kintmin.domain.chord_studio.model

/**
 * 붙인 화음이 레이어 하나에서 맡은 몫. 그 레이어를 지웠으면 [layerIndex] 가 null 이다. [edits] 는 마지막으로 놓을 때까지 손으로 고친
 * 음표고, 레이어에는 그것을 화음에 맞춰 옮긴 것이 있다.
 */
data class ChordPart(
    val role: ChordRole,
    val layerIndex: Int?,
    val startTick: Int,
    val edits: List<EditedNotes> = emptyList(),
)
