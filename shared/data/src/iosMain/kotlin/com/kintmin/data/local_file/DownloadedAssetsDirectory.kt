package com.kintmin.data.local_file

import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

/**
 * 다시 받을 수 있는 엔진·모델·사전의 자리. Android 의 noBackupFilesDir 처럼 OS 가 비우지 않고 iCloud 백업에서
 * 빠진다 — Caches 는 저장 공간이 모자라면 OS 가 비워, 오프라인에서 다시 받지 못한다.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun downloadedAssetsDirectory(appLog: AppLog): Path = memScoped {
    val nsError = alloc<ObjCObjectVar<NSError?>>()
    val url = directoryUrl(NSApplicationSupportDirectory).URLByAppendingPathComponent(DIR_NAME, isDirectory = true)
        ?: error("Application Support 아래 경로를 만들지 못했습니다")
    NSFileManager.defaultManager.createDirectoryAtURL(url, withIntermediateDirectories = true, attributes = null, error = null)
    // Application Support 는 기본으로 백업된다. 새로 만든 폴더에는 속성이 없어 부를 때마다 다시 건다. 멱등이다.
    if (!url.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = nsError.ptr)) {
        appLog.sendErrorLog(
            ErrorLog(TAG, "iCloud 백업 제외를 걸지 못했습니다", IllegalStateException(nsError.value?.localizedDescription)),
        )
    }
    val directory = (url.path ?: error("Application Support 경로가 없습니다")).toPath()
    directoryUrl(NSCachesDirectory).path?.toPath()?.let { caches ->
        moveFromCaches(caches, directory).forEach { appLog.sendErrorLog(ErrorLog(TAG, "Caches 에서 옮기지 못했습니다", it)) }
    }
    directory
}

/**
 * 예전에는 Caches 에 두었다. 이미 받아 둔 사용자가 다시 받지 않게 옮긴다.
 * 두 single 이 동시에 부를 수 있어 실패는 던지지 않고 돌려준다 — 못 옮기면 다시 받으면 된다.
 */
internal fun moveFromCaches(caches: Path, directory: Path, fileSystem: FileSystem = FileSystem.SYSTEM): List<Throwable> =
    fileSystem.listOrNull(caches).orEmpty()
        .filter { it.name == KARAOKE_PITCH || (it.name.startsWith("ipadic-") && it.name.endsWith(".bin")) }
        .mapNotNull { source ->
            runCatching {
                val target = directory / source.name
                if (fileSystem.exists(target)) fileSystem.deleteRecursively(source) else fileSystem.atomicMove(source, target)
            }.exceptionOrNull()
        }

@OptIn(ExperimentalForeignApi::class)
private fun directoryUrl(directory: NSSearchPathDirectory): NSURL =
    NSFileManager.defaultManager.URLForDirectory(
        directory = directory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    ) ?: error("$directory 디렉터리가 없습니다")

internal const val KARAOKE_PITCH = "karaoke_pitch"
private const val DIR_NAME = "downloaded"
private const val TAG = "DownloadedAssetsDirectory"
