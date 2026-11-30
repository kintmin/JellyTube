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
        write(read() + (url to playlistId))
    }

    fun get(url: String): Int? = read()[url]

    fun remove(url: String) {
        write(read() - url)
    }

    private fun read(): Map<String, Int> = moveLegacy(readFile())

    private fun readFile(): Map<String, Int> {
        val text = NSString.stringWithContentsOfURL(file, NSUTF8StringEncoding, null) ?: return emptyMap()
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
        return NSString.create(string = text).writeToURL(file, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    }

    /**
     * 업데이트 전에 UserDefaults 에 둔 것을 파일로 옮기고 지운다. 받던 곡의 자리를 잃지 않게 한다.
     *
     * 옮기지 못했으면 지우지 않고, 지울 때까지 읽을 때마다 다시 시도한다 — 한 번에 끝내려 하면
     * 못 옮긴 자리를 잃거나(지우면) 주소가 UserDefaults 에 영영 남아 백업에 실린다(안 지우면).
     */
    private fun moveLegacy(stored: Map<String, Int>): Map<String, Int> {
        val legacyKeys = legacyDefaults.dictionaryRepresentation().keys
            .mapNotNull { it as? String }
            .filter { it.startsWith(LEGACY_KEY_PREFIX) }
        if (legacyKeys.isEmpty()) return stored
        val legacy = legacyKeys.associate { it.removePrefix(LEGACY_KEY_PREFIX) to legacyDefaults.integerForKey(it).toInt() }
        val targets = legacy + stored
        if (write(targets)) legacyKeys.forEach(legacyDefaults::removeObjectForKey)
        return targets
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
