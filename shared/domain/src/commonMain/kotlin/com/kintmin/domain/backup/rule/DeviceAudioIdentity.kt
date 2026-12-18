package com.kintmin.domain.backup.rule

import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationSnapshot

/**
 * 내용이 같은 기기 곡이 이 기기에 이미 있으면 백업의 곡을 그 곡으로 본다. 폴더를 먼저 다시 등록하면 같은 파일도
 * 원본 주소가 달라 다른 곡으로 보이고, 그대로 두면 같은 곡이 두 벌 생긴다.
 */
internal fun MigrationSnapshot.withExistingDeviceAudioSources(target: MigrationSnapshot): MigrationSnapshot {
    val sourceBySha256 = target.audioMedias.mapNotNull { audio ->
        (audio.audioFile as? MigrationAudioFile.Device)?.let { it.sha256 to audio.source }
    }.toMap()
    return copy(
        audioMedias = audioMedias.map { audio ->
            val sha256 = (audio.audioFile as? MigrationAudioFile.Device)?.sha256
            sourceBySha256[sha256]?.let { audio.copy(source = it) } ?: audio
        },
    )
}
