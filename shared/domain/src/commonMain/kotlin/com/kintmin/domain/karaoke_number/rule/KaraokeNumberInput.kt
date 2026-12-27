package com.kintmin.domain.karaoke_number.rule

/** 사용자가 직접 넣는 TJ 노래방 번호. 틀린 번호가 붙으면 노래방에서 다른 곡이 불리므로 숫자만 받는다. */
object KaraokeNumberInput {

    const val MAX_LENGTH = 8

    /** 앞뒤 공백을 덜어낸 번호. 숫자만으로 된 번호가 아니면 null 이다. */
    fun normalize(input: String): String? =
        input.trim().takeIf { it.isNotEmpty() && it.length <= MAX_LENGTH && it.all { c -> c in '0'..'9' } }
}
