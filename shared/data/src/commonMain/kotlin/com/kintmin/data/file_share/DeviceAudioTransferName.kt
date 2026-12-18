package com.kintmin.data.file_share

import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import kotlin.io.encoding.Base64

/**
 * 기기의 원본을 가리키는 곡을 보낼 때 쓰는 파일 이름. 앱 파일과 달리 이름이 없어서 만든다.
 *
 * 받는 쪽은 이 이름 그대로 파일을 두고 "이름이 같으면 같은 파일" 로 본다. 그래서 내용 해시를 넣는다 —
 * 보내는 기기마다 MediaStore id 가 같을 수 있어 URI 만으로는 다른 파일이 같은 이름이 된다.
 * 보내는 쪽은 DB 없이 이름에서 URI 를 되찾는다. 확장자는 받는 쪽이 재생 가능 여부를 가르는 데 쓰는데,
 * DB 에 없어 기기에 물어야 하므로 스냅샷을 읽는 트랜잭션 밖에서 [withExt] 로 붙인다.
 */
internal object DeviceAudioTransferName {

    private const val PREFIX = "device."
    private const val CONTENT_SCHEME = "content://"
    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    /** 확장자가 아직 없는 이름. */
    fun build(sha256: String, uri: String): String =
        "$PREFIX$sha256.${base64.encode(uri.encodeToByteArray())}"

    /** [build] 가 만든 이름에만 붙인다. 이미 붙어 있으면 그대로 둔다. */
    fun withExt(name: String, ext: String): String =
        if (name.removePrefix(PREFIX).split('.').size == 2) "$name.$ext" else name

    /**
     * 확장자가 없는 [build] 이름만 기기 원본이다. 백업은 이 이름을 그대로 쓰고, 기기 간 이전으로 받은 곡은
     * 확장자가 붙은 이름으로 앱 파일이 된다.
     */
    fun deviceAudioOf(name: String): MigrationAudioFile.Device? {
        val parts = partsOf(name)?.takeIf { it.size == 2 } ?: return null
        return MigrationAudioFile.Device(uri = uriIn(parts) ?: return null, sha256 = parts[0])
    }

    /** 기기 곡의 이름이 아니면 null. */
    fun uriOf(name: String): String? = partsOf(name)?.let(::uriIn)

    private fun partsOf(name: String): List<String>? =
        if (name.startsWith(PREFIX)) name.removePrefix(PREFIX).split('.').takeIf { it.size in 2..3 } else null

    /** 앱 파일도 `device.` 로 시작할 수 있어 풀린 값까지 본다. */
    private fun uriIn(parts: List<String>): String? =
        runCatching { base64.decode(parts[1]).decodeToString() }.getOrNull()?.takeIf { it.startsWith(CONTENT_SCHEME) }
}
