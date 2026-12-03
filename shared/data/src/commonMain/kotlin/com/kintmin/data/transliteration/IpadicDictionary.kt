package com.kintmin.data.transliteration

import com.kintmin.data.resources.Res
import okio.Buffer
import okio.FileSystem
import okio.GzipSource
import okio.Path

/** `scripts/build-ipadic-dictionary.py` 가 만든 파일. 앱 번들에는 압축된 채로 싣고, 풀어 둔 파일을 매핑해 heap 에 올리지 않는다. */
internal suspend fun openIpadicDictionary(directory: Path): MappedBytes =
    mapFile(extractDictionary(directory, IPADIC_CRC) { Res.readBytes(IPADIC_RESOURCE) })

// `.gz` 로 끝나면 AGP 가 asset 을 풀고 확장자를 떼어 APK 에 넣으므로 Android 에서 찾지 못한다.
internal const val IPADIC_RESOURCE = "files/ipadic.bin.gzip"

// 리소스의 gzip CRC32. 풀어 둔 파일을 리소스를 읽지 않고 찾으려고 상수로 둔다.
internal const val IPADIC_CRC = "bb033e33"

/** 풀어 둔 파일이 있으면 [readCompressed] 를 부르지 않는다. 이름에 [crc] 를 넣어 사전이 바뀌면 다시 푼다. */
internal suspend fun extractDictionary(
    directory: Path,
    crc: String,
    fileSystem: FileSystem = FileSystem.SYSTEM,
    readCompressed: suspend () -> ByteArray,
): Path {
    val file = directory / "$FILE_PREFIX$crc.bin"
    if (fileSystem.exists(file)) return file

    val compressed = readCompressed()
    fileSystem.createDirectories(directory)
    fileSystem.list(directory).filter { it.name.startsWith(FILE_PREFIX) }.forEach(fileSystem::delete)
    val temp = directory / "${file.name}.tmp"
    fileSystem.write(temp) { writeAll(GzipSource(Buffer().write(compressed))) }
    fileSystem.atomicMove(temp, file)
    return file
}

private const val FILE_PREFIX = "ipadic-"
