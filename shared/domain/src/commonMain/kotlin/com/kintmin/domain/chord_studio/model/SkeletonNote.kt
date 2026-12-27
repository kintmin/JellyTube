package com.kintmin.domain.chord_studio.model

/**
 * 가락이 한 마디 동안 딛는 뼈대 음. [choices] 는 그 자리에서 옮겨 갈 수 있는 건반을 낮은 것부터 담고, [chordIndices] 는 마디에서
 * 차례로 울리는 것이 이은 화음 가운데 몇째인지다. 뼈대 음은 그 첫째 화음에서 고른다.
 */
data class SkeletonNote(val startTick: Int, val endTick: Int, val midi: Int, val choices: List<Int>, val chordIndices: List<Int>)
