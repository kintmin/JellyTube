package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyMaterialMissing
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.flow.first

/** 음원 하나를 처음부터 끝까지 놓은 레이어를 만든다. */
class CreateMelodyAudioLayerUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
    private val audioEditRepository: AudioEditRepository,
    private val appLog: AppLog,
) {
    suspend fun fromSong(audioMediaId: Int): Result<MelodyAudioLayer> =
        create { MelodyMaterial.AppAudio(audioMediaId) }

    suspend fun fromFile(contentUri: String): Result<MelodyAudioLayer> =
        create { melodyProjectRepository.importMaterial(contentUri).getOrThrow() }

    private suspend fun create(getMaterial: suspend () -> MelodyMaterial): Result<MelodyAudioLayer> = suspendRunCatching {
        val material = getMaterial()
        val source = melodyProjectRepository.observeMaterialSource(material).first() ?: throw MelodyMaterialMissing()
        val durationMs = audioEditRepository.measureAudioDurationMs(source.location).getOrThrow()
        check(durationMs >= AudioEditTimeline.MIN_CLIP_MS) { "너무 짧은 음원입니다." }
        MelodyAudioLayer.initial(material, durationMs)
    }.onFailure { appLog.sendErrorLog(ErrorLog(LogTag.AUDIO_MEDIA, "멜로디에 음원 얹기 실패", it)) }
}
