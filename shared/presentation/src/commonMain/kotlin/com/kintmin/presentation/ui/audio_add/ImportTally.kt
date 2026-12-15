package com.kintmin.presentation.ui.audio_add

import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration

internal class ImportTally {
    private var addedCount = 0
    private var relinkedCount = 0
    private var existingCount = 0
    val errorList = mutableListOf<String>()

    fun count(registration: DeviceAudioRegistration) {
        when (registration) {
            is DeviceAudioRegistration.Added -> addedCount++
            is DeviceAudioRegistration.Relinked -> relinkedCount++
            DeviceAudioRegistration.AlreadyExists -> existingCount++
        }
    }

    fun fail(throwable: Throwable) {
        errorList += when (throwable) {
            is AlreadyDownloadedMedia -> "이미 저장된 파일입니다."
            else -> throwable.message ?: "알 수 없는 오류"
        }
    }

    fun summary(isCancelled: Boolean): String? {
        val parts = mutableListOf<String>()
        if (isCancelled) parts += "가져오기를 멈췄습니다."
        if (isCancelled || addedCount > 0) parts += "${addedCount}개 파일을 가져왔습니다."
        if (relinkedCount > 0) parts += "${relinkedCount}곡의 끊긴 원본을 다시 이었습니다."
        if (existingCount > 0) parts += "${existingCount}곡은 이미 있어 건너뛰었습니다."
        return parts.joinToString(" ").ifEmpty { null }
    }
}
