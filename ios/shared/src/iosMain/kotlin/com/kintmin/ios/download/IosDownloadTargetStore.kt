package com.kintmin.ios.download

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToURL

/**
 * 받는 중인 곡을 담을 플레이리스트. **UserDefaults 에 두지 않는다** — 거기는 iCloud 백업에 실려 받는
 * 주소가 기기 밖으로 나간다. 백업에서 뺀 문서 디렉터리의 파일에 둔다.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosDownloadTargetStore(
    private val file: NSURL = defaultFile(),
    private val legacyDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) {

    fun save(url: String, playlistId: Int) {
        val targets = read() ?: return
        write(targets + (url to playlistId))
    }

    fun get(url: String): Int? = read()?.get(url)

    fun remove(url: String) {
        val targets = read() ?: return
        write(targets - url)
    }

    /** 읽는 사람이 없어도 옛 값이 백업에 남지 않게 앱이 뜰 때 부른다. */
    fun migrate() {
        read()
    }

    /** 파일이 있는데 읽지 못하면 null — 빈 것으로 보고 쓰면 담아 둔 나머지를 덮어 잃는다. */
    private fun read(): Map<String, Int>? = readFile()?.let(::moveLegacy)

    private fun readFile(): Map<String, Int>? {
        val text = NSString.stringWithContentsOfURL(file, NSUTF8StringEncoding, null)
            ?: return if (NSFileManager.defaultManager.fileExistsAtPath(file.path.orEmpty())) null else emptyMap()
        return text.lineSequence()
            .mapNotNull { line ->
                val url = line.substringBefore(SEPARATOR)
                val id = line.substringAfter(SEPARATOR, missingDelimiterValue = "").toIntOrNull() ?: return@mapNotNull null
                url to id
            }
            .toMap()
    }

    private fun write(targets: Map<String, Int>): Boolean {
        file.URLByDeletingLastPathComponent?.let {
            NSFileManager.defaultManager.createDirectoryAtURL(it, withIntermediateDirectories = true, attributes = null, error = null)
        }
        val text = targets.entries.joinToString("\n") { (url, id) -> "$url$SEPARATOR$id" }
        val written = NSString.create(string = text).writeToURL(file, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        // 옛 값은 쓰기에 성공한 순간 지운다 — 남겨 두면 지운 항목이 다음 읽기에 합쳐져 되살아난다.
        if (written) legacyKeys().forEach(legacyDefaults::removeObjectForKey)
        return written
    }

    private fun legacyKeys(): List<String> = legacyDefaults.dictionaryRepresentation().keys
        .mapNotNull { it as? String }
        .filter { it.startsWith(LEGACY_KEY_PREFIX) }

    /** 옮기지 못하면 UserDefaults 를 지우지 않고 다음 읽기에 다시 옮긴다. */
    private fun moveLegacy(stored: Map<String, Int>): Map<String, Int> {
        val legacyKeys = legacyKeys()
        if (legacyKeys.isEmpty()) return stored
        val legacy = legacyKeys.associate { it.removePrefix(LEGACY_KEY_PREFIX) to legacyDefaults.integerForKey(it).toInt() }
        return (legacy + stored).also { write(it) }
    }

    private companion object {
        // 주소에는 탭이 들어가지 않는다.
        const val SEPARATOR = "\t"
        const val LEGACY_KEY_PREFIX = "youtubeDownload.playlistId."

        fun defaultFile(): NSURL {
            val documents = NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).first() as NSURL
            return documents.URLByAppendingPathComponent("download_state/download_targets.txt")!!
        }
    }
}
