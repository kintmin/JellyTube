package com.kintmin.data.engine.transliteration

import okio.Path
import java.io.RandomAccessFile
import java.nio.ByteOrder
import java.nio.channels.FileChannel

internal actual fun mapFile(path: Path): MappedBytes {
    // 매핑은 채널을 닫아도 남는다.
    val buffer = RandomAccessFile(path.toFile(), "r").use { it.channel.map(FileChannel.MapMode.READ_ONLY, 0, it.length()) }
        .order(ByteOrder.LITTLE_ENDIAN)
    return object : MappedBytes {
        override fun u8(offset: Int) = buffer.get(offset).toInt() and 0xFF
        override fun i16(offset: Int) = buffer.getShort(offset)
        override fun i32(offset: Int) = buffer.getInt(offset)
    }
}
