package com.kintmin.data.transliteration

import com.kintmin.data.resources.Res
import okio.Buffer
import okio.FileSystem
import okio.GzipSource
import okio.Path

/** `scripts/build-ipadic-dictionary.py` 가 만든 파일. 앱 번들에는 압축된 채로 싣고, 풀어 둔 파일을 매핑해 heap 에 올리지 않는다. */
internal suspend fun openIpadicDictionary(directory: Path): MappedBytes =
    mapFile(extractDictionary(Res.readBytes(IPADIC_RESOURCE), directory))

// `.gz` 로 끝나면 AGP 가 asset 을 풀고 확장자를 떼어 APK 에 넣으므로 Android 에서 찾지 못한다.
internal const val IPADIC_RESOURCE = "files/ipadic.bin.gzip"

/** 풀어 둔 파일이 있으면 그대로 쓴다. 이름에 gzip 트레일러의 CRC 를 넣어 사전이 바뀌면 다시 푼다. */
internal fun extractDictionary(compressed: ByteArray, directory: Path, fileSystem: FileSystem = FileSystem.SYSTEM): Path {
    val crc = Buffer().write(compressed, compressed.size - GZIP_TRAILER_SIZE, Int.SIZE_BYTES).readIntLe()
    val file = directory / "$FILE_PREFIX${crc.toUInt().toString(16)}.bin"
    if (fileSystem.exists(file)) return file

    fileSystem.createDirectories(directory)
    fileSystem.list(directory).filter { it.name.startsWith(FILE_PREFIX) }.forEach(fileSystem::delete)
    val temp = directory / "${file.name}.tmp"
    fileSystem.write(temp) { writeAll(GzipSource(Buffer().write(compressed))) }
    fileSystem.atomicMove(temp, file)
    return file
}

private const val FILE_PREFIX = "ipadic-"

// CRC32 4바이트 + 원본 크기 4바이트.
private const val GZIP_TRAILER_SIZE = 8
