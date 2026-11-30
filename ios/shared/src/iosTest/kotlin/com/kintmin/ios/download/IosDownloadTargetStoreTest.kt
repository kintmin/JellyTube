package com.kintmin.ios.download

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalForeignApi::class)
class IosDownloadTargetStoreTest {

    private val dir = NSTemporaryDirectory() + NSUUID().UUIDString
    private val file = NSURL.fileURLWithPath("$dir/download_state/download_targets.txt")
    private val suiteName = "IosDownloadTargetStoreTest." + NSUUID().UUIDString
    private val defaults = NSUserDefaults(suiteName = suiteName)

    @AfterTest
    fun tearDown() {
        NSFileManager.defaultManager.removeItemAtPath(dir, error = null)
        defaults.removePersistentDomainForName(suiteName)
    }

    @Test
    fun `담을 곳을 파일에 두고 UserDefaults 에는 쓰지 않는다`() {
        val store = IosDownloadTargetStore(file, defaults)

        store.save("https://youtu.be/a", 3)
        store.save("https://youtu.be/b", 5)
        store.remove("https://youtu.be/b")

        assertEquals(3, IosDownloadTargetStore(file, defaults).get("https://youtu.be/a"))
        assertNull(store.get("https://youtu.be/b"))
        assertEquals(emptyList(), defaults.dictionaryRepresentation().keys.filter { (it as String).startsWith("youtubeDownload.") })
    }

    @Test
    fun `업데이트 전에 UserDefaults 에 둔 것은 옮기고 지운다`() {
        defaults.setInteger(7, "youtubeDownload.playlistId.https://youtu.be/a")

        val store = IosDownloadTargetStore(file, defaults)

        assertEquals(7, store.get("https://youtu.be/a"))
        assertNull(defaults.objectForKey("youtubeDownload.playlistId.https://youtu.be/a"))
        assertEquals(7, IosDownloadTargetStore(file, defaults).get("https://youtu.be/a"))
    }

    @Test
    fun `옮기지 못하면 UserDefaults 를 지우지 않고 다음 읽기에 다시 옮긴다`() {
        val manager = NSFileManager.defaultManager
        manager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        // 평범한 파일이 가로막으면 그 아래로는 디렉터리도 파일도 만들지 못한다.
        val blocker = "$dir/blocker"
        manager.createFileAtPath(blocker, contents = null, attributes = null)
        defaults.setInteger(7, "youtubeDownload.playlistId.https://youtu.be/a")
        val store = IosDownloadTargetStore(
            NSURL.fileURLWithPath("$blocker/download_state/download_targets.txt"),
            defaults,
        )

        assertEquals(7, store.get("https://youtu.be/a"))
        assertEquals(7, defaults.integerForKey("youtubeDownload.playlistId.https://youtu.be/a").toInt())

        manager.removeItemAtPath(blocker, error = null)

        assertEquals(7, store.get("https://youtu.be/a"))
        assertNull(defaults.objectForKey("youtubeDownload.playlistId.https://youtu.be/a"))
    }
}
