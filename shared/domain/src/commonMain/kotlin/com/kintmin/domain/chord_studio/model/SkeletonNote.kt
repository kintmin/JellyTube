package com.kintmin.domain.chord_studio.model

/**
 * 가락이 한 마디 동안 딛는 뼈대 음. [choices] 는 그 자리에서 옮겨 갈 수 있는 건반을 낮은 것부터 담고, [chordIndex] 는 이은 화음
 * 가운데 몇째가 울리는 마디인지다.
 */
data class SkeletonNote(val startTick: Int, val endTick: Int, val midi: Int, val choices: List<Int>, val chordIndex: Int)
