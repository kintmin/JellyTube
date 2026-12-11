package com.kintmin.data.transliteration

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import okio.Buffer
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.GzipSource
import okio.Path

/** `scripts/build-ipadic-dictionary.py` 가 만든 파일. 앱에 싣지 않고 처음 쓸 때 받으며, 풀어 둔 파일을 매핑해 heap 에 올리지 않는다. */
internal suspend fun openIpadicDictionary(directory: Path, client: HttpClient): MappedBytes =
    mapFile(extractDictionary(directory, IPADIC_CRC) { downloadDictionary(client, IPADIC_URL, IPADIC_SHA256) })

// 사전의 gzip CRC32. 풀어 둔 파일을 이 이름으로 찾아, 앱에 싣던 때 풀어 둔 사용자는 다시 받지 않는다.
internal const val IPADIC_CRC = "bb033e33"

// 저장소의 shared/data/dictionary/ipadic.bin.gzip 의 SHA-256. develop 에 들어오면 ipadic.yml 이 고정 태그 ipadic 의
// Release 에 앞 12자리를 붙인 이름으로 올린다.
internal const val IPADIC_SHA256 = "cb3e353aab74b5c26e32c7f5357f54599e06567fb0708f20d2b1c3b1a0ebaf86"
private val IPADIC_ID = IPADIC_SHA256.take(12)
private val IPADIC_URL = "https://github.com/kintmin/JellyTube/releases/download/ipadic/ipadic-$IPADIC_ID.bin.gzip"

internal suspend fun downloadDictionary(client: HttpClient, url: String, sha256: String): ByteArray {
    val bytes = client.get(url) {
        expectSuccess = true
        // 기본 30초는 느린 망에서 5MB 를 받기에 짧다.
        timeout { requestTimeoutMillis = DOWNLOAD_TIMEOUT_MILLIS }
    }.readRawBytes()
    val actual = bytes.toByteString().sha256().hex()
    check(actual == sha256) { "사전 해시가 다릅니다: 기대 $sha256, 받은 것 $actual" }
    return bytes
}

private const val DOWNLOAD_TIMEOUT_MILLIS = 5 * 60 * 1000L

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
