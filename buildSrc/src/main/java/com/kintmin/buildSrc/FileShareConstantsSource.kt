package com.kintmin.buildSrc

import java.io.File

/**
 * mDNS 서비스 타입의 진원지는 `shared:file-share` 의 `FileShareConstants` 다.
 *
 * iOS `Info.plist` 의 `NSBonjourServices` 는 Kotlin 상수를 참조할 수 없어 빌드가 여기서 읽어
 * 대조한다. 어긋나면 iOS 가 그 서비스를 찾지도 알리지도 못해 기기가 조용히 안 보인다.
 */
object FileShareConstantsSource {

    private const val RELATIVE_PATH =
        "shared/file-share/src/commonMain/kotlin/com/kintmin/fileshare/FileShareConstants.kt"

    fun file(rootDir: File): File = File(rootDir, RELATIVE_PATH)

    fun read(rootDir: File, name: String): String {
        val source = file(rootDir)
        val value = Regex("""const\s+val\s+$name\s*=\s*"([^"]*)"""")
            .find(source.readText())
            ?.groupValues
            ?.get(1)
        return requireNotNull(value) {
            "FileShareConstants.$name 을 ${source.path} 에서 읽지 못했다. 상수 선언 형태가 바뀌었는지 확인한다."
        }
    }
}
