package com.kintmin.domain.lyrics.rule

/** 음절, 자모, 호환 자모. */
fun String.hasHangul(): Boolean =
    any { it.code in 0xAC00..0xD7A3 || it.code in 0x1100..0x11FF || it.code in 0x3130..0x318F }

/** 히라가나와 가타카나. 한자는 중국어와 공유하므로 일본어의 신호로 쓰지 않는다. */
fun String.hasKana(): Boolean = any { it.code in 0x3040..0x30FF }
