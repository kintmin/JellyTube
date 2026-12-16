package com.kintmin.data.engine.transliteration

import okio.Path

/** 메모리에 매핑한 파일. 정수는 리틀 엔디언이다. */
internal interface MappedBytes {
    fun u8(offset: Int): Int
    fun i16(offset: Int): Short
    fun i32(offset: Int): Int
}

internal expect fun mapFile(path: Path): MappedBytes
