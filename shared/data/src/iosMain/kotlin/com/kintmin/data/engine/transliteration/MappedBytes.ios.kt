package com.kintmin.data.engine.transliteration

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.ShortVar
import kotlinx.cinterop.get
import kotlinx.cinterop.plus
import kotlinx.cinterop.pointed
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import okio.Path
import platform.Foundation.NSData
import platform.Foundation.NSDataReadingMappedAlways
import platform.Foundation.dataWithContentsOfFile

@OptIn(ExperimentalForeignApi::class)
internal actual fun mapFile(path: Path): MappedBytes =
    NSDataMappedBytes(NSData.dataWithContentsOfFile(path.toString(), NSDataReadingMappedAlways, null) ?: error("Cannot map $path"))

/** [data] 를 쥐고 있어야 매핑이 풀리지 않는다. */
@OptIn(ExperimentalForeignApi::class)
private class NSDataMappedBytes(private val data: NSData) : MappedBytes {
    private val bytes = data.bytes!!.reinterpret<ByteVar>()

    override fun u8(offset: Int) = bytes[offset].toInt() and 0xFF
    override fun i16(offset: Int) = (bytes + offset)!!.reinterpret<ShortVar>().pointed.value
    override fun i32(offset: Int) = (bytes + offset)!!.reinterpret<IntVar>().pointed.value
}
