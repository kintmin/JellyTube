package com.kintmin.domain.chord_studio.model

/** 붙인 화음이 레이어 하나에서 맡은 몫. 그 레이어를 지웠으면 [layerIndex] 가 null 이다. */
data class ChordPart(val role: ChordRole, val layerIndex: Int?, val startTick: Int)
